package com.example.edgecutout;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Insets;
import android.os.Build;
import android.util.Log;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

import java.lang.reflect.Method;
import java.util.List;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

public class MainHook extends XposedModule {

    private static final String TAG = "EdgeCutoutFullscreen";
    private static final String TARGET_PACKAGE = "com.microsoft.emmx";

    public MainHook() {
    }

    private static boolean isLandscape() {
        return Resources.getSystem().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    @Override
    public void onPackageLoaded(PackageLoadedParam param) {
        if (!TARGET_PACKAGE.equals(param.getPackageName()) || !param.isFirstPackage()) {
            return;
        }

        // 1. Strip DisplayCutout from WindowInsets in landscape
        try {
            Method getDisplayCutout = WindowInsets.class.getDeclaredMethod("getDisplayCutout");
            hook(getDisplayCutout).intercept(chain -> {
                if (isLandscape()) {
                    return null;
                }
                return chain.proceed();
            });
        } catch (Throwable t) {
            log(Log.WARN, TAG, "Failed to hook WindowInsets.getDisplayCutout", t);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            final int cutoutType = WindowInsets.Type.displayCutout();
            XposedInterface.Hooker insetsHook = chain -> {
                if (!isLandscape()) {
                    return chain.proceed();
                }
                List<Object> args = chain.getArgs();
                int typeMask = (Integer) args.get(0);
                if ((typeMask & cutoutType) != 0) {
                    int remaining = typeMask & ~cutoutType;
                    if (remaining == 0) {
                        return Insets.NONE;
                    }
                    return chain.proceed(new Object[]{remaining});
                }
                return chain.proceed();
            };

            try {
                hook(WindowInsets.class.getDeclaredMethod("getInsets", int.class)).intercept(insetsHook);
                hook(WindowInsets.class.getDeclaredMethod("getInsetsIgnoringVisibility", int.class)).intercept(insetsHook);
            } catch (Throwable t) {
                log(Log.WARN, TAG, "Failed to hook WindowInsets.getInsets", t);
            }
        }

        // 2. Fallback: Display.getCutout() -> null in landscape
        try {
            Method getCutout = Display.class.getDeclaredMethod("getCutout");
            hook(getCutout).intercept(chain -> {
                if (isLandscape()) {
                    return null;
                }
                return chain.proceed();
            });
        } catch (Throwable t) {
            log(Log.WARN, TAG, "Failed to hook Display.getCutout", t);
        }

        // 3. Fallback: zero out safe insets if a DisplayCutout instance was cached
        String[] safeInsetMethods = {
            "getSafeInsetLeft", "getSafeInsetTop", "getSafeInsetRight", "getSafeInsetBottom"
        };
        for (String name : safeInsetMethods) {
            try {
                Method m = DisplayCutout.class.getDeclaredMethod(name);
                hook(m).intercept(chain -> {
                    if (isLandscape()) {
                        return 0;
                    }
                    return chain.proceed();
                });
            } catch (Throwable t) {
                log(Log.WARN, TAG, "Failed to hook DisplayCutout." + name, t);
            }
        }

        // 4. Ensure sub-windows/dialogs keep LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS in landscape
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Method setAttributes = Window.class.getDeclaredMethod("setAttributes", WindowManager.LayoutParams.class);
                hook(setAttributes).intercept(chain -> {
                    if (isLandscape()) {
                        Object arg0 = chain.getArgs().get(0);
                        if (arg0 instanceof WindowManager.LayoutParams) {
                            ((WindowManager.LayoutParams) arg0).layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
                        }
                    }
                    return chain.proceed();
                });
            } catch (Throwable t) {
                log(Log.WARN, TAG, "Failed to hook Window.setAttributes", t);
            }
        }
    }
}

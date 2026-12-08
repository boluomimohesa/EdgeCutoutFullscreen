package com.example.edgecutout;

import android.app.AndroidAppHelper;
import android.app.Application;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Insets;
import android.os.Build;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final String TARGET_PACKAGE = "com.microsoft.emmx";

    private static boolean isLandscape() {
        try {
            Application app = AndroidAppHelper.currentApplication();
            Resources res = (app != null) ? app.getResources() : Resources.getSystem();
            return res.getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        } catch (Throwable t) {
            return Resources.getSystem().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!TARGET_PACKAGE.equals(lpparam.packageName)) {
            return;
        }

        // 1. Strip DisplayCutout from WindowInsets in landscape
        try {
            XposedHelpers.findAndHookMethod(
                WindowInsets.class,
                "getDisplayCutout",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (isLandscape()) {
                            param.setResult(null);
                        }
                    }
                }
            );
        } catch (Throwable t) {
            XposedBridge.log(t);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            final int cutoutType = WindowInsets.Type.displayCutout();
            XC_MethodHook insetsHook = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!isLandscape()) {
                        return;
                    }
                    int typeMask = (int) param.args[0];
                    if ((typeMask & cutoutType) != 0) {
                        int remaining = typeMask & ~cutoutType;
                        if (remaining == 0) {
                            param.setResult(Insets.NONE);
                        } else {
                            param.args[0] = remaining;
                        }
                    }
                }
            };

            try {
                XposedHelpers.findAndHookMethod(WindowInsets.class, "getInsets", int.class, insetsHook);
            } catch (Throwable t) {
                XposedBridge.log(t);
            }

            try {
                XposedHelpers.findAndHookMethod(WindowInsets.class, "getInsetsIgnoringVisibility", int.class, insetsHook);
            } catch (Throwable t) {
                XposedBridge.log(t);
            }
        }

        // 2. Fallback: Display.getCutout() -> null in landscape
        try {
            XposedHelpers.findAndHookMethod(
                Display.class,
                "getCutout",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (isLandscape()) {
                            param.setResult(null);
                        }
                    }
                }
            );
        } catch (Throwable t) {
            XposedBridge.log(t);
        }

        // 3. Fallback: zero out safe insets if a DisplayCutout instance was cached
        String[] safeInsetMethods = {
            "getSafeInsetLeft", "getSafeInsetTop", "getSafeInsetRight", "getSafeInsetBottom"
        };
        for (String method : safeInsetMethods) {
            try {
                XposedHelpers.findAndHookMethod(
                    DisplayCutout.class,
                    method,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isLandscape()) {
                                param.setResult(0);
                            }
                        }
                    }
                );
            } catch (Throwable t) {
                XposedBridge.log(t);
            }
        }

        // 4. Ensure sub-windows/dialogs also keep LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS in landscape
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                XposedHelpers.findAndHookMethod(
                    Window.class,
                    "setAttributes",
                    WindowManager.LayoutParams.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (!isLandscape()) {
                                return;
                            }
                            WindowManager.LayoutParams attrs = (WindowManager.LayoutParams) param.args[0];
                            if (attrs != null) {
                                attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
                            }
                        }
                    }
                );
            } catch (Throwable t) {
                XposedBridge.log(t);
            }
        }
    }
}

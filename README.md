# Edge Cutout Fullscreen (LSPosed 模块)

针对 Android 15/16/17 (LineageOS 24.0) 上 Microsoft Edge (`com.microsoft.emmx`) 横屏播放网页视频时，前置摄像头挖孔一侧出现黑条的问题。

## 原理
系统窗口已经处于 `layoutInDisplayCutoutMode=always`，但 Edge/Chromium 会读取 `WindowInsets` 中的 `DisplayCutout` 安全区域并自行留黑边。本模块仅在 **Edge 横屏状态** 下屏蔽 `WindowInsets.getDisplayCutout()`、`getInsets(displayCutout())` 与 `Display.getCutout()`，不影响竖屏浏览时的状态栏与挖孔避让。

## 编译方式
1. **Android Studio**：直接打开本目录，等待 Gradle 同步后点击 `Build -> Build APK(s)`。
2. **GitHub Actions（无需本地装环境）**：将本目录推送到 GitHub 仓库，在仓库的 `Actions` 页面即可下载编译好的 `EdgeCutoutFullscreen-debug.apk`。

## 使用方式
1. 安装 APK 后，在 **LSPosed 管理器** 中启用 **Edge Cutout Fullscreen**。
2. 作用域仅勾选 **Microsoft Edge** (`com.microsoft.emmx`)。
3. 强行停止 Edge 后重新打开即可生效。

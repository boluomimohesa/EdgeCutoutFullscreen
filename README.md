# Edge Cutout Fullscreen (libxposed API 102)

基于 Modern Xposed API (`io.github.libxposed:api:102.0.0`) 编写，适配支持 API 101/102 的框架（如 Vector 2.2+）。

## 功能
仅在 Microsoft Edge (`com.microsoft.emmx`) 横屏状态下屏蔽 `WindowInsets` / `Display` 中的 `DisplayCutout` 安全区域，消除横屏网页视频全屏时的前置摄像头黑条，不影响竖屏状态栏。

## 编译与使用
通过 Android Studio 或 GitHub Actions 编译安装后，在框架管理器中启用模块并勾选 `com.microsoft.emmx`，重启 Edge 即可生效。

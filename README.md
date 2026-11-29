# 电视语音输入 App（支持 Gemini）

这是一个完整的 **Android 原生应用** 源码，实现：

1. **手机语音输入**（按住麦克风说话）
2. **调用 Gemini 1.5 Flash** 优化/理解你的语音指令
3. **一键发送到电视**（兼容 TVRemoteIME 等跨屏输入法）

## 功能亮点

- 按住说话，实时显示识别结果
- 可选开启 Gemini，把口语变成更精准的电视指令
- 自动保存电视 IP 和 API Key
- 深色现代 Material Design 界面
- 支持中文语音识别

## 如何自己编译安装

### 准备工作

1. 电脑安装 [Android Studio](https://developer.android.com/studio)（最新版）
2. 手机开启「开发者选项」+ USB 调试
3. 去 [Google AI Studio](https://aistudio.google.com/) 免费申请一个 Gemini API Key

### 编译步骤

1. 用 Android Studio 打开本项目（File → Open → 选择克隆下来的文件夹）
2. 等待 Gradle 同步完成
3. 连接手机，点击绿色运行按钮，或 Build → Build Bundle(s) / APK(s) → Build APK(s)
4. 安装到手机后，授予麦克风权限

### 电视端准备（必须）

推荐使用开源项目 **TVRemoteIME**：

- GitHub：https://github.com/ylqf/TVRemoteIME
- 把 `IMEService-release.apk` 安装到安卓电视/盒子
- 设置为默认输入法
- 手机和电视必须在同一 Wi-Fi
- 在 App 里填写电视的 IP 地址（一般在电视网络设置里可查看）

## 使用方法

1. 打开 App，填写电视 IP
2. （推荐）粘贴你的 Gemini API Key，并打开「用 Gemini 优化指令」开关
3. 按住蓝色麦克风按钮说话
4. 松开后等待识别（如果开了 Gemini 会再优化一次）
5. 点击「发送到电视」

## 注意事项

- Gemini API Key 请自己保管，不要分享
- 如果发送失败，检查电视 IP 是否正确、TVRemoteIME 服务是否在运行（默认端口 9978）
- 语音识别依赖 Google 服务，部分国行手机可能需要科学上网或使用其他语音引擎
- 本项目仅供学习与个人使用

## 技术栈

- Kotlin + ViewBinding
- Android SpeechRecognizer
- OkHttp 调用 Gemini API
- Material 3 设计

有问题可以继续在这个仓库提 Issue 或问我。

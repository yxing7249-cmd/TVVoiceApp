# 电视语音输入 App（支持 Gemini）

手机语音输入 + Gemini 优化指令 + 发送到安卓电视/盒子。

> **重要说明**：  
> 想要「手机麦克风直接唤醒电视自带的语音助手」（像官方 Google TV 遥控器那样），目前最稳定、最好用的方式是直接安装官方 **Google TV** 应用。  
> 本项目目前实现的是：手机语音识别 →（可选）Gemini 优化 → 发送文字到电视输入法（TVRemoteIME）。

---

## 最简单安装方式（推荐）—— GitHub Actions 自动打包

1. 打开仓库：https://github.com/yxing7249-cmd/TVVoiceApp
2. 点击上方 **Actions** 标签
3. 左侧选择 **Build APK**
4. 点击右侧 **Run workflow** → Run workflow
5. 等待跑完（大约 3~6 分钟）
6. 进入刚完成的运行记录，在底部 **Artifacts** 里下载 `TVVoiceApp-debug`
7. 解压得到 `.apk` 文件，传到手机直接安装即可（需允许未知来源）

以后每次我更新代码，你都可以重新跑一次 workflow 拿到最新 APK。

---

## 功能

- 按住麦克风说话（中文语音识别）
- 可选调用 **Gemini 1.5 Flash** 优化口语指令
- 一键发送到电视（兼容 TVRemoteIME）
- 自动保存电视 IP 和 API Key

## 电视端准备

1. 安装 [TVRemoteIME](https://github.com/ylqf/TVRemoteIME)
2. 设为默认输入法
3. 手机和电视连同一个 Wi-Fi
4. 在 App 里填写电视的 IP 地址

## 自己用 Android Studio 编译（可选）

```bash
git clone https://github.com/yxing7249-cmd/TVVoiceApp.git
```

用 Android Studio 打开后直接运行即可。

## 关于「直接调用电视语音助手」

真正把手机麦克风音频实时流到电视、直接触发 Google Assistant / 语音搜索，需要实现完整的 Android TV Remote v2 协议（配对 + protobuf + 音频流）。  
目前官方 **Google TV App**（手机端）已经完美支持这个功能，强烈推荐直接使用：

- Android：搜索「Google TV」
- iOS：搜索「Google TV」

配对后按住麦克风图标即可直接调用电视语音助手。

如果后续你确实需要我继续完善本项目，做成支持完整语音流的遥控器，可以告诉我，我会继续迭代。

---

本项目仅供学习与个人使用。

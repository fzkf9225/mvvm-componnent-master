# core-video

视频播放能力模块：GSY 定制播放器、播放页 / Dialog。

- Maven：`io.coderf.arklab.core:video:1.1.0`
- namespace / 包名：`io.coderf.arklab.video`
- 依赖：`core-base`；`gsyvideoplayer-java` 以 `api` 暴露

启动请用 `VideoPlayerHelper` + `VideoPlayLaunchConfig`。接入后会自动注册附件播视频回调。

---
# 更新说明

## 1.1.0
- 适配`UiState`驱动，`core-base`需要升级到配套的`4.0.0`或以上

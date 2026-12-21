# core-gallery

大图预览能力模块：普通预览、信息预览、相册宫格、实况图、页内视频。

- Maven：`io.coderf.arklab.core:gallery:1.0.0`
- namespace / 包名：`io.coderf.arklab.gallery`
- 依赖：`core-base`、`core-video`、`core-scan`

预览入参为 `PreviewItem`。附件请用 `PreviewItemMapper.from(...)`。接入后会自动注册附件 / 路径 / Uri 预览回调。

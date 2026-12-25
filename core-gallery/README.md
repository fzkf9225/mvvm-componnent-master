# core-gallery

大图预览能力模块：普通预览、信息预览、相册宫格、实况图、页内视频。

- Maven：`io.coderf.arklab.core:gallery:1.0.1`
- namespace / 包名：`io.coderf.arklab.gallery`
- 依赖：`core-base`（≥4.0.0）、`core-video`（≥1.1.0）、`core-scan`（≥1.1.0）

预览入参为 `PreviewItem`。附件请用 `PreviewItemMapper.from(...)`。接入后会自动注册附件 / 路径 / Uri 预览回调。

---
# 版本更新

## 1.0.1 
- 优化适配基础模块`core-base`更新
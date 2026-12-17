package io.coderf.arklab.ui.api

import io.coderf.arklab.common.api.BaseApiService

/**
 * 表单 / 文件服 ApiService：挂载 ApiRetrofit。
 * 上传：`multipartUploader()` / `ossUploader()`，勿再单独 Provide UploadClient。
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @created 2025/9/9 9:30
 * @updated 2026/12/17
 */
interface FileApiService : BaseApiService

package io.coderf.arklab.ui.api;

import io.coderf.arklab.core.network.api.FileApiService;

/**
 * 表单媒体自动上传配置。
 *
 * <p>注入文件服 {@link FileApiService}（经 ApiRetrofit 包装），上传走
 * {@code fileApiService.uploader()}，与业务请求共享 Token / Converter / Processor。
 *
 * @author fz
 * @version 3.1
 * @since 1.0
 * @created 2025/9/11 14:37
 * @updated 2026/12/18
 */
public class MediaUploadConfig {
    protected FileApiService fileApiService;
    protected String uploadUrl = null;

    private MediaUploadConfig() {
    }

    private static final class InstanceHolder {
        private static final MediaUploadConfig instance = new MediaUploadConfig();
    }

    public static MediaUploadConfig getInstance() {
        return InstanceHolder.instance;
    }

    public MediaUploadConfig setFileApiService(FileApiService fileApiService) {
        this.fileApiService = fileApiService;
        return this;
    }

    public FileApiService getFileApiService() {
        return fileApiService;
    }

    public MediaUploadConfig setUploadUrl(String uploadUrl) {
        this.uploadUrl = uploadUrl;
        return this;
    }

    public String getUploadUrl() {
        return uploadUrl;
    }
}

package io.coderf.arklab.ui.api

import io.coderf.arklab.media.MediaGlobalConfig
import io.coderf.arklab.media.enums.MediaPickerTypeEnum
import io.coderf.arklab.media.sheet.AlbumSheetConfig

/**
 * FormMedia 行为类全局默认配置。
 *
 * <p>仅影响控件未通过 XML attr / setter 显式指定时的默认值。
 * 优先级：控件 attr / setter &gt; [FormMediaGlobalConfig] / [MediaGlobalConfig] &gt; 框架硬编码默认。
 *
 * <p>职责划分：
 * <ul>
 *   <li><b>媒体共享项</b>（选图、EXIF、权限弹窗、半屏 [AlbumSheetConfig]）：以 [MediaGlobalConfig] 为真源，本类读写均委托过去，
 *       保证 Form 与直接 [io.coderf.arklab.media.MediaBuilder] 调用共用同一默认。</li>
 *   <li><b>Form 专属项</b>（[preferThumbnail]、[requireUriPermission]）：仅本类持有。</li>
 * </ul>
 *
 * <p>与 [FormUiConfig]（实例级外观）、[MediaUploadConfig]（上传基建）职责分离。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/12/27
 * @updated 2026/12/28 半屏 AlbumSheetConfig 委托 MediaGlobalConfig
 */
object FormMediaGlobalConfig {

    /**
     * 列表 / 宫格小图是否优先加载缩略图。
     * 默认 true；无缩略图时回退 path。大图预览、上传仍用原图。
     */
    @Volatile
    private var preferThumbnail: Boolean = true

    /**
     * 是否对选中 URI 调用持久化权限 takePersistableUriPermission。
     * 默认 true。
     */
    @Volatile
    private var requireUriPermission: Boolean = true

    // region chooseType → MediaGlobalConfig

    @JvmStatic
    fun setChooseType(type: MediaPickerTypeEnum) {
        MediaGlobalConfig.setChooseType(type)
    }

    @JvmStatic
    fun getChooseType(): MediaPickerTypeEnum = MediaGlobalConfig.getChooseType()

    /** @deprecated 使用 [setChooseType] */
    @JvmStatic
    @Deprecated("Use setChooseType", ReplaceWith("setChooseType(pickType)"))
    fun setPickType(pickType: MediaPickerTypeEnum) {
        setChooseType(pickType)
    }

    /** @deprecated 使用 [getChooseType] */
    @JvmStatic
    @Deprecated("Use getChooseType", ReplaceWith("getChooseType()"))
    fun getPickType(): MediaPickerTypeEnum = getChooseType()

    // endregion

    // region writeCaptureExifMetadata → MediaGlobalConfig

    @JvmStatic
    fun setWriteCaptureExifMetadata(enabled: Boolean) {
        MediaGlobalConfig.setWriteCaptureExifMetadata(enabled)
    }

    @JvmStatic
    fun isWriteCaptureExifMetadata(): Boolean = MediaGlobalConfig.isWriteCaptureExifMetadata()

    // endregion

    // region protocolDialog → MediaGlobalConfig.showPermissionDialog

    @JvmStatic
    fun setProtocolDialog(enabled: Boolean) {
        MediaGlobalConfig.setShowPermissionDialog(enabled)
    }

    @JvmStatic
    fun isProtocolDialog(): Boolean = MediaGlobalConfig.isShowPermissionDialog()

    // endregion

    // region albumSheetConfig → MediaGlobalConfig

    /**
     * 设置半屏相册全局默认；传 `null` 恢复 [AlbumSheetConfig] 硬编码默认。
     * 单个 Form 仍可通过 attr / [io.coderf.arklab.ui.form.FormMedia.setAlbumSheetConfig] 覆盖。
     */
    @JvmStatic
    fun setAlbumSheetConfig(config: AlbumSheetConfig?) {
        MediaGlobalConfig.setAlbumSheetConfig(config)
    }

    /** 当前半屏相册全局默认配置。 */
    @JvmStatic
    fun getAlbumSheetConfig(): AlbumSheetConfig = MediaGlobalConfig.getAlbumSheetConfig()

    // endregion

    // region preferThumbnail（Form 专属）

    @JvmStatic
    fun setPreferThumbnail(enabled: Boolean) {
        preferThumbnail = enabled
    }

    @JvmStatic
    fun isPreferThumbnail(): Boolean = preferThumbnail

    // endregion

    // region requireUriPermission（Form 专属）

    @JvmStatic
    fun setRequireUriPermission(enabled: Boolean) {
        requireUriPermission = enabled
    }

    @JvmStatic
    fun isRequireUriPermission(): Boolean = requireUriPermission

    // endregion

    /**
     * 一次性写入多项默认值；null 表示该项不修改。
     * 共享项写入 [MediaGlobalConfig]，Form 专属项写本类。
     */
    @JvmStatic
    fun apply(
        chooseType: MediaPickerTypeEnum? = null,
        writeCaptureExifMetadata: Boolean? = null,
        protocolDialog: Boolean? = null,
        preferThumbnail: Boolean? = null,
        requireUriPermission: Boolean? = null,
        albumSheetConfig: AlbumSheetConfig? = null,
    ) {
        if (chooseType != null) MediaGlobalConfig.setChooseType(chooseType)
        if (writeCaptureExifMetadata != null) {
            MediaGlobalConfig.setWriteCaptureExifMetadata(writeCaptureExifMetadata)
        }
        if (protocolDialog != null) MediaGlobalConfig.setShowPermissionDialog(protocolDialog)
        if (preferThumbnail != null) this.preferThumbnail = preferThumbnail
        if (requireUriPermission != null) this.requireUriPermission = requireUriPermission
        if (albumSheetConfig != null) MediaGlobalConfig.setAlbumSheetConfig(albumSheetConfig)
    }

    /**
     * 恢复默认：Form 专属项本地重置；共享项调用 [MediaGlobalConfig.resetBehaviorDefaults]。
     */
    @JvmStatic
    fun reset() {
        MediaGlobalConfig.resetBehaviorDefaults()
        preferThumbnail = true
        requireUriPermission = true
    }
}

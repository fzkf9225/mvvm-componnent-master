package io.coderf.arklab.media

import io.coderf.arklab.core.utils.FileUtil
import io.coderf.arklab.media.enums.MediaPickerTypeEnum
import io.coderf.arklab.media.sheet.AlbumSheetConfig

/**
 * core-media 进程级全局默认配置。
 *
 * <p>宿主在 Application 里设一次即可。影响：
 * <ul>
 *   <li>未通过 [MediaBuilder] setter 覆盖的实例默认值</li>
 *   <li>目录名（与 core-base `Config.setFolderName` 共用 [FileUtil]）</li>
 * </ul>
 *
 * <p>优先级：
 * [MediaBuilder] 本次 setter &gt; [MediaGlobalConfig] &gt; 框架硬编码兜底。
 *
 * <p>与 core-form `FormMediaGlobalConfig` 的关系：
 * 选图 / EXIF / 权限弹窗等**媒体共享项以本类为真源**；Form 专属项（缩略图、URI 持久化）仍在 Form 侧。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2026/12/21
 * @updated 2026/12/28 增加半屏相册 AlbumSheetConfig 全局默认
 */
object MediaGlobalConfig {

    /** 选择器类型，默认 [MediaPickerTypeEnum.PICK] */
    @Volatile
    private var chooseType: MediaPickerTypeEnum = MediaPickerTypeEnum.PICK

    /**
     * 系统相机拍照完成后是否写入姿态 / GPS 等到 EXIF。
     * 默认 false（与历史 [MediaBuilder] 一致；隐私更稳妥）。
     * Form 链路若需默认写入，可在 Application 中设为 true，或由控件 attr 覆盖。
     */
    @Volatile
    private var writeCaptureExifMetadata: Boolean = false

    /**
     * 请求权限前是否展示说明 Dialog。
     * 默认 true。
     */
    @Volatile
    private var showPermissionDialog: Boolean = true

    /**
     * 拍摄的图片 / 视频是否保存到公共目录。
     * 默认 true（与历史宿主行为一致）。
     */
    @Volatile
    private var savePublicPath: Boolean = true

    /**
     * 压缩等处理过程是否显示 Loading Dialog。
     * 默认 true。
     */
    @Volatile
    private var showLoading: Boolean = true

    /**
     * 半屏相册全局默认配置。
     * [MediaBuilder] 未调用 [MediaBuilder.setAlbumSheetConfig] 时使用。
     */
    @Volatile
    private var albumSheetConfig: AlbumSheetConfig = AlbumSheetConfig()

    // region folderName（已有）

    /**
     * 设置全局媒体目录名，例如 `serm`。空串会清除全局值。
     *
     * 目录名优先级：
     * 1. [MediaBuilder.setDefaultImageSubPath] / [MediaBuilder.setDefaultVideoSubPath] 以及 Form 的 `saveSubPath`
     * 2. 本配置或 `Config.setFolderName` 写入的全局目录名
     * 3. 包名最后一段
     */
    @JvmStatic
    fun setFolderName(folderName: String?) {
        FileUtil.setDefaultFolderName(folderName)
    }

    /**
     * 当前全局媒体目录名；未配置时返回 null。
     */
    @JvmStatic
    fun getFolderName(): String? = FileUtil.getDefaultFolderName()

    // endregion

    // region chooseType

    @JvmStatic
    fun setChooseType(type: MediaPickerTypeEnum) {
        chooseType = type
    }

    @JvmStatic
    fun getChooseType(): MediaPickerTypeEnum = chooseType

    // endregion

    // region writeCaptureExifMetadata

    @JvmStatic
    fun setWriteCaptureExifMetadata(enabled: Boolean) {
        writeCaptureExifMetadata = enabled
    }

    @JvmStatic
    fun isWriteCaptureExifMetadata(): Boolean = writeCaptureExifMetadata

    // endregion

    // region showPermissionDialog

    @JvmStatic
    fun setShowPermissionDialog(enabled: Boolean) {
        showPermissionDialog = enabled
    }

    @JvmStatic
    fun isShowPermissionDialog(): Boolean = showPermissionDialog

    // endregion

    // region savePublicPath

    @JvmStatic
    fun setSavePublicPath(enabled: Boolean) {
        savePublicPath = enabled
    }

    @JvmStatic
    fun isSavePublicPath(): Boolean = savePublicPath

    // endregion

    // region showLoading

    @JvmStatic
    fun setShowLoading(enabled: Boolean) {
        showLoading = enabled
    }

    @JvmStatic
    fun isShowLoading(): Boolean = showLoading

    // endregion

    // region albumSheetConfig

    /**
     * 设置半屏相册全局默认配置；传 `null` 恢复 [AlbumSheetConfig] 硬编码默认。
     */
    @JvmStatic
    fun setAlbumSheetConfig(config: AlbumSheetConfig?) {
        albumSheetConfig = config ?: AlbumSheetConfig()
    }

    /** 当前半屏相册全局默认配置。 */
    @JvmStatic
    fun getAlbumSheetConfig(): AlbumSheetConfig = albumSheetConfig

    // endregion

    /**
     * 一次性写入多项默认值；null 表示该项不修改。
     * [folderName] 仅在 [applyFolderName] 为 true 时生效（传空串会清除全局目录名）。
     */
    @JvmStatic
    fun apply(
        folderName: String? = null,
        chooseType: MediaPickerTypeEnum? = null,
        writeCaptureExifMetadata: Boolean? = null,
        showPermissionDialog: Boolean? = null,
        savePublicPath: Boolean? = null,
        showLoading: Boolean? = null,
        albumSheetConfig: AlbumSheetConfig? = null,
        applyFolderName: Boolean = false,
    ) {
        if (applyFolderName) {
            setFolderName(folderName)
        }
        if (chooseType != null) this.chooseType = chooseType
        if (writeCaptureExifMetadata != null) this.writeCaptureExifMetadata = writeCaptureExifMetadata
        if (showPermissionDialog != null) this.showPermissionDialog = showPermissionDialog
        if (savePublicPath != null) this.savePublicPath = savePublicPath
        if (showLoading != null) this.showLoading = showLoading
        if (albumSheetConfig != null) this.albumSheetConfig = albumSheetConfig
    }

    /**
     * 恢复行为类默认（不含 folderName，目录名由宿主业务决定，不在此清除）。
     */
    @JvmStatic
    fun resetBehaviorDefaults() {
        chooseType = MediaPickerTypeEnum.PICK
        writeCaptureExifMetadata = false
        showPermissionDialog = true
        savePublicPath = true
        showLoading = true
        albumSheetConfig = AlbumSheetConfig()
    }
}

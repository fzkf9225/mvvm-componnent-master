package io.coderf.arklab.media

import io.coderf.arklab.core.utils.FileUtil

/**
 * core-media 进程级配置。宿主在 Application 里设一次即可，不必每个控件单独配目录名。
 *
 * 目录名优先级：
 * 1. [MediaBuilder.setDefaultImageSubPath] / [MediaBuilder.setDefaultVideoSubPath] 以及 Form 的 `saveSubPath`
 * 2. 本配置或 `Config.setFolderName` 写入的全局目录名
 * 3. 包名最后一段
 *
 * 与 core-base `Config.setFolderName` 共用 [FileUtil] 中的同一份全局值。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21
 */
object MediaConfig {

    /**
     * 设置全局媒体目录名，例如 `serm`。空串会清除全局值。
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
}

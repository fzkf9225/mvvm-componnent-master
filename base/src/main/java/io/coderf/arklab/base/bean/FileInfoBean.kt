package io.coderf.arklab.base.bean

import androidx.databinding.Bindable

/**
 * 附件实体
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/2/25 14:25
 */
data class FileInfoBean(
    /**
     * 文件ID
     */
    @Bindable
    var fileId: Long? = null,

    /**
     * 用户ID
     */
    @Bindable
    var userId: Long? = null,

    /**
     * 文件名称
     */
    @Bindable
    var fileName: String? = null,

    /**
     * 文件扩展名
     */
    @Bindable
    var extendName: String? = null,

    /**
     * 存储文件地址
     */
    @Bindable
    var fileUrl: String? = null,

    /**
     * 文件大小，单位字节
     */
    @Bindable
    var fileSize: Long? = null,

    /**
     * 存储类型
     */
    @Bindable
    var storageType: Int? = null,

    /**
     * 文件唯一标识
     */
    @Bindable
    var identifier: String? = null,

    /**
     * 缩略图文件ID
     */
    @Bindable
    var thumbnailFileId: Long? = null,

    /**
     * 缩略图访问地址
     */
    @Bindable
    var thumbnailUrl: String? = null,

    /**
     * fileObjectKey
     */
    @Bindable
    var fileObjectKey: String? = null,

    /**
     * thumbnailFileObjectKey
     */
    @Bindable
    var thumbnailFileObjectKey: String? = null,

    /**
     * bucket桶名
     */
    @Bindable
    var bucketName: String? = null,
    /**
     * 创建时间
     */
    @Bindable
    var createTime: String? = null
)
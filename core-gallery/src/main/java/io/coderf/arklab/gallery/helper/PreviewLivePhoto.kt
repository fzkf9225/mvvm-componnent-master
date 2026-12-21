package io.coderf.arklab.gallery.helper

import io.coderf.arklab.common.utils.common.LivePhotoInfo
import io.coderf.arklab.gallery.bean.PreviewInfoBean
import io.coderf.arklab.gallery.bean.PreviewItem

/**
 * 从预览条目解析实况信息。core-base 的 [LivePhotoInfo] 只认附件与 JSON。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 11:30
 */
object PreviewLivePhoto {

    /** 从普通预览条目解析 */
    @JvmStatic
    fun from(item: PreviewItem?): LivePhotoInfo {
        if (item == null) {
            return LivePhotoInfo.EMPTY
        }
        return LivePhotoInfo.parse(item.liveInfo)
    }

    /** 从信息预览条目解析：优先 liveInfo，其次 metaData */
    @JvmStatic
    fun from(bean: PreviewInfoBean?): LivePhotoInfo {
        if (bean == null) {
            return LivePhotoInfo.EMPTY
        }
        val fromItem = from(bean.previewItem)
        if (fromItem.hasMotionVideo() || fromItem.isLivePhoto) {
            return fromItem
        }
        return LivePhotoInfo.parse(bean.metaData)
    }
}

package io.coderf.arklab.ui.api

import io.coderf.arklab.media.enums.MediaPickerTypeEnum

/**
 * 选图模式全局配置
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/25 17:25
 */
object FormPickConfig {
    private var chooseType = MediaPickerTypeEnum.PICK

    fun setPickType(pickType: MediaPickerTypeEnum){
        this.chooseType = pickType
    }

    public fun getPickType() = chooseType
}
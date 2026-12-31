package io.coderf.arklab.common.widget.gridmenu

import android.view.View
import io.coderf.arklab.common.bean.GridMenuBean

/**
 * 默认菜单 item 绑定完成后的装饰回调，用于追加业务自定义展示。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/31 12:00
 */
fun interface GridMenuItemDecorator {

    /**
     * 在默认图标、标题、角标绑定之后调用。
     *
     * @param itemView item 根视图
     * @param item 当前菜单数据
     * @param position 该项在当前页内的下标
     */
    fun decorate(itemView: View, item: GridMenuBean, position: Int)
}

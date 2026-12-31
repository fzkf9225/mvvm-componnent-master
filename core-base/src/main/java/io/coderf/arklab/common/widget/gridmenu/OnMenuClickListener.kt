package io.coderf.arklab.common.widget.gridmenu

import android.view.View
import io.coderf.arklab.common.bean.GridMenuBean

/**
 * 网格菜单点击与长按回调。
 *
 * Java 侧需同时实现两个方法；若只需点击，可继承 [OnMenuClickListenerAdapter]。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/31 12:00
 */
interface OnMenuClickListener {

    /**
     * 菜单项点击。
     *
     * @param view 被点击的 item 根视图
     * @param menuBean 对应菜单数据
     * @param position 该项在完整菜单列表中的下标
     */
    fun onMenuClick(view: View, menuBean: GridMenuBean, position: Int)

    /**
     * 菜单项长按。后续编辑模式可复用该回调进入编辑。
     *
     * @param view 被长按的 item 根视图
     * @param menuBean 对应菜单数据
     * @param position 该项在完整菜单列表中的下标
     */
    fun onMenuLongClick(view: View, menuBean: GridMenuBean, position: Int)
}

/**
 * 供 Java 匿名类使用的空实现，只重写需要的回调即可。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/31 12:00
 */
open class OnMenuClickListenerAdapter : OnMenuClickListener {

    /** @see OnMenuClickListener.onMenuClick */
    override fun onMenuClick(view: View, menuBean: GridMenuBean, position: Int) {}

    /** @see OnMenuClickListener.onMenuLongClick */
    override fun onMenuLongClick(view: View, menuBean: GridMenuBean, position: Int) {}
}

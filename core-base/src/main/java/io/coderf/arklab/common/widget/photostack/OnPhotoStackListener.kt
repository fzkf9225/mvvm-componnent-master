package io.coderf.arklab.common.widget.photostack

/**
 * [PhotoStackView] 交互回调。
 *
 * Java 侧匿名实现时需显式覆盖全部方法（Kotlin 接口默认实现不对 Java 暴露为 default）。
 * 也可继承 [PhotoStackListenerAdapter] 只重写需要的回调。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 14:10
 */
interface OnPhotoStackListener {

    /**
     * 点击顶卡（堆叠态）或展开后的某一张。
     *
     * @param index 被点击条目在列表中的下标
     * @param item 对应媒体数据
     */
    fun onItemClick(index: Int, item: PhotoStackItem)

    /**
     * 堆叠翻页结算后的当前顶卡下标。
     *
     * @param index 新顶卡下标
     */
    fun onPageChanged(index: Int) {}

    /**
     * 展开 / 收起状态变化。
     *
     * @param expanded `true` 已展开为竖排；`false` 已收起为堆叠
     */
    fun onExpandChanged(expanded: Boolean) {}
}

/**
 * 供 Java 匿名类使用的空实现适配器，只重写需要的方法即可。
 *
 * Kotlin 侧可直接实现 [OnPhotoStackListener]，不必使用本适配器。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 14:20
 */
open class PhotoStackListenerAdapter : OnPhotoStackListener {

    /** @see OnPhotoStackListener.onItemClick */
    override fun onItemClick(index: Int, item: PhotoStackItem) {}

    /** @see OnPhotoStackListener.onPageChanged */
    override fun onPageChanged(index: Int) {}

    /** @see OnPhotoStackListener.onExpandChanged */
    override fun onExpandChanged(expanded: Boolean) {}
}

package io.coderf.arklab.common.base.viewbinding

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.base.host.BaseHostActivity

/**
 * Activity MVVM 基类（ViewBinding 轨）。
 *
 * 与 [io.coderf.arklab.common.base.BaseActivity] 共享 [BaseHostActivity]（含 ToolbarShell）。
 * 子类写成 `extends BaseVbActivity<XxxVM, ActivityXxxBinding>` 即可。
 *
 * 不能用 `binding.javaClass`：inflate 执行时 binding 尚未赋值。
 *
 * @author fz
 * @since 1.8
 */
abstract class BaseVbActivity<VM : BaseViewModel, VB : ViewBinding> :
    BaseHostActivity<VM>() {

    /** 正文 ViewBinding。inflate 之后可用。 */
    protected lateinit var binding: VB

    /** 默认从泛型实参解析；中间层未钉死 Binding 类型时可 override。 */
    protected open fun getBindingClass(): Class<VB> {
        return ViewBindingUtil.resolveBindingClass(this)
    }

    /** 默认走 [ViewBindingUtil.inflate]；特殊场景可 override。 */
    protected open fun inflateBinding(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        attachToParent: Boolean
    ): VB {
        return ViewBindingUtil.inflate(getBindingClass(), inflater, parent, attachToParent)
    }

    /** ViewBinding 不依赖 layout id；默认 0。仍保留 Host 链上的 getLayoutId。 */
    override fun getLayoutId(): Int = 0

    override fun attachContentTo(container: ViewGroup) {
        binding = inflateBinding(layoutInflater, container, true)
    }

    override fun attachContentAsRoot() {
        val b = inflateBinding(layoutInflater, null, false)
        binding = b
        setContentView(b.root)
    }

    override fun getContentRoot(): View {
        return binding.root
    }
}

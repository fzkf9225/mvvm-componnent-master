package io.coderf.arklab.common.helper

import io.coderf.arklab.common.base.BaseViewModel
import io.coderf.arklab.common.viewmodel.EmptyViewModel
import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type

/**
 * 从页面类继承链解析具体 ViewModel 类型。
 *
 * 沿 superclass 的泛型实参查找第一个可实例化的 [BaseViewModel] 子类；
 * 找不到时回退 [EmptyViewModel]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/22 9:44
 */
object ViewModelHelper {

    /**
     * 解析 [startClass] 对应的 ViewModel 类型。
     *
     * @param startClass Activity / Fragment 运行时类
     * @return 具体 ViewModel 类；无法解析时为 [EmptyViewModel]
     */
    @JvmStatic
    fun resolveViewModelClass(startClass: Class<*>): Class<out BaseViewModel<*>> {
        var clazz: Class<*>? = startClass
        while (clazz != null && clazz != Any::class.java) {
            val superType = clazz.genericSuperclass
            clazz = clazz.superclass
            if (superType !is ParameterizedType) {
                continue
            }
            resolveFromArgs(superType.actualTypeArguments)?.let { return it }
        }
        return EmptyViewModel::class.java
    }

    @Suppress("UNCHECKED_CAST")
    private fun resolveFromArgs(args: Array<Type>): Class<out BaseViewModel<*>>? {
        args.forEach { arg ->
            val raw = rawClass(arg) ?: return@forEach
            if (BaseViewModel::class.java.isAssignableFrom(raw) &&
                !raw.isInterface &&
                !Modifier.isAbstract(raw.modifiers)
            ) {
                return raw as Class<out BaseViewModel<*>>
            }
        }
        return null
    }

    private fun rawClass(type: Type?): Class<*>? = when (type) {
        is Class<*> -> type
        is ParameterizedType -> type.rawType as? Class<*>
        else -> null
    }
}

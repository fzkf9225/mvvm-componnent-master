package io.coderf.arklab.common.base.viewbinding

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.util.concurrent.ConcurrentHashMap

/**
 * ViewBinding 反射工具。
 *
 * 官方没有 DataBindingUtil 式统一入口。本工具从子类泛型实参解析具体 Binding，
 * 并缓存生成类的 inflate / bind。binding 在 inflate 之前为 null，不能用 binding 的 class。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
object ViewBindingUtil {

    private val BINDING_CLASS = ConcurrentHashMap<Class<*>, Class<out ViewBinding>>()
    private val INFLATE = ConcurrentHashMap<Class<*>, Method>()
    private val BIND = ConcurrentHashMap<Class<*>, Method>()

    /**
     * 从宿主类继承链上的泛型实参解析 ViewBinding 类型。
     *
     * 要求业务类写成 `BaseVbActivity<XxxVM, ActivityXxxBinding>`，
     * Binding 必须是具体生成类，不能停在 `VB : ViewBinding`。
     */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun <VB : ViewBinding> resolveBindingClass(host: Any): Class<VB> {
        val hostClass = host.javaClass
        val cached = BINDING_CLASS[hostClass]
        if (cached != null) {
            return cached as Class<VB>
        }
        val found = findBindingClass(hostClass)
        val raced = BINDING_CLASS.putIfAbsent(hostClass, found)
        return (raced ?: found) as Class<VB>
    }

    private fun findBindingClass(start: Class<*>): Class<out ViewBinding> {
        var clazz: Class<*>? = start
        while (clazz != null && clazz != Any::class.java) {
            val superType = clazz.genericSuperclass
            clazz = clazz.superclass
            if (superType !is ParameterizedType) {
                continue
            }
            for (arg in superType.actualTypeArguments) {
                val raw = rawClass(arg)
                if (raw != null
                    && ViewBinding::class.java.isAssignableFrom(raw)
                    && raw != ViewBinding::class.java
                ) {
                    @Suppress("UNCHECKED_CAST")
                    return raw as Class<out ViewBinding>
                }
            }
        }
        throw IllegalStateException(
            "Cannot resolve ViewBinding from generics of " + start.name
                    + ". Write a concrete XxxBinding on the superclass, e.g. "
                    + "BaseVbActivity<XxxViewModel, ActivityXxxBinding>. "
                    + "Or override getBindingClass()."
        )
    }

    private fun rawClass(type: Type?): Class<*>? {
        if (type is Class<*>) {
            return type
        }
        if (type is ParameterizedType) {
            val raw = type.rawType
            if (raw is Class<*>) {
                return raw
            }
        }
        return null
    }

    /** 按宿主泛型解析 Binding 类并 inflate。 */
    @JvmStatic
    fun <VB : ViewBinding> inflate(
        host: Any,
        inflater: LayoutInflater,
        parent: ViewGroup?,
        attachToParent: Boolean
    ): VB {
        return inflate(resolveBindingClass(host), inflater, parent, attachToParent)
    }

    /** 等价于 `XxxBinding.inflate(inflater, parent, attachToParent)`。 */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun <VB : ViewBinding> inflate(
        bindingClass: Class<VB>,
        inflater: LayoutInflater,
        parent: ViewGroup?,
        attachToParent: Boolean
    ): VB {
        return try {
            val method = INFLATE.computeIfAbsent(bindingClass) { resolveInflate(it) }
            method.invoke(null, inflater, parent, attachToParent) as VB
        } catch (e: RuntimeException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException(
                "ViewBinding.inflate failed: " + bindingClass.name, e
            )
        }
    }

    /** 等价于 `XxxBinding.bind(root)`（已有根 View 时）。 */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun <VB : ViewBinding> bind(
        bindingClass: Class<VB>,
        root: View
    ): VB {
        return try {
            val method = BIND.computeIfAbsent(bindingClass) { resolveBind(it) }
            method.invoke(null, root) as VB
        } catch (e: RuntimeException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException(
                "ViewBinding.bind failed: " + bindingClass.name, e
            )
        }
    }

    private fun resolveInflate(bindingClass: Class<*>): Method {
        return try {
            val method = bindingClass.getMethod(
                "inflate",
                LayoutInflater::class.java,
                ViewGroup::class.java,
                Boolean::class.javaPrimitiveType
            )
            method.isAccessible = true
            method
        } catch (e: NoSuchMethodException) {
            throw IllegalArgumentException(
                bindingClass.name
                        + " has no inflate(LayoutInflater, ViewGroup, boolean). "
                        + "Is it a generated ViewBinding?",
                e
            )
        }
    }

    private fun resolveBind(bindingClass: Class<*>): Method {
        return try {
            val method = bindingClass.getMethod("bind", View::class.java)
            method.isAccessible = true
            method
        } catch (e: NoSuchMethodException) {
            throw IllegalArgumentException(
                bindingClass.name + " has no bind(View).", e
            )
        }
    }
}

package io.coderf.arklab.common.base.viewbinding;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewbinding.ViewBinding;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ViewBinding 反射工具。
 * <p>
 * 官方没有 {@code DataBindingUtil} 式统一入口。本工具：
 * <ul>
 *   <li>从子类泛型实参解析具体 {@code XxxBinding}（无需再写 {@code getBindingClass()}）</li>
 *   <li>调用并缓存生成类的 {@code inflate} / {@code bind}</li>
 * </ul>
 * 注意：{@code binding} 在 inflate 之前为 null，不能用 {@code binding.getClass()}。
 * </p>
 *
 * @author fz
 * @since 2.2.0
 */
public final class ViewBindingUtil {

    private static final ConcurrentHashMap<Class<?>, Class<? extends ViewBinding>> BINDING_CLASS =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Method> INFLATE =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Method> BIND =
            new ConcurrentHashMap<>();

    private ViewBindingUtil() {
    }

    /**
     * 从宿主类继承链上的泛型实参解析 ViewBinding 类型。
     * <p>
     * 要求业务类写成 {@code extends BaseVbActivity<XxxVM, ActivityXxxBinding>}，
     * Binding 必须是具体生成类，不能停在 {@code VB extends ViewBinding}。
     * </p>
     */
    @NonNull
    @SuppressWarnings("unchecked")
    public static <VB extends ViewBinding> Class<VB> resolveBindingClass(@NonNull Object host) {
        Class<?> hostClass = host.getClass();
        Class<? extends ViewBinding> cached = BINDING_CLASS.get(hostClass);
        if (cached != null) {
            return (Class<VB>) cached;
        }
        Class<? extends ViewBinding> found = findBindingClass(hostClass);
        Class<? extends ViewBinding> raced = BINDING_CLASS.putIfAbsent(hostClass, found);
        return (Class<VB>) (raced != null ? raced : found);
    }

    @NonNull
    private static Class<? extends ViewBinding> findBindingClass(@NonNull Class<?> start) {
        Class<?> clazz = start;
        while (clazz != null && clazz != Object.class) {
            Type superType = clazz.getGenericSuperclass();
            clazz = clazz.getSuperclass();
            if (!(superType instanceof ParameterizedType)) {
                continue;
            }
            for (Type arg : ((ParameterizedType) superType).getActualTypeArguments()) {
                Class<?> raw = rawClass(arg);
                if (raw != null
                        && ViewBinding.class.isAssignableFrom(raw)
                        && raw != ViewBinding.class) {
                    @SuppressWarnings("unchecked")
                    Class<? extends ViewBinding> bindingClass = (Class<? extends ViewBinding>) raw;
                    return bindingClass;
                }
            }
        }
        throw new IllegalStateException(
                "Cannot resolve ViewBinding from generics of " + start.getName()
                        + ". Write a concrete XxxBinding on the superclass, e.g. "
                        + "BaseVbActivity<XxxViewModel, ActivityXxxBinding>. "
                        + "Or override getBindingClass().");
    }

    @Nullable
    private static Class<?> rawClass(@Nullable Type type) {
        if (type instanceof Class<?>) {
            return (Class<?>) type;
        }
        if (type instanceof ParameterizedType) {
            Type raw = ((ParameterizedType) type).getRawType();
            if (raw instanceof Class<?>) {
                return (Class<?>) raw;
            }
        }
        return null;
    }

    /**
     * 按宿主泛型解析 Binding 类并 inflate。
     */
    @NonNull
    public static <VB extends ViewBinding> VB inflate(
            @NonNull Object host,
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup parent,
            boolean attachToParent) {
        return inflate(resolveBindingClass(host), inflater, parent, attachToParent);
    }

    /**
     * 等价于 {@code XxxBinding.inflate(inflater, parent, attachToParent)}。
     */
    @NonNull
    @SuppressWarnings("unchecked")
    public static <VB extends ViewBinding> VB inflate(
            @NonNull Class<VB> bindingClass,
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup parent,
            boolean attachToParent) {
        try {
            Method method = INFLATE.computeIfAbsent(bindingClass, ViewBindingUtil::resolveInflate);
            return (VB) method.invoke(null, inflater, parent, attachToParent);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "ViewBinding.inflate failed: " + bindingClass.getName(), e);
        }
    }

    /**
     * 等价于 {@code XxxBinding.bind(root)}（已有根 View 时）。
     */
    @NonNull
    @SuppressWarnings("unchecked")
    public static <VB extends ViewBinding> VB bind(
            @NonNull Class<VB> bindingClass,
            @NonNull View root) {
        try {
            Method method = BIND.computeIfAbsent(bindingClass, ViewBindingUtil::resolveBind);
            return (VB) method.invoke(null, root);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(
                    "ViewBinding.bind failed: " + bindingClass.getName(), e);
        }
    }

    @NonNull
    private static Method resolveInflate(@NonNull Class<?> bindingClass) {
        try {
            Method method = bindingClass.getMethod(
                    "inflate", LayoutInflater.class, ViewGroup.class, boolean.class);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(
                    bindingClass.getName()
                            + " has no inflate(LayoutInflater, ViewGroup, boolean). "
                            + "Is it a generated ViewBinding?",
                    e);
        }
    }

    @NonNull
    private static Method resolveBind(@NonNull Class<?> bindingClass) {
        try {
            Method method = bindingClass.getMethod("bind", View.class);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(
                    bindingClass.getName() + " has no bind(View).", e);
        }
    }
}

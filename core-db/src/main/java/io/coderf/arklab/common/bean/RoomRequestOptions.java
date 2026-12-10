package io.coderf.arklab.common.bean;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.coderf.arklab.core.request.LoadingCancelPolicy;

/**
 * Room 数据仓库请求时的行为配置，属于 {@code core-db}。
 * <p>
 * <b>协程栈</b>（{@link io.coderf.arklab.core.db.BaseRoomRepository}）：已改为显式参数
 * {@code execute(timeoutSeconds, throwOnEmptyList, block)}，<strong>不再使用本类</strong>；
 * UI 由 ViewModel {@code launchRequest(RequestOptions)} 配置。
 * <p>
 * <b>Rx 栈</b>（{@link io.coderf.arklab.common.repository.RoomRepositoryImpl}）：本类仍然生效；
 * Loading 经 {@link io.coderf.arklab.core.request.RequestUi}；错误展示由订阅方负责。
 *
 * <p><b>典型用法：</b></p>
 * <pre>{@code
 * // 协程：UI 在 ViewModel；仓库只配数据面
 * // repository.execute(timeoutSeconds = 30) { dao.findAllSuspend() }
 * // ViewModel: launchRequest(RequestOptions.cancellable()) { repo.findAll().collectSuccess { } }
 *
 * // Rx 存量：showLoading 仍走 RequestUi
 * repository.insert(person, true);
 * }</pre>
 *
 * @see io.coderf.arklab.common.repository.RoomRepositoryImpl
 * @see io.coderf.arklab.core.db.BaseRoomRepository
 * @see ApiRequestOptions
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @updated 2026/12/3
 */
public class RoomRequestOptions {

    /** 是否显示加载框 */
    private boolean showDialog = false;
    /** 加载框提示文案 */
    private String dialogMessage = "正在加载，请稍后...";
    /** 是否启用加载文案动态省略号 */
    private boolean enableDynamicEllipsis = true;
    /**
     * Loading 用户取消策略；默认 {@link LoadingCancelPolicy#None}。
     */
    @NonNull
    private LoadingCancelPolicy loadingCancelPolicy = LoadingCancelPolicy.None;
    /**
     * 超时时间（秒）。≤0 表示不超时。
     * Rx 走 {@code timeout(seconds)}；协程栈走 {@code withTimeout(seconds)}。
     */
    private long timeoutSeconds = 15L;
    /**
     * 查询类结果为空列表时是否抛出 {@link io.coderf.arklab.common.base.BaseException}
     * （NOT_FOUND）。条件删除请使用返回影响行数的 {@code delete*Count} API。
     */
    private boolean throwOnEmptyList = false;

    private RoomRequestOptions() {
    }

    /** @return 是否显示加载框 */
    public boolean isShowDialog() {
        return showDialog;
    }

    /** @return 加载框文案 */
    public String getDialogMessage() {
        return dialogMessage;
    }

    /** @return 是否动态省略号 */
    public boolean isEnableDynamicEllipsis() {
        return enableDynamicEllipsis;
    }

    /**
     * @return Loading 用户取消策略
     */
    @NonNull
    public LoadingCancelPolicy getLoadingCancelPolicy() {
        return loadingCancelPolicy;
    }

    /** @return 超时秒数；≤0 表示不超时 */
    public long getTimeoutSeconds() {
        return timeoutSeconds;
    }

    /** @return 空列表是否按业务异常处理 */
    public boolean isThrowOnEmptyList() {
        return throwOnEmptyList;
    }

    /**
     * 与 Builder 字段默认值一致：无 Loading、15s 超时。
     * 错误 UI 由 ViewModel {@code launchRequest} / 订阅方处理，本 Options 不再声明无效 deliver/toast 字段。
     */
    public static RoomRequestOptions defaults() {
        return new Builder().build();
    }

    /**
     * 静默模式：无 Loading（对齐网络 RequestOptions.silent() 的遮罩语义）。
     * 不抛空列表异常（除非 Builder 另行设置）。
     */
    public static RoomRequestOptions silent() {
        return new Builder()
                .setShowDialog(false)
                .build();
    }

    /**
     * @deprecated 错误 Toast 由网络/ViewModel RequestOptions 控制；Room 选项不再含 toast 开关。
     *             等价于 {@link #defaults()}。
     */
    @Deprecated
    public static RoomRequestOptions noToast() {
        return defaults();
    }

    /**
     * 不设置超时（适合大批量写入 / 复杂查询）。
     */
    public static RoomRequestOptions noTimeout() {
        return new Builder().setTimeoutSeconds(0).build();
    }

    /**
     * 仅显示 Loading，使用自定义文案。
     *
     * @param message 加载提示
     */
    public static RoomRequestOptions withLoading(@NonNull String message) {
        return new Builder()
                .setShowDialog(true)
                .setDialogMessage(message)
                .build();
    }

    /**
     * 可取消 Loading：取消请求后留在当前页（对齐网络 {@code RequestOptions.cancellable()}）。
     */
    @NonNull
    public static RoomRequestOptions cancellable() {
        return new Builder()
                .setShowDialog(true)
                .setLoadingCancelPolicy(LoadingCancelPolicy.CancelRequest)
                .build();
    }

    /**
     * 可取消 Loading：取消后离开当前页（对齐网络 {@code RequestOptions.cancellableExit()}）。
     */
    @NonNull
    public static RoomRequestOptions cancellableExit() {
        return new Builder()
                .setShowDialog(true)
                .setLoadingCancelPolicy(LoadingCancelPolicy.CancelRequestAndExit)
                .build();
    }

    /**
     * 插入操作的默认配置（兼容 {@code insert(obj, showLoading)}）。
     *
     * @param showLoading 是否显示加载框
     * @param enableDynamicEllipsis 是否动态省略号
     */
    public static RoomRequestOptions insert(boolean showLoading, boolean enableDynamicEllipsis) {
        if (!showLoading) {
            return silent();
        }
        return new Builder()
                .setShowDialog(true)
                .setDialogMessage("正在插入数据,请稍后...")
                .setEnableDynamicEllipsis(enableDynamicEllipsis)
                .build();
    }

    /**
     * 删除操作的默认配置（配合 {@code delete*Count} 等返回影响行数的 API）。
     */
    public static RoomRequestOptions delete(boolean showLoading, boolean enableDynamicEllipsis) {
        if (!showLoading) {
            return silent();
        }
        return new Builder()
                .setShowDialog(true)
                .setDialogMessage("正在删除数据,请稍后...")
                .setEnableDynamicEllipsis(enableDynamicEllipsis)
                .build();
    }

    /** 更新操作的默认配置 */
    public static RoomRequestOptions update(boolean showLoading, boolean enableDynamicEllipsis) {
        if (!showLoading) {
            return silent();
        }
        return new Builder()
                .setShowDialog(true)
                .setDialogMessage("正在更新数据,请稍后...")
                .setEnableDynamicEllipsis(enableDynamicEllipsis)
                .build();
    }

    /**
     * 查询操作的默认配置。
     * <p>列表查询默认 {@code throwOnEmptyList=false}：空表是合法结果，且观察型 Flowable
     * 在空表后仍要收到后续 insert。单行「必须有数据」请显式
     * {@link Builder#setThrowOnEmptyList(boolean)}。</p>
     */
    public static RoomRequestOptions query(boolean showLoading, boolean enableDynamicEllipsis) {
        return new Builder()
                .setShowDialog(showLoading)
                .setDialogMessage("正在查询数据,请稍后...")
                .setEnableDynamicEllipsis(enableDynamicEllipsis)
                .setThrowOnEmptyList(false)
                .build();
    }

    /**
     * 构建器，用于完全自定义 Room 请求行为。
     */
    public static class Builder {
        private final RoomRequestOptions options = new RoomRequestOptions();

        /** @param showDialog 是否显示加载框 */
        public Builder setShowDialog(boolean showDialog) {
            options.showDialog = showDialog;
            return this;
        }

        /** @param dialogMessage 加载文案 */
        public Builder setDialogMessage(String dialogMessage) {
            options.dialogMessage = dialogMessage;
            return this;
        }

        /** @param enableDynamicEllipsis 动态省略号 */
        public Builder setEnableDynamicEllipsis(boolean enableDynamicEllipsis) {
            options.enableDynamicEllipsis = enableDynamicEllipsis;
            return this;
        }

        /**
         * @param loadingCancelPolicy Loading 用户取消策略
         */
        public Builder setLoadingCancelPolicy(@NonNull LoadingCancelPolicy loadingCancelPolicy) {
            options.loadingCancelPolicy = loadingCancelPolicy != null
                    ? loadingCancelPolicy
                    : LoadingCancelPolicy.None;
            return this;
        }

        /**
         * @param timeoutSeconds 超时（秒）；≤0 表示不超时
         */
        public Builder setTimeoutSeconds(long timeoutSeconds) {
            options.timeoutSeconds = timeoutSeconds;
            return this;
        }

        /** @param throwOnEmptyList 空列表是否抛业务异常 */
        public Builder setThrowOnEmptyList(boolean throwOnEmptyList) {
            options.throwOnEmptyList = throwOnEmptyList;
            return this;
        }

        public RoomRequestOptions build() {
            return options;
        }
    }
}

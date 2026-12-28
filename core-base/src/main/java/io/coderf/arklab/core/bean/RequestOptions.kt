package io.coderf.arklab.core.bean

import io.coderf.arklab.core.request.LoadingCancelPolicy

/**
 * `launchRequest` 的 Loading / 错误交付选项（写入 [io.coderf.arklab.core.ui.state.ScreenChrome]，
 * 由宿主渲染；不是旧版「bind RequestUi Host」入口）。
 *
 * 仅供 [io.coderf.arklab.common.base.BaseViewModel.launchRequest] /
 * `collectSuccess` / `collectRequest` / `awaitSuccess` / `awaitRequest` 使用。
 * [io.coderf.arklab.common.utils.download.DownloadClient] **不**消费本类：下载数据面用
 * [DownloadConfig][io.coderf.arklab.common.utils.download.core.config.DownloadConfig]，
 * Loading / 错误交由外层 `launchRequest(本类)` + `downloadResult().awaitSuccess()`。
 *
 * 仓库数据面（鉴权重试 / 退避 / 超时）请在
 * [io.coderf.arklab.core.network.BaseNetworkRepository.request] 上直接传参，
 * **不要**再塞进本类。
 *
 * 下载场景默认建议 [noLoading]（进度看通知栏）；需要全屏转圈时用
 * [cancellable] / [cancellableExit]，再 [copy] 改 `loadingMessage`。
 *
 * ## 场景工厂（推荐简单场景直接用）
 *
 * | 场景 | 推荐 | Loading | 错误进 chrome | Toast | 取消策略 |
 * |------|------|---------|---------------|-------|----------|
 * | 普通进页 / 按钮，不可取消 | [defaults] | 有 | 是 | 是 | None |
 * | 可取消，取消后留在当前页 | [cancellable] | 有 | 是 | 是 | CancelRequest |
 * | 可取消，取消后离开当前页 | [cancellableExit] | 有 | 是 | 是 | CancelRequestAndExit |
 * | 不要转圈，失败仍提示 | [noLoading] | 无 | 是 | 是 | None |
 * | 不要转圈，失败也不进 chrome | [silent] | 无 | **否** | — | None |
 * | 要 Loading，但不弹 Toast | [noToast] | 有 | 是 | **否** | None |
 *
 * **[noLoading] 与 [silent] 易混**：前者只关 Loading，错误仍 Toast / chrome；后者连错误 UI 一并关闭
 * （适合本地草稿、自管 onError、或明确挂静默通道的场景）。不要把「不要转圈」写成 [silent]。
 *
 * ## 组合（工厂是起点，不是互斥终点）
 *
 * 各工厂返回的是完整快照，不能「两个工厂相加」。需要交叉时用 [copy] 或 [builder]：
 *
 * ```
 * // 可取消 + 不弹 Toast
 * RequestOptions.cancellable().copy(showErrorToast = false)
 * // 无 Loading，但自定义错误文案
 * RequestOptions.noLoading().copy(errorToastMessage = "加载失败")
 * // 更复杂：builder 从头拼
 * RequestOptions.builder()
 *     .showLoading(true)
 *     .loadingCancelPolicy(LoadingCancelPolicy.CancelRequest)
 *     .showErrorToast(false)
 *     .build()
 * ```
 *
 * @author fz
 * @version 2.4
 * @since 1.0
 * @updated 2026/12/16
 */
data class RequestOptions(
    /**
     * 是否展示加载 dialog（仅 [io.coderf.arklab.common.base.BaseViewModel.launchRequest] 生效）。
     */
    val showLoading: Boolean = true,
    /**
     * 加载框文字内容（仅 launchRequest 生效）。
     */
    val loadingMessage: String = "正在加载，请稍后...",
    /**
     * 是否显示加载框文中尾部追加动态...的效果（仅 launchRequest 生效）。
     */
    val enableDynamicEllipsis: Boolean = true,
    /**
     * Loading 用户取消策略（仅 launchRequest 生效）；默认 [LoadingCancelPolicy.None]。
     */
    val loadingCancelPolicy: LoadingCancelPolicy = LoadingCancelPolicy.None,
    /**
     * 是否把业务错误写入 chrome 并由宿主展示（`collectSuccess` / `collectRequest` /
     * `awaitSuccess` / `awaitRequest` 生效）。
     */
    val deliverErrorToUi: Boolean = true,
    /**
     * 是否弹出错误 Toast（仅 chrome → 宿主路径生效）。
     * 仅在 [deliverErrorToUi] 为 true 时生效；为 false 时仍会走 showError，但文案置空以免弹 Toast。
     */
    val showErrorToast: Boolean = true,
    /**
     * 覆盖错误 Toast 文案；null / 空则用服务端或转换后的原文（仅 chrome → 宿主路径生效）。
     */
    val errorToastMessage: String? = null
) {
    class Builder {
        /** 是否展示加载 dialog */
        private var showLoading: Boolean = true
        /** 加载框文字内容 */
        private var loadingMessage: String = "正在加载，请稍后..."
        /** 是否显示加载框文中尾部追加动态...的效果 */
        private var enableDynamicEllipsis: Boolean = true
        /** Loading 用户取消策略 */
        private var loadingCancelPolicy: LoadingCancelPolicy = LoadingCancelPolicy.None
        /** 是否把业务错误写入 chrome 并由宿主展示 */
        private var deliverErrorToUi: Boolean = true
        /** 是否弹出错误 Toast */
        private var showErrorToast: Boolean = true
        /** 覆盖错误 Toast 文案 */
        private var errorToastMessage: String? = null

        fun showLoading(value: Boolean) = apply { showLoading = value }
        fun loadingMessage(value: String) = apply { loadingMessage = value }
        fun enableDynamicEllipsis(value: Boolean) = apply { enableDynamicEllipsis = value }
        /** @param value Loading 用户取消策略 */
        fun loadingCancelPolicy(value: LoadingCancelPolicy) = apply { loadingCancelPolicy = value }
        fun deliverErrorToUi(value: Boolean) = apply { deliverErrorToUi = value }
        fun showErrorToast(value: Boolean) = apply { showErrorToast = value }
        fun errorToastMessage(value: String?) = apply { errorToastMessage = value }

        fun build() = RequestOptions(
            showLoading = showLoading,
            loadingMessage = loadingMessage,
            enableDynamicEllipsis = enableDynamicEllipsis,
            loadingCancelPolicy = loadingCancelPolicy,
            deliverErrorToUi = deliverErrorToUi,
            showErrorToast = showErrorToast,
            errorToastMessage = errorToastMessage
        )
    }

    companion object {
        /** 全部字段走默认值：有 loading、错误进 UI、Loading 不可取消。 */
        @JvmStatic
        fun defaults() = RequestOptions()

        /**
         * 不展示 Loading；错误仍写入 chrome（含 Toast）。
         * 适用于附属请求、后台刷新、驾驶舱拉数等「不要转圈但失败要提示」的场景。
         *
         * 与 [silent] 不同：silent 会关闭 [deliverErrorToUi]，失败不进 chrome。
         */
        @JvmStatic
        fun noLoading() = RequestOptions(showLoading = false)

        /**
         * 静默请求：不展示 loading，也不把错误写入 chrome（无 Toast / 错误出口）。
         * 适用于本地草稿、自管 onError、或明确挂静默通道的场景。
         *
         * 「只要不要转圈、失败仍要提示」请用 [noLoading]，不要用本方法。
         */
        @JvmStatic
        fun silent() = RequestOptions(showLoading = false, deliverErrorToUi = false)

        /**
         * 保留 loading / 错误回调，但不弹 Toast（对齐旧版 setShowToast(false)）。
         * 取消策略仍为 [LoadingCancelPolicy.None]；若需可取消请
         * `cancellable().copy(showErrorToast = false)`。
         */
        @JvmStatic
        fun noToast() = RequestOptions(showErrorToast = false)

        /**
         * 可取消 Loading：取消请求后留在当前页。
         * 适用于按钮触发的查询 / 刷新。
         * 若同时不需要 Toast：`cancellable().copy(showErrorToast = false)`。
         */
        @JvmStatic
        fun cancellable() = RequestOptions(
            loadingCancelPolicy = LoadingCancelPolicy.CancelRequest
        )

        /**
         * 可取消 Loading：取消请求后离开当前页。
         * 适用于进入页立刻拉数且可中断的场景。
         */
        @JvmStatic
        fun cancellableExit() = RequestOptions(
            loadingCancelPolicy = LoadingCancelPolicy.CancelRequestAndExit
        )

        /** 自定义选项入口；简单场景优先用工厂方法，交叉场景可用工厂 + [copy] 或本 builder。 */
        @JvmStatic
        fun builder() = Builder()
    }
}


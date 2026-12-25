package io.coderf.arklab.core.ui.state

/**
 * 内容区状态（Loading / 内容 / 空 / 错误）。
 *
 * 只作为屏幕 [ScreenUiState] 里的一个字段，由页面 [render] 内容区；
 * Loading 遮罩、Toast、错误跳转走 [ScreenChrome]，不由本类型驱动。
 *
 * @author fz
 * @version 2.0
 * @since 1.2.0
 * @updated 2026/12/23
 */
sealed class ContentState<out T> {

    /** 初始或主动进入的加载中（整页骨架 / 占位）。 */
    data class Loading(
        val message: String? = null
    ) : ContentState<Nothing>()

    /** 成功持有数据。 */
    data class Success<T>(
        val data: T
    ) : ContentState<T>()

    /** 空数据（列表无项、详情无内容等）。 */
    data class Empty(
        val message: String? = null
    ) : ContentState<Nothing>()

    /** 错误；[retryable] 供 UI 展示重试按钮。 */
    data class Error(
        val message: String? = null,
        val throwable: Throwable? = null,
        val retryable: Boolean = true
    ) : ContentState<Nothing>()

    /** 便捷判断：是否 Loading。 */
    val isLoading: Boolean get() = this is Loading
    /** 便捷判断：是否 Success。 */
    val isSuccess: Boolean get() = this is Success
    /** 便捷判断：是否 Empty。 */
    val isEmpty: Boolean get() = this is Empty
    /** 便捷判断：是否 Error。 */
    val isError: Boolean get() = this is Error

    /** Success 时取数据，否则 null。 */
    fun dataOrNull(): T? = (this as? Success)?.data

    companion object {
        /** 构造 Success 状态。 */
        @JvmStatic
        fun <T> success(data: T): ContentState<T> = Success(data)

        /** 构造 Loading 状态。 */
        @JvmStatic
        fun loading(message: String? = null): ContentState<Nothing> = Loading(message)

        /** 构造 Empty 状态。 */
        @JvmStatic
        fun empty(message: String? = null): ContentState<Nothing> = Empty(message)

        /** 构造 Error 状态。 */
        @JvmStatic
        @JvmOverloads
        fun error(
            message: String? = null,
            throwable: Throwable? = null,
            retryable: Boolean = true
        ): ContentState<Nothing> = Error(message, throwable, retryable)
    }
}

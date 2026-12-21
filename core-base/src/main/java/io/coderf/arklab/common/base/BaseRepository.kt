package io.coderf.arklab.common.base

import io.coderf.arklab.common.repository.IRepository
import io.coderf.arklab.core.request.LoadingCancelPolicy
import io.coderf.arklab.core.request.RequestUi
import io.coderf.arklab.core.utils.CollectionUtil
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.disposables.Disposable
import org.reactivestreams.Subscription

/**
 * Repository 基类。
 *
 * 请求相关 UI 只通过 [requestUi] 触发；由 [BaseViewModel] 注入网络 Host。
 * 不持有页面引用。与遮罩 Loading 绑定且策略非 [LoadingCancelPolicy.None] 的 Rx 订阅，
 * 请额外 [addCancellableDisposable] / [addCancellableSubscription]，
 * 以便 [cancelCancellableRequests] 响应用户取消。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
abstract class BaseRepository : IRepository {

    /** 页面级 Rx 订阅总表（ViewModel onCleared 时 clear）。 */
    protected var compositeDisposable: CompositeDisposable = CompositeDisposable()

    /** Flowable Subscription 总表。 */
    protected val subscriptionList: MutableList<Subscription> = ArrayList()

    /**
     * 可被用户取消 Loading 时一并 dispose 的 Disposable 组。
     * 与 [compositeDisposable] 可同时持有同一 Disposable（二次 dispose 安全）。
     */
    private var cancellableDisposables: CompositeDisposable = CompositeDisposable()

    /** 可被用户取消 Loading 时一并 cancel 的 Subscription 组。 */
    private val cancellableSubscriptions: MutableList<Subscription> = ArrayList()

    /** 当前请求 UI；未绑定时为 null。 */
    var requestUi: RequestUi? = null

    override fun addSubscription(subscription: Subscription) {
        subscriptionList.add(subscription)
    }

    override fun addDisposable(disposable: Disposable) {
        if (compositeDisposable.isDisposed) {
            compositeDisposable = CompositeDisposable()
        }
        compositeDisposable.add(disposable)
    }

    /**
     * 登记可被用户取消的 Disposable（通常在 LoadingCancelPolicy != None 时调用）。
     *
     * @param disposable 本次请求订阅
     */
    fun addCancellableDisposable(disposable: Disposable?) {
        if (disposable == null) {
            return
        }
        if (cancellableDisposables.isDisposed) {
            cancellableDisposables = CompositeDisposable()
        }
        cancellableDisposables.add(disposable)
    }

    /**
     * 登记可被用户取消的 Flowable Subscription。
     *
     * @param subscription 本次请求订阅
     */
    fun addCancellableSubscription(subscription: Subscription?) {
        if (subscription == null) {
            return
        }
        cancellableSubscriptions.add(subscription)
    }

    /**
     * 按取消策略决定是否把本次订阅加入可取消组。
     *
     * @param disposable 本次 Disposable
     * @param policy Loading 取消策略
     */
    fun trackCancellableIfNeeded(
        disposable: Disposable?,
        policy: LoadingCancelPolicy?
    ) {
        if (disposable == null || policy == null || policy == LoadingCancelPolicy.None) {
            return
        }
        addCancellableDisposable(disposable)
    }

    /**
     * 按取消策略决定是否把本次 Subscription 加入可取消组。
     *
     * @param subscription 本次 Subscription
     * @param policy Loading 取消策略
     */
    fun trackCancellableIfNeeded(
        subscription: Subscription?,
        policy: LoadingCancelPolicy?
    ) {
        if (subscription == null || policy == null || policy == LoadingCancelPolicy.None) {
            return
        }
        addCancellableSubscription(subscription)
    }

    /**
     * 取消所有与可取消 Loading 绑定的 Rx 请求。
     * 由 [BaseViewModel.cancelUiRequests] 调用。
     */
    fun cancelCancellableRequests() {
        if (!cancellableDisposables.isDisposed) {
            cancellableDisposables.clear()
        }
        if (CollectionUtil.isNotEmpty(cancellableSubscriptions)) {
            for (subscription in ArrayList(cancellableSubscriptions)) {
                try {
                    subscription.cancel()
                } catch (_: Throwable) {
                    // 忽略已取消等情况
                }
            }
            cancellableSubscriptions.clear()
        }
    }

    override fun remove() {
        compositeDisposable.dispose()
    }

    /** 从总表与可取消组移除指定 Subscription。 */
    fun removeSubscription(subscription: Subscription) {
        subscriptionList.remove(subscription)
        cancellableSubscriptions.remove(subscription)
    }

    override fun clear() {
        cancelCancellableRequests()
        compositeDisposable.clear()
        if (CollectionUtil.isNotEmpty(subscriptionList)) {
            subscriptionList.forEach { it.cancel() }
            subscriptionList.clear()
        }
        requestUi = null
    }
}

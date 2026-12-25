package io.coderf.arklab.demo.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.network.NetworkFlowPagingViewModel
import io.coderf.arklab.demo.bean.NotificationMessageBean
import io.coderf.arklab.demo.bean.RequestNotificationBean
import io.coderf.arklab.demo.repository.DemoFlowPagingRepositoryImpl
import io.coderf.arklab.demo.state.DemoFlowPagingUiState
import javax.inject.Inject

/**
 * 新闻分页 ViewModel（新版 [NetworkFlowPagingViewModel]）。
 *
 * 列表翻页走 `dataFlow`；选中行写入 [DemoFlowPagingUiState]，页面 [render] 画顶部提示。
 * 点击详情走 Flow 重载 [launchRequest]，Loading 可取消。成功 Toast 写入 chrome.notice。
 *
 * 多步串行写法见 [loadThenReloadAsChainSample]（Session + awaitSuccess）。
 *
 * @author fz
 * @version 3.0
 * @since 1.0
 * @updated 2026/12/23
 */
@HiltViewModel
class DemoFlowPagingViewModel @Inject constructor(
    private val flowPagingRepository: DemoFlowPagingRepositoryImpl
) : NetworkFlowPagingViewModel<NotificationMessageBean, RequestNotificationBean, DemoFlowPagingUiState>(
    flowPagingRepository,
    DemoFlowPagingUiState(),
) {

    /**
     * 记录当前选中行，供页面 `render` 展示。
     *
     * @param title 行标题
     * @param position 列表位置
     */
    fun selectItem(title: String?, position: Int) {
        updateState {
            it.copy(
                selectedTitle = title,
                selectedPosition = position,
            )
        }
    }

    /**
     * 按 id 拉详情；成功后 Toast 提示行号与标题。
     */
    fun loadInfoById(id: String, position: Int) {
        launchRequest(
            options = RequestOptions.cancellable(),
            flow = { flowPagingRepository.getInfoById(id) }
        ) { bean ->
            showToast("点击的是第${position}行，内容是：${bean.title}")
        }
    }

    /**
     * **写法参考**：Session + [io.coderf.arklab.core.request.RequestSession.awaitSuccess] 多步串行。
     *
     * Demo 里没有真正的 load→save 链，这里用 [DemoFlowPagingRepositoryImpl.getInfoById] 调两次
     * 模拟「先取数，再依赖结果发下一步」；任一步失败交 chrome 后整链停止。
     * **请勿从页面点击接入**，仅供阅读对照。
     */
    @Suppress("unused")
    fun loadThenReloadAsChainSample(id: String, position: Int) {
        launchRequest(RequestOptions.cancellable()) {
            val first = flowPagingRepository.getInfoById(id).awaitSuccess()
            val second = flowPagingRepository.getInfoById(first.id ?: id).awaitSuccess()
            showToast("点击的是第${position}行，内容是：${second.title}")
        }
    }

    override fun createPagingQuery() = RequestNotificationBean().apply {
        type = "5"
    }
}

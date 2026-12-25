package io.coderf.arklab.demo.viewmodel

import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.core.network.NetworkFlowPagingViewModel
import io.coderf.arklab.core.ui.state.EmptyUiState
import io.coderf.arklab.demo.bean.NotificationMessageBean
import io.coderf.arklab.demo.bean.RequestNotificationBean
import io.coderf.arklab.demo.repository.KtDemoPagingRepositoryImpl
import javax.inject.Inject

/**
 * 新闻分页 ViewModel（新版 [NetworkFlowPagingViewModel]，替代旧 Rx PagingViewModel）。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @updated 2026/12/23
 */
@HiltViewModel
class DemoPagingViewModel @Inject constructor(
    pagingRepository: KtDemoPagingRepositoryImpl
) : NetworkFlowPagingViewModel<NotificationMessageBean, RequestNotificationBean, EmptyUiState>(
    pagingRepository
) {

    override fun createPagingQuery() = RequestNotificationBean().apply {
        type = "5"
    }
}

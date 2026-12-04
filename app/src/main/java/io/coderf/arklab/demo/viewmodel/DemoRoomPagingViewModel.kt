package io.coderf.arklab.demo.viewmodel

import android.app.Application
import dagger.hilt.android.lifecycle.HiltViewModel
import io.coderf.arklab.core.bean.RequestOptions
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RoomPagingQuery
import io.coderf.arklab.core.db.RoomFlowPagingViewModel
import io.coderf.arklab.demo.bean.Person
import io.coderf.arklab.demo.database.PersonDatabase
import io.coderf.arklab.demo.repository.RoomPagingRepositoryImpl
import javax.inject.Inject

/**
 * Room + Paging3 Demo（新版 [RoomFlowPagingViewModel] / [RoomPagingRepositoryImpl]）。
 *
 * 接入形态对齐 [DemoFlowPagingViewModel] / [DemoPagingViewModel]：
 * VM 只写 [createPagingQuery]；列表翻页走仓库默认 fetchPage；页内删除走 [launchRequest]。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @updated 2026/12/4
 */
@HiltViewModel
class DemoRoomPagingViewModel @Inject constructor(
    application: Application
) : RoomFlowPagingViewModel<Person, RoomPagingQuery>(
    application,
    RoomPagingRepositoryImpl(
        PersonDatabase.getInstance(application).personDao
    )
) {

    fun setKeywords(keywords: String?) {
        pagingQuery.keywords = keywords
    }

    override fun createPagingQuery(): RoomPagingQuery {
        return RoomPagingQuery().apply {
            keywordsKey = mutableSetOf("name")
            orderBy = "id"
        }
    }

    /** 删除一条；成功后由页面刷新列表（silent 无遮罩） */
    fun deletePerson(person: Person, onResult: (RequestResult<Unit>) -> Unit) {
        launchRequest(RequestOptions.defaults()) {
            pagingRepository.delete(person).collectRequest(
                onSuccess = { onResult(RequestResult.Success(Unit)) },
                onError = { error -> onResult(RequestResult.Error(error)) }
            )
        }
    }
}

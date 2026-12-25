package io.coderf.arklab.demo.fragment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.core.network.api.ApiRetrofit
import io.coderf.arklab.common.base.BasePagingAdapter
import io.coderf.arklab.common.base.BaseSmartPagingFragment
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.common.widget.dialog.ConfirmDialog
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.demo.activity.VerifyActivity
import io.coderf.arklab.demo.adapter.PagingRoomAdapter
import io.coderf.arklab.demo.bean.Person
import io.coderf.arklab.demo.viewmodel.DemoRoomPagingViewModel
import kotlinx.coroutines.launch

/**
 * RoomSmartPagingFragment：点击编辑回显，长按删除，保存后刷新。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2024/11/6 10:23
 * @updated 2026/12/4
 */
@AndroidEntryPoint
class RoomSmartPagingFragment : BaseSmartPagingFragment<DemoRoomPagingViewModel, Person>() {

    private val editLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                refreshLayout?.let { onRefresh(it) }
            }
        }

    override fun getRecyclerAdapter(): BasePagingAdapter<Person, *> {
        return PagingRoomAdapter()
    }

    override fun initData(bundle: Bundle?) {
        super.initData(bundle)
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mViewModel.dataFlow.collect { pagingData ->
                    adapter?.submitData(viewLifecycleOwner.lifecycle, pagingData)
                }
            }
        }
        refreshLayout?.let { onRefresh(it) }
    }

    override fun onItemClick(view: View, item: Person?, position: Int) {
        super.onItemClick(view, item, position)
        val data = item ?: return
        LogUtil.logger(ApiRetrofit.TAG, "点击编辑：$position,${data.name}")
        val intent = Intent(requireContext(), VerifyActivity::class.java).apply {
            putExtra(VerifyActivity.EXTRA_PERSON_ID, data.id)
        }
        editLauncher.launch(intent)
    }

    fun searcher(keywords: String?) {
        mViewModel.setKeywords(keywords)
        // 与下拉刷新同一入口：refreshData() 换新 Pager + adapter?.refresh()
        refreshLayout?.let { onRefresh(it) }
    }

    /** 新增/编辑成功后刷新，复用基类 onRefresh 链路 */
    fun refreshList() {
        refreshLayout?.let { onRefresh(it) }
    }

    override fun onItemLongClick(view: View, item: Person?, position: Int) {
        super.onItemLongClick(view, item, position)
        val data = item ?: return
        ConfirmDialog(requireContext())
            .setPositiveText("确认删除")
            .setMessage("是否确认删除此行？")
            .setOnPositiveClickListener {
                mViewModel.deletePerson(data) { result ->
                    if (result is RequestResult.Success) {
                        LogUtil.logger(ApiRetrofit.TAG, "删除成功")
                        refreshLayout?.let { onRefresh(it) }
                    } else if (result is RequestResult.Error) {
                        LogUtil.logger(ApiRetrofit.TAG, "删除失败：${result.error}")
                    }
                }
            }
            .builder()
            .show()
    }
}

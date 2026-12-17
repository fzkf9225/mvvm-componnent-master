package io.coderf.arklab.demo.activity

import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.TextUtils
import androidx.activity.result.contract.ActivityResultContracts
import dagger.hilt.android.AndroidEntryPoint
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.demo.bean.UseCase
import io.coderf.arklab.demo.databinding.ActivityUploadBinding
import io.coderf.arklab.demo.viewmodel.UploadViewModel

/**
 * 上传 Demo：Hilt 注入仓库（内部仅 [io.coderf.arklab.ui.api.FileApiService]）。
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/12/17 9:30
 */
@AndroidEntryPoint
class UploadActivity : BaseVbActivity<UploadViewModel, ActivityUploadBinding>() {

    private var useCase: UseCase? = null
    private val selectedUris = mutableListOf<Uri>()

    private val pickFiles = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        selectedUris.clear()
        selectedUris.addAll(uris)
        refreshFileListUi()
    }

    override fun setTitleBar(): String? {
        return null
    }

    override fun initView(savedInstanceState: Bundle?) {
        binding.editUploadPath.setText(mViewModel.defaultUploadPath())

        mViewModel.toast.observe(this) { msg ->
            if (!msg.isNullOrEmpty()) {
                binding.tvResult.text = msg
                showToast(msg)
            }
        }

        mViewModel.progress.observe(this) { p ->
            val percent = p?.percent ?: 0
            binding.progressUpload.progress = percent
            binding.tvProgress.text = "$percent%"
            binding.tvProgressLabel.text = "上传进度（${p.index + 1}/${p.total}）"
        }

        binding.btnPickFiles.setOnClickListener {
            pickFiles.launch(arrayOf("*/*"))
        }

        binding.btnClearFiles.setOnClickListener {
            selectedUris.clear()
            refreshFileListUi()
            binding.progressUpload.progress = 0
            binding.tvProgress.text = "0%"
            binding.tvResult.text = "已清空选择。"
        }

        binding.btnUploadSimple.setOnClickListener {
            applyPathFromInput()
            val uri = selectedUris.firstOrNull()
            if (uri == null) {
                showToast("请先选择文件")
                return@setOnClickListener
            }
            mViewModel.uploadUri(uri, displayName(uri))
        }

        binding.btnUploadParallel.setOnClickListener {
            applyPathFromInput()
            if (selectedUris.isEmpty()) {
                showToast("请先选择文件")
                return@setOnClickListener
            }
            mViewModel.uploadBatchParallel(selectedUris.toList())
        }
        binding.btnUploadSequential.setOnClickListener {
            applyPathFromInput()
            if (selectedUris.isEmpty()) {
                showToast("请先选择文件")
                return@setOnClickListener
            }
            mViewModel.uploadBatchSequential(selectedUris.toList())
        }
    }

    override fun initData(bundle: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            useCase = bundle!!.getParcelable("args", UseCase::class.java)
        } else {
            useCase = bundle!!.getParcelable("args")
        }
        toolbarBind?.toolbarConfig?.title = useCase?.name
    }

    private fun applyPathFromInput() {
        val path = binding.editUploadPath.text?.toString()?.trim().orEmpty()
        mViewModel.uploadPathOverride = path.takeIf { it.isNotEmpty() }
    }

    private fun refreshFileListUi() {
        if (selectedUris.isEmpty()) {
            binding.tvFileList.text = "尚未选择文件"
            binding.tvFileCount.text = "0 个文件"
            return
        }
        binding.tvFileCount.text = "${selectedUris.size} 个文件"
        binding.tvFileList.text = selectedUris.mapIndexed { i, uri ->
            "${i + 1}. ${displayName(uri)}"
        }.joinToString("\n")
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    }
}

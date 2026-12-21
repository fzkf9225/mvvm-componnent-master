package io.coderf.arklab.common.base

import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.MutableLiveData
import androidx.viewbinding.ViewBinding
import io.coderf.arklab.common.R
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity
import io.coderf.arklab.common.bean.base.ToolbarConfig
import io.coderf.arklab.common.databinding.BaseActivityTitleSearchBinding
import io.coderf.arklab.common.utils.theme.EdgeToEdgeHelper
import io.coderf.arklab.common.widget.customview.CustomSearchEditText

/**
 * 带搜索框的标题栏 Activity（ViewBinding）。
 *
 * 外壳 [R.layout.base_activity_title_search]；正文由子类 Binding 泛型 inflate 到
 * `searcher_title_container`。Toolbar 外观由 [ToolbarConfig] 命令式套用。
 *
 * @param VM ViewModel 类型
 * @param VB 正文 ViewBinding 类型
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
abstract class BaseSearchTitleActivity<VM : BaseViewModel, VB : ViewBinding> :
    BaseVbActivity<VM, VB>() {

    /** 搜索标题栏外壳 Binding；[initToolbar] 之后可用。 */
    protected var searchBinding: BaseActivityTitleSearchBinding? = null

    /** 当前搜索关键字；清空时为 null。 */
    val keywordsLiveData = MutableLiveData<String>()

    override fun hasToolBar(): Boolean {
        // 使用独立 search 外壳，不走 base_activity_constraint
        return false
    }

    override fun initToolbar() {
        val shell = BaseActivityTitleSearchBinding.inflate(layoutInflater)
        searchBinding = shell
        setContentView(shell.root)

        val config = createdToolbarConfig()
        applySearchShellConfig(config)
        applySearchToolbarHeight(config)

        binding = inflateBinding(layoutInflater, shell.searcherTitleContainer, true)

        if (shouldApplyEdgeToEdge()) {
            // 正文只吃导航栏；状态栏由 MaterialToolbar insets 承担
            EdgeToEdgeHelper.applyNavigationBarInsets(
                shell.searcherTitleContainer, shouldAdjustBottomForIme()
            )
        }

        shell.searchToolBar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    /**
     * 将原布局 DataBinding 表达式改为命令式赋值，契约与 ToolbarConfig 字段一致。
     */
    protected open fun applySearchShellConfig(config: ToolbarConfig) {
        val shell = searchBinding ?: return
        shell.searchToolBar.setBackgroundColor(
            ContextCompat.getColor(this, config.bgColor)
        )
        ToolbarConfig.bindNavigationIcon(
            shell.searchToolBar,
            config.isShowBackButton,
            config.backIconRes,
            ContextCompat.getColor(this, config.backIconColor)
        )
        ToolbarConfig.bindToolbarElevationDp(
            shell.searchToolBar, config.elevationDp
        )
        val hint = config.titleHint
        shell.inputEdit.hint = hint ?: ""
        shell.tvSearch.setTextColor(
            ContextCompat.getColor(this, config.textColor)
        )
    }

    /**
     * 将 [ToolbarConfig.height] 应用到搜索 MaterialToolbar；Edge-to-Edge 时叠加状态栏高度。
     */
    protected open fun applySearchToolbarHeight(config: ToolbarConfig?) {
        val shell = searchBinding
        if (shell == null || config == null) {
            return
        }
        val height = config.height
        val customHeight = config.hasCustomHeight()
        if (shouldApplyEdgeToEdge()) {
            EdgeToEdgeHelper.applyToolbarInsets(
                shell.searchToolBar, height, customHeight,
                config.isKeepStatusBarHeight
            )
        } else {
            EdgeToEdgeHelper.applyToolbarHeight(shell.searchToolBar, height, customHeight)
        }
    }

    override fun initView(savedInstanceState: Bundle?) {
        searchBinding?.inputEdit?.setOnInputSubmitListener(onInputSubmitListener)
        searchBinding?.tvSearch?.setOnClickListener(onSearchClickListener)
    }

    /** 标题栏右侧搜索按钮：把输入框内容写入 [keywordsLiveData]。 */
    protected var onSearchClickListener = View.OnClickListener {
        keywordsLiveData.value = searchBinding?.inputEdit?.text?.toString()
    }

    /** 输入框提交 / 清空回调。 */
    protected var onInputSubmitListener =
        object : CustomSearchEditText.OnInputSubmitListener {
            override fun onInputSubmit(query: String) {
                keywordsLiveData.value = query
            }

            override fun onInputClear() {
                keywordsLiveData.value = null
            }
        }

    /**
     * 默认主题色背景 + onPrimary 返回/文字。
     * 状态栏图标由 [ToolbarConfig.applyStatusBar] 按背景亮度自动决定。
     * 子类可 override 后链式改 hint、字号等，末尾保留 [ToolbarConfig.applyStatusBar]。
     */
    override fun createdToolbarConfig(): ToolbarConfig {
        return ToolbarConfig(this)
            .setTitle(setTitleBar())
            .setTitleHint(getSearchHint())
            .setTextColor(R.color.onPrimary)
            .setBackIconRes(R.drawable.icon_fh)
            .setBgColor(R.color.themeColor)
            .setShowBackButton(true)
            .applyStatusBar()
    }

    /** 搜索框默认 hint；子类可 override。 */
    protected open fun getSearchHint(): String {
        return getString(R.string.please_enter)
    }
}

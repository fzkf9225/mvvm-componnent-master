package io.coderf.arklab.common.base

import android.os.Bundle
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
abstract class BaseSearchTitleActivity<VM : BaseViewModel<*>, VB : ViewBinding> :
    BaseVbActivity<VM, VB>() {

    /** 搜索标题栏外壳 Binding；[initToolbar] 之后可用。 */
    protected lateinit var searchBinding: BaseActivityTitleSearchBinding

    /** 当前搜索关键字；清空时为 null。 */
    val keywordsLiveData = MutableLiveData<String>()

    override fun hasToolBar(): Boolean = false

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
        val shell = searchBinding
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
        shell.inputEdit.hint = config.titleHint.orEmpty()
        shell.tvSearch.setTextColor(
            ContextCompat.getColor(this, config.textColor)
        )
    }

    /**
     * 将 [ToolbarConfig.height] 应用到搜索 MaterialToolbar；Edge-to-Edge 时叠加状态栏高度。
     */
    protected open fun applySearchToolbarHeight(config: ToolbarConfig) {
        val height = config.height
        val customHeight = config.hasCustomHeight()
        if (shouldApplyEdgeToEdge()) {
            EdgeToEdgeHelper.applyToolbarInsets(
                searchBinding.searchToolBar, height, customHeight,
                config.isKeepStatusBarHeight
            )
        } else {
            EdgeToEdgeHelper.applyToolbarHeight(
                searchBinding.searchToolBar, height, customHeight
            )
        }
    }

    override fun initView(savedInstanceState: Bundle?) {
        searchBinding.inputEdit.setOnInputSubmitListener(
            object : CustomSearchEditText.OnInputSubmitListener {
                override fun onInputSubmit(query: String) {
                    keywordsLiveData.value = query
                }

                override fun onInputClear() {
                    keywordsLiveData.value = null
                }
            }
        )
        searchBinding.tvSearch.setOnClickListener {
            keywordsLiveData.value = searchBinding.inputEdit.text?.toString()
        }
    }

    /**
     * 默认主题色背景 + onPrimary 返回/文字。
     * 状态栏图标由 [ToolbarConfig.applyStatusBar] 按背景亮度自动决定。
     * 子类可 override 后链式改 hint、字号等，末尾保留 [ToolbarConfig.applyStatusBar]。
     */
    override fun createdToolbarConfig(): ToolbarConfig =
        ToolbarConfig(this)
            .setTitle(setTitleBar())
            .setTitleHint(getSearchHint())
            .setTextColor(R.color.onPrimary)
            .setBackIconRes(R.drawable.icon_fh)
            .setBgColor(R.color.themeColor)
            .setShowBackButton(true)
            .applyStatusBar()

    /** 搜索框默认 hint；子类可 override。 */
    protected open fun getSearchHint(): String = getString(R.string.please_enter)
}

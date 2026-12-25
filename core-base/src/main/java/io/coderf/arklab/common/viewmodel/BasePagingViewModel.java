package io.coderf.arklab.common.viewmodel;

import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.core.ui.state.EmptyUiState;
import io.coderf.arklab.core.ui.state.ScreenUiState;

/**
 * 分页 ViewModel 基类（无 Repository 泛型）。
 * 仓库由子类构造注入或属性持有；首次拉数请在子类 init / 构造完成后调用 {@link #refreshData()}。
 *
 * <p>屏幕状态由泛型 {@code S} 决定：纯列表页用 {@link EmptyUiState}；
 * 列表之外还有筛选、选中、头部统计时，传入本页自己的 {@link ScreenUiState}。
 * 列表数据仍走 Paging Flow，不要把 {@code PagingData} 放进 {@code uiState}。</p>
 *
 * @param <S> 本页屏幕状态，须实现 {@link ScreenUiState}
 *
 * @author fz
 * @version 4.0
 * @since 1.0
 * @created 2024/11/6 11:36
 * @updated 2026/12/23
 */
public abstract class BasePagingViewModel<S extends ScreenUiState> extends BaseViewModel<S> {

    /**
     * @param initialState 初始屏幕状态，非空
     */
    protected BasePagingViewModel(S initialState) {
        super(initialState);
    }

    /**
     * 无业务字段时使用 {@link EmptyUiState}。
     * 自定义 {@code S} 时请走 {@link #BasePagingViewModel(ScreenUiState)}。
     */
    @SuppressWarnings("unchecked")
    protected BasePagingViewModel() {
        this((S) EmptyUiState.INITIAL);
    }

    public abstract void refreshData();

    /**
     * 是否允许继续加载下一页。
     *
     * <p>默认 true。后端不分页时重写为 false：数据源只请求一次（{@code nextKey} 恒为 null），
     * 列表底部不展示「暂无更多」。这是页面级常量，须在首次 {@link #refreshData()} 之前确定。</p>
     */
    public boolean isLoadMoreEnabled() {
        return true;
    }

}

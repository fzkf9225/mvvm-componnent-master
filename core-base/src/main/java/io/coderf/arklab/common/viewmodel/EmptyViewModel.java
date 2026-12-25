package io.coderf.arklab.common.viewmodel;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.core.ui.state.EmptyUiState;

/**
 * 空壳页 ViewModel，屏幕状态为 [EmptyUiState]。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2024/5/30 17:14
 * @updated 2026/12/23
 */
@HiltViewModel
public class EmptyViewModel extends BaseViewModel<EmptyUiState> {

    @Inject
    public EmptyViewModel() {
        super(EmptyUiState.INITIAL);
    }
}

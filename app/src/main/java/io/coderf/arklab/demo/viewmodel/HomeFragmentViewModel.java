package io.coderf.arklab.demo.viewmodel;



import androidx.lifecycle.DefaultLifecycleObserver;

import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.core.ui.state.EmptyUiState;

/**
 * HomeFragmentViewModel 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/4/27 14:58
 */
public class HomeFragmentViewModel extends BaseViewModel<EmptyUiState> implements DefaultLifecycleObserver {

    public HomeFragmentViewModel() {
        super(EmptyUiState.INITIAL);
    }

}

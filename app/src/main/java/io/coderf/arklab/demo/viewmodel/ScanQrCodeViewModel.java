package io.coderf.arklab.demo.viewmodel;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.coderf.arklab.common.base.BaseViewModel;
import io.coderf.arklab.demo.state.ScanQrCodeUiState;

/**
 * 二维码演示页：扫码 / 识码结果文案写入 [ScanQrCodeUiState]。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2023/11/9 9:26
 * @updated 2026/12/25
 */
@HiltViewModel
public class ScanQrCodeViewModel extends BaseViewModel<ScanQrCodeUiState> {

    @Inject
    public ScanQrCodeViewModel() {
        super(new ScanQrCodeUiState());
    }

    /**
     * 更新页内结果 / 提示文案，由页面 [io.coderf.arklab.demo.activity.ScanQrCodeActivity] 的 render 展示。
     *
     * @param text 要展示的文案
     */
    public void showInfo(@NonNull String text) {
        updateState(state -> state.copy(state.getChrome(), text));
    }
}

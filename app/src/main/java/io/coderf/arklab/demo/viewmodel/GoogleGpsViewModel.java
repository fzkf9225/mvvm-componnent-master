package io.coderf.arklab.demo.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;

import io.coderf.arklab.common.base.BaseViewModel;

/**
 * Demo 页 ViewModel。定位启停请统一走 {@link io.coderf.arklab.gnss.api.GpsStarter}，
 * 不再在此直接 bind {@link io.coderf.arklab.gnss.service.GpsService}。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 */
public class GoogleGpsViewModel extends BaseViewModel {

    public GoogleGpsViewModel(@NonNull Application application) {
        super(application);
    }
}

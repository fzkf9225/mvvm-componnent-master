package io.coderf.arklab.user.activity;
import androidx.annotation.NonNull;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.common.widget.gallery.PreviewPhotoDialog;
import io.coderf.arklab.user.R;
import io.coderf.arklab.user.databinding.TechnicalSupportActivityBinding;

/**
 * 技术支持
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2019/12/23
 */
@AndroidEntryPoint
public class TechnicalSupportActivity extends BaseVbActivity<EmptyViewModel, TechnicalSupportActivityBinding> {
@Override
    public String setTitleBar() {
        return "技术支持";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        binding.imageQrCode.setOnClickListener(v -> new PreviewPhotoDialog(this)
                .createImageResInfo(R.mipmap.icon_wechat)
                .currentPosition(0)
                .show());
    }

    @Override
    public void initData(Bundle bundle) {

    }

    /**
     * show the MainActivity
     *
     * @param context context
     */
    public static void show(Context context, Bundle bundle) {
        Intent intent = new Intent(context, TechnicalSupportActivity.class);
        intent.putExtras(bundle);
        context.startActivity(intent);
    }

}

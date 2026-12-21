package io.coderf.arklab.webview.dialog;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;

import java.util.List;

import io.coderf.arklab.webview.R;
import io.coderf.arklab.common.base.BaseViewHolder;
import io.coderf.arklab.common.base.viewbinding.BaseVbRecyclerViewAdapter;
import io.coderf.arklab.webview.databinding.DialogWebviewActionSheetBinding;
import io.coderf.arklab.webview.databinding.ItemWebviewActionSheetBinding;
import io.coderf.arklab.webview.menu.WebViewMenuAction;
import io.coderf.arklab.common.widget.dialog.BaseBottomSheetDialog;
import io.coderf.arklab.common.widget.recyclerview.GridSpacingItemDecoration;
import io.coderf.arklab.common.widget.recyclerview.RecycleViewDivider;
import io.coderf.arklab.core.utils.DensityUtil;

/**
 * WebView 底部操作面板（微信风格：来源提示 + 横向图标菜单 + 取消）。
 *
 * @author fz
 * <p>颜色走 M3 token（surfaceContainer* / onSurface*），适配亮暗色。</p>
 *
 * @version 1.3
 * @since 1.0
 * @updated 2026/12/11 9:05
 */
public class WebViewActionSheetDialog extends BaseBottomSheetDialog {

    public interface OnActionClickListener {
        void onActionClick(@NonNull WebViewMenuAction action);
    }

    public WebViewActionSheetDialog(
            @NonNull Context context,
            @NonNull String providerHint,
            @NonNull List<WebViewMenuAction> actions,
            @NonNull OnActionClickListener listener
    ) {
        super(context);
        init(providerHint, actions, listener);
    }

    private void init(
            @NonNull String providerHint,
            @NonNull List<WebViewMenuAction> actions,
            @NonNull OnActionClickListener listener
    ) {
        DialogWebviewActionSheetBinding binding = DialogWebviewActionSheetBinding.inflate(LayoutInflater.from(getContext()), null, false);

        binding.tvProviderHint.setText(providerHint);

        WebViewActionSheetAdapter adapter = new WebViewActionSheetAdapter(actions);
        adapter.setOnItemClickListener((view, position) -> {
            WebViewMenuAction action = adapter.getItem(position);
            if (action != null) {
                listener.onActionClick(action);
            }
            dismiss();
        });
        binding.rvWebViewActions.setLayoutManager(new GridLayoutManager(getContext(), 4));
        binding.rvWebViewActions.addItemDecoration(new GridSpacingItemDecoration(DensityUtil.dp2px(getContext(),12f)));
        binding.rvWebViewActions.setAdapter(adapter);

        binding.btnCancel.setOnClickListener(v -> dismiss());

        setContentView(binding.getRoot());
        setCanceledOnTouchOutside(true);
        setCancelable(true);

        setOnShowListener(dialog -> {
            View bottomSheet = findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet == null) {
                return;
            }
            bottomSheet.setBackgroundColor(Color.TRANSPARENT);
            BottomSheetBehavior.from(bottomSheet).setSkipCollapsed(true);
        });

        if (getWindow() != null) {
            getWindow().setDimAmount(0.45f);
        }
    }

    /**
     * 无 DataBinding 表达式的菜单项列表，走 ViewBinding 轨
     * {@link BaseVbRecyclerViewAdapter}（非 {@link io.coderf.arklab.common.base.BaseRecyclerViewAdapter}）。
     */
    private static final class WebViewActionSheetAdapter
            extends BaseVbRecyclerViewAdapter<WebViewMenuAction, ItemWebviewActionSheetBinding> {

        WebViewActionSheetAdapter(@NonNull List<WebViewMenuAction> actions) {
            super(actions);
        }

        @Override
        public void onBindHolder(BaseViewHolder<ItemWebviewActionSheetBinding> holder, int pos) {
            WebViewMenuAction action = getItem(pos);
            ItemWebviewActionSheetBinding binding = holder.getBinding();
            binding.ivActionIcon.setImageResource(action.getIconRes());
            binding.tvActionTitle.setText(action.getTitle());
        }
    }
}

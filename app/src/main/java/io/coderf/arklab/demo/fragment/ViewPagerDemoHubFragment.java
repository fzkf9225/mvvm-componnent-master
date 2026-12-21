package io.coderf.arklab.demo.fragment;
import androidx.annotation.NonNull;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import com.google.android.material.slider.Slider;
import com.google.android.material.textview.MaterialTextView;

import androidx.core.content.ContextCompat;
import androidx.navigation.Navigation;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbFragment;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.config.TabLayoutDemoColorPresets;
import io.coderf.arklab.demo.config.TabLayoutDemoConfig;
import io.coderf.arklab.demo.databinding.ViewPagerDemoHubFragmentBinding;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;

/**
 * ViewPager TabLayout 各基类示例入口，并提供运行时参数配置。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@AndroidEntryPoint
public class ViewPagerDemoHubFragment extends BaseVbFragment<EmptyViewModel, ViewPagerDemoHubFragmentBinding> {
private TabLayoutDemoConfig config;

    @Override
    protected void initView(Bundle savedInstanceState) {
        config = TabLayoutDemoConfig.get();
        bindNavigation();
        bindStyledConfig();
        bindIndicatorConfig();
    }

    private void bindNavigation() {
        getBinding().btnMaterialTab.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_hub_to_material_tab));
        getBinding().btnStyledTab.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_hub_to_styled_tab));
        getBinding().btnIndicatorTab.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_hub_to_indicator_tab));
    }

    private void bindStyledConfig() {
        getBinding().seekStyledSelectedSize.setValue(spToProgress(config.styledSelectedTextSizeSp));
        getBinding().seekStyledUnselectedSize.setValue(spToProgress(config.styledUnselectedTextSizeSp));
        getBinding().seekStyledCornerRadius.setValue(config.styledCornerRadiusDp - 8);
        getBinding().switchStyledSelectedBold.setChecked(config.styledSelectedBold);
        bindColorChips(
                getBinding().chipsStyledSelectedColor,
                config.styledSelectedColorIndex,
                index -> {
                    config.styledSelectedColorIndex = index;
                    updateStyledLabels();
                });
        bindColorChips(
                getBinding().chipsStyledUnselectedColor,
                config.styledUnselectedColorIndex,
                index -> {
                    config.styledUnselectedColorIndex = index;
                    updateStyledLabels();
                });
        updateStyledLabels();

        getBinding().seekStyledSelectedSize.addOnChangeListener((slider, value, fromUser) -> {
            config.styledSelectedTextSizeSp = progressToSp(Math.round(value));
            updateStyledLabels();
        });
        getBinding().seekStyledUnselectedSize.addOnChangeListener((slider, value, fromUser) -> {
            config.styledUnselectedTextSizeSp = progressToSp(Math.round(value));
            updateStyledLabels();
        });
        getBinding().seekStyledCornerRadius.addOnChangeListener((slider, value, fromUser) -> {
            config.styledCornerRadiusDp = Math.round(value) + 8;
            updateStyledLabels();
        });
        getBinding().switchStyledSelectedBold.setOnCheckedChangeListener((buttonView, isChecked) ->
                config.styledSelectedBold = isChecked);
    }

    private void bindIndicatorConfig() {
        getBinding().seekIndicatorWidth.setValue(config.indicatorWidthDp - 8);
        getBinding().seekIndicatorHeight.setValue(config.indicatorHeightDp - 2);
        getBinding().seekIndicatorCornerRadius.setValue(config.indicatorCornerRadiusDp);
        getBinding().seekIndicatorSelectedSize.setValue(spToProgress(config.indicatorSelectedTextSizeSp));
        getBinding().seekIndicatorUnselectedSize.setValue(spToProgress(config.indicatorUnselectedTextSizeSp));
        getBinding().switchIndicatorSelectedBold.setChecked(config.indicatorSelectedBold);
        bindColorChips(
                getBinding().chipsIndicatorSelectedColor,
                config.indicatorSelectedColorIndex,
                index -> {
                    config.indicatorSelectedColorIndex = index;
                    updateIndicatorLabels();
                });
        bindColorChips(
                getBinding().chipsIndicatorUnselectedColor,
                config.indicatorUnselectedColorIndex,
                index -> {
                    config.indicatorUnselectedColorIndex = index;
                    updateIndicatorLabels();
                });
        bindColorChips(
                getBinding().chipsIndicatorBarColor,
                config.indicatorBarColorIndex,
                index -> {
                    config.indicatorBarColorIndex = index;
                    updateIndicatorLabels();
                });
        updateIndicatorLabels();

        getBinding().seekIndicatorWidth.addOnChangeListener((slider, value, fromUser) -> {
            config.indicatorWidthDp = Math.round(value) + 8;
            updateIndicatorLabels();
        });
        getBinding().seekIndicatorHeight.addOnChangeListener((slider, value, fromUser) -> {
            config.indicatorHeightDp = Math.round(value) + 2;
            updateIndicatorLabels();
        });
        getBinding().seekIndicatorCornerRadius.addOnChangeListener((slider, value, fromUser) -> {
            config.indicatorCornerRadiusDp = Math.round(value);
            updateIndicatorLabels();
        });
        getBinding().seekIndicatorSelectedSize.addOnChangeListener((slider, value, fromUser) -> {
            config.indicatorSelectedTextSizeSp = progressToSp(Math.round(value));
            updateIndicatorLabels();
        });
        getBinding().seekIndicatorUnselectedSize.addOnChangeListener((slider, value, fromUser) -> {
            config.indicatorUnselectedTextSizeSp = progressToSp(Math.round(value));
            updateIndicatorLabels();
        });
        getBinding().switchIndicatorSelectedBold.setOnCheckedChangeListener((buttonView, isChecked) ->
                config.indicatorSelectedBold = isChecked);
    }

    private void bindColorChips(LinearLayout container, int selectedIndex, ColorIndexListener listener) {
        container.removeAllViews();
        int margin = DensityUtil.dp2px(requireContext(), 6);
        int chipHeight = DensityUtil.dp2px(requireContext(), 32);
        int chipMinWidth = DensityUtil.dp2px(requireContext(), 40);
        for (int i = 0; i < TabLayoutDemoColorPresets.COLOR_RES.length; i++) {
            final int index = i;
            MaterialTextView chip = new MaterialTextView(requireContext());
            chip.setText(TabLayoutDemoColorPresets.COLOR_LABELS[i]);
            chip.setTextSize(11f);
            chip.setGravity(Gravity.CENTER);
            chip.setMinWidth(chipMinWidth);
            chip.setPadding(margin, 0, margin, 0);
            chip.setTextColor(ThemeAttrs.onPrimary(requireContext()));
            chip.setTypeface(null, index == selectedIndex ? Typeface.BOLD : Typeface.NORMAL);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(DensityUtil.dp2px(requireContext(), 16));
            bg.setColor(ContextCompat.getColor(requireContext(), TabLayoutDemoColorPresets.COLOR_RES[i]));
            if (index == selectedIndex) {
                bg.setStroke(DensityUtil.dp2px(requireContext(), 2),
                        ThemeAttrs.onSurface(requireContext()));
            }
            chip.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, chipHeight);
            if (i > 0) {
                lp.setMarginStart(margin);
            }
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                listener.onColorIndexSelected(index);
                bindColorChips(container, index, listener);
            });
            container.addView(chip);
        }
    }

    private void updateStyledLabels() {
        getBinding().tvStyledSelectedSize.setText("选中字号：" + formatSp(config.styledSelectedTextSizeSp));
        getBinding().tvStyledUnselectedSize.setText("未选中字号：" + formatSp(config.styledUnselectedTextSizeSp));
        getBinding().tvStyledCornerRadius.setText("圆角半径：" + config.styledCornerRadiusDp + "dp");
    }

    private void updateIndicatorLabels() {
        getBinding().tvIndicatorWidth.setText("指示条宽度：" + config.indicatorWidthDp + "dp");
        getBinding().tvIndicatorHeight.setText("指示条高度：" + config.indicatorHeightDp + "dp");
        getBinding().tvIndicatorCornerRadius.setText("指示条圆角：" + config.indicatorCornerRadiusDp + "dp");
        getBinding().tvIndicatorSelectedSize.setText("选中字号：" + formatSp(config.indicatorSelectedTextSizeSp));
        getBinding().tvIndicatorUnselectedSize.setText("未选中字号：" + formatSp(config.indicatorUnselectedTextSizeSp));
    }

    private static int spToProgress(float sp) {
        return Math.round(sp) - 10;
    }

    private static float progressToSp(int progress) {
        return progress + 10f;
    }

    private static String formatSp(float sp) {
        if (Math.round(sp) == sp) {
            return Math.round(sp) + "sp";
        }
        return sp + "sp";
    }

    @Override
    protected void initData(Bundle bundle) {
    }

    private interface ColorIndexListener {
        void onColorIndexSelected(int index);
    }

}


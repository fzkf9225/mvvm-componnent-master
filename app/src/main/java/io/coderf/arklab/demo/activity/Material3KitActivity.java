package io.coderf.arklab.demo.activity;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.badge.ExperimentalBadgeUtils;
import com.google.android.material.carousel.CarouselLayoutManager;
import com.google.android.material.carousel.HeroCarouselStrategy;
import com.google.android.material.carousel.UncontainedCarouselStrategy;
import com.google.android.material.chip.Chip;
import com.google.android.material.sidesheet.SideSheetDialog;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;
import io.coderf.arklab.common.viewmodel.EmptyViewModel;
import io.coderf.arklab.common.widget.dialog.MaterialAlertHelper;
import io.coderf.arklab.common.widget.feedback.BadgeConfig;
import io.coderf.arklab.common.widget.feedback.BadgeHandle;
import io.coderf.arklab.common.widget.feedback.BadgeHelper;
import io.coderf.arklab.common.widget.feedback.ToastHelper;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.adapter.HeroCarouselAdapter;
import io.coderf.arklab.demo.adapter.ShelfCarouselAdapter;
import io.coderf.arklab.demo.adapter.SuggestionAdapter;
import io.coderf.arklab.demo.bean.UseCase;
import io.coderf.arklab.demo.databinding.ActivityMaterial3KitBinding;

/**
 * Material3 产品能力演示。Carousel 只做封面/货架浏览，不替代 {@code BannerView}，也不做微信相册。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/11/17 9:02
 */
@ExperimentalBadgeUtils
@AndroidEntryPoint
public class Material3KitActivity extends BaseVbActivity<EmptyViewModel, ActivityMaterial3KitBinding> {
private static final List<String> SEARCH_SUGGESTIONS = Arrays.asList(
            "Chip 筛选标签",
            "日期选择 MaterialDatePicker",
            "相册选图 MediaHelper",
            "ToggleGroup 日周月",
            "SearchBar 整页搜索",
            "SideSheet 宽屏筛选",
            "表单 FormSpinner"
    );
    private static final List<String> CAROUSEL_URLS = Arrays.asList(
            "https://img1.baidu.com/it/u=805676447,2282344960&fm=253&fmt=auto&app=120&f=JPEG?w=1280&h=800",
            "https://n.sinaimg.cn/translate/125/w690h1035/20180414/Rb2D-fzcyxmu4457695.jpg",
            "https://q8.itc.cn/images01/20240208/45d5ee19361f4f8fa824e93ebfc42a8a.jpeg"
    );

    private BadgeHandle badge;
    private BadgeHandle badgeText;
    private int badgeCount = 3;
    private SuggestionAdapter suggestionAdapter;

    @Override
    public String setTitleBar() {
        return "Material3 能力";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        setupSearch();
        getBinding().carousel.setLayoutManager(new CarouselLayoutManager(new HeroCarouselStrategy()));
        getBinding().carousel.setAdapter(new HeroCarouselAdapter(CAROUSEL_URLS));
        getBinding().carouselShelf.setLayoutManager(new CarouselLayoutManager(new UncontainedCarouselStrategy()));
        getBinding().carouselShelf.setAdapter(new ShelfCarouselAdapter(CAROUSEL_URLS));

        getBinding().toggleGroup.check(R.id.toggle_day);
        getBinding().slider.addOnChangeListener((slider, value, fromUser) ->
                getBinding().tvSlider.setText("Slider / RangeSlider  " + Math.round(value)));
        // 数字角标：BadgeConfig 配置字号/上限，handle 负责更新与移除
        badge = BadgeHelper.attach(getBinding().btnBadge, badgeCount,
                BadgeConfig.builder().textSizeSp(14).maxNumber(99).build());
        getBinding().btnBadge.setOnClickListener(v -> {
            badgeCount++;
            badge.update(badgeCount);
        });
        // 文字角标：与数字角标同屏共存（overlay 机制下多角标互不干扰），点击切换显隐
        badgeText = BadgeHelper.attachText(getBinding().btnBadgeText, "NEW",
                BadgeConfig.builder()
                        .backgroundColor(ThemeAttrs.surfaceContainerHigh(this))
                        .textColor(ThemeAttrs.primary(this))
                        .horizontalOffsetDp(8)
                        .verticalOffsetDp(8)
                        .build());
        getBinding().btnBadgeText.setOnClickListener(v ->
                badgeText.updateText(badgeText.badge().hasText() ? null : "NEW"));
        getBinding().btnSideSheet.setOnClickListener(v -> {
            SideSheetDialog sheet = new SideSheetDialog(this);
            sheet.setContentView(R.layout.activity_material3_kit_side);
            sheet.show();
        });
        getBinding().btnAlert.setOnClickListener(v ->
                MaterialAlertHelper.confirm(this, "MaterialAlertDialog",
                        "标准确认用官方 Dialog；富文本仍走 ConfirmDialog。",
                        "知道了", null));
        ArrayAdapter<String> educationAdapter = new ArrayAdapter<>(this,
                com.google.android.material.R.layout.mtrl_auto_complete_simple_item,
                Arrays.asList("本科", "硕士", "博士"));
        MaterialAutoCompleteTextView dropdown = getBinding().exposedDropdownText;
        dropdown.setAdapter(educationAdapter);
        dropdown.setText("本科", false);

        bindInputChip(getBinding().chipTagJava);
        bindInputChip(getBinding().chipTagCompose);
        bindInputChip(getBinding().chipTagMvvm);
        getBinding().chipAssistImage.setOnClickListener(v -> ToastHelper.showShort(this, "Assist：选图"));
        getBinding().chipAssistVideo.setOnClickListener(v -> ToastHelper.showShort(this, "Assist：选视频"));
        getBinding().chipAssistSearch.setOnClickListener(v -> getBinding().searchView.show());
        setupBottomBar();
    }

    @Override
    protected void onDestroy() {
        // 角标挂在锚点 overlay 上，页面销毁时移除句柄，避免监听残留
        if (badge != null) {
            badge.detach();
        }
        if (badgeText != null) {
            badgeText.detach();
        }
        super.onDestroy();
    }

    @Override
    public void initData(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        UseCase useCase = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? bundle.getParcelable("args", UseCase.class)
                : bundle.getParcelable("args");
        if (useCase != null) {
            getToolbarBind().getToolbarConfig().setTitle(useCase.getName());
        }
    }

    private void setupSearch() {
        getBinding().searchView.setupWithSearchBar(getBinding().searchBar);
        getBinding().searchBar.inflateMenu(R.menu.menu_material3_search);
        getBinding().searchBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_search_filter) {
                ToastHelper.showShort(this, "SearchBar 菜单：这里接筛选/语音");
                return true;
            }
            return false;
        });
        suggestionAdapter = new SuggestionAdapter(text -> {
            getBinding().searchBar.setText(text);
            getBinding().searchView.hide();
            ToastHelper.showShort(this, "搜索：" + text);
        });
        getBinding().searchResults.setLayoutManager(new LinearLayoutManager(this));
        getBinding().searchResults.setAdapter(suggestionAdapter);
        suggestionAdapter.submit(SEARCH_SUGGESTIONS);
        getBinding().searchView.getEditText().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                suggestionAdapter.submit(filterSuggestions(s == null ? "" : s.toString()));
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        getBinding().searchView.getEditText().setOnEditorActionListener((v, actionId, event) -> {
            CharSequence query = v.getText();
            if (query != null && query.length() > 0) {
                getBinding().searchBar.setText(query);
                getBinding().searchView.hide();
                ToastHelper.showShort(this, "搜索：" + query);
            }
            return true;
        });
    }

    private static List<String> filterSuggestions(String query) {
        if (query == null || query.trim().isEmpty()) {
            return SEARCH_SUGGESTIONS;
        }
        String key = query.trim().toLowerCase(Locale.ROOT);
        List<String> matched = new ArrayList<>();
        for (String item : SEARCH_SUGGESTIONS) {
            if (item.toLowerCase(Locale.ROOT).contains(key)) {
                matched.add(item);
            }
        }
        return matched;
    }

    private void bindInputChip(@NonNull Chip chip) {
        chip.setOnCloseIconClickListener(v -> getBinding().chipGroupInput.removeView(chip));
    }

    private void setupBottomBar(){
        getBinding().fabEdit.setOnClickListener(v -> ToastHelper.showShort(this, "FAB：提交"));
        getBinding().bottomBar.setNavigationOnClickListener(v ->
                ToastHelper.showShort(this, "BottomAppBar：更多"));
        getBinding().bottomBar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_edit_attach) {
                ToastHelper.showShort(this, "BottomAppBar：附件");
                return true;
            }
            if (id == R.id.action_edit_delete) {
                ToastHelper.showShort(this, "BottomAppBar：删除");
                return true;
            }
            return false;
        });
    }

}

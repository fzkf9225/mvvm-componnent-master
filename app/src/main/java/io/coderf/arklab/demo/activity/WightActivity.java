package io.coderf.arklab.demo.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.badge.ExperimentalBadgeUtils;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.adapter.ImageShowAdapter;
import io.coderf.arklab.common.adapter.VideoShowAdapter;
import io.coderf.arklab.common.api.Config;
import io.coderf.arklab.common.base.BaseStatefulActivity;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.bean.BannerBean;
import io.coderf.arklab.common.bean.GridMenuBean;
import io.coderf.arklab.common.bean.base.ToolbarConfig;
import io.coderf.arklab.common.enums.AttachmentTypeEnum;
import io.coderf.arklab.common.widget.feedback.BadgeConfig;
import io.coderf.arklab.common.widget.feedback.BadgeHandle;
import io.coderf.arklab.common.widget.feedback.BadgeHelper;
import io.coderf.arklab.common.widget.gridmenu.OnMenuClickListener;
import io.coderf.arklab.core.utils.DateUtil;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.common.utils.common.DrawableUtil;
import io.coderf.arklab.core.utils.NumberUtil;
import io.coderf.arklab.common.utils.common.ClickView;
import io.coderf.arklab.common.widget.customview.BannerView;
import io.coderf.arklab.common.widget.customview.BottomNavBar;
import io.coderf.arklab.common.widget.customview.Code;
import io.coderf.arklab.common.widget.customview.MarqueeTextView;
import io.coderf.arklab.common.helper.NumberTextWatcher;
import io.coderf.arklab.gallery.PreviewPhotoDialog;
import io.coderf.arklab.common.widget.recyclerview.FullyGridLayoutManager;
import io.coderf.arklab.common.widget.recyclerview.GridSpacingItemDecoration;
import io.coderf.arklab.core.utils.ScreenUtil;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.bean.UseCase;
import io.coderf.arklab.demo.databinding.ActivityWightBinding;
import io.coderf.arklab.demo.enums.UseCaseEnum;
import io.coderf.arklab.demo.viewmodel.WightViewModel;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;


/**
 * WightActivity 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@ExperimentalBadgeUtils
@AndroidEntryPoint
public class WightActivity extends BaseStatefulActivity<WightViewModel, ActivityWightBinding> {
    private UseCase useCase;
    private String imageUrl = "https://img1.baidu.com/it/u=805676447,2282344960&fm=253&fmt=auto&app=120&f=JPEG?w=1280&h=800";
    private ImageShowAdapter imageShowAdapter;
    private VideoShowAdapter videoShowAdapter;
    private BadgeHandle iconBadge;
    private boolean initPadding = false;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_wight;
    }

    @Override
    public String setTitleBar() {
        return "组件示例";
    }

    @ExperimentalBadgeUtils
    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void initView(Bundle savedInstanceState) {
//        applyScrollTopInsetUnderToolbar();
        binding.setImageUrl(imageUrl);
        initAutoTextViewDemo();
        initMarqueeTextViewDemo();
        binding.starBar.setOnStarChangeListener(mark -> binding.tvStarBar.setText(String.valueOf(mark)));
        List<BannerBean> bannerData = Arrays.asList(
                new BannerBean("https://img1.baidu.com/it/u=805676447,2282344960&fm=253&fmt=auto&app=120&f=JPEG?w=1280&h=800"),
                new BannerBean("https://n.sinaimg.cn/translate/125/w690h1035/20180414/Rb2D-fzcyxmu4457695.jpg"),
                new BannerBean("https://bkimg.cdn.bcebos.com/pic/21a4462309f7905298220197bda2c0ca7bcb0a467f42"),
                new BannerBean(R.mipmap.ic_launcher));
        initBannerDemo(binding.customBannerPicture, bannerData, BannerView.IndicatorStyle.DOT);
        initBannerDemo(binding.customBannerText, bannerData, BannerView.IndicatorStyle.TEXT);
        initBannerDemo(binding.customBannerTextCenter, bannerData, BannerView.IndicatorStyle.TEXT);
        binding.customBannerTextCenter.setOnBannerItemClickListener((bannerView, item, position) -> {
            showToast("Banner 自定义点击：第 " + (position + 1) + " 项");
            return true;
        });
        initInputWidgetDemo();
        initTitleBarDemo();
        initBottomNavDemo();
        binding.cornersImageView.setOnClickListener(v -> new PreviewPhotoDialog(this)
                .createImageInfo(imageUrl)
                .currentPosition(0)
                .show());
        binding.imageCode.setImageBitmap(Code.getInstance().createBitmap());
        binding.imageCode.setOnClickListener(v -> binding.imageCode.setImageBitmap(Code.getInstance().createBitmap()));
        ClickView.setOnClickListener(binding.cornerButton, 3000, "你点的太快了", view -> showToast(DateUtil.getDateTimeFromMillis(System.currentTimeMillis())));
        binding.numberFormatEditText.addTextChangedListener(new NumberTextWatcher(binding.numberFormatEditText, false));

        binding.circleProgressBar.setProgress(80);
        binding.horizontalProgressBar.setProgress(80);
        List<AttachmentBean> attachmentBeanList = new ArrayList<>();
        AttachmentBean attachmentBean1 = new AttachmentBean();
        attachmentBean1.setPath("https://img1.baidu.com/it/u=805676447,2282344960&fm=253&fmt=auto&app=120&f=JPEG?w=1280&h=800");
        attachmentBean1.setFileName("1.jpg");
        attachmentBean1.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        AttachmentBean attachmentBean2 = new AttachmentBean();
        attachmentBean2.setPath("https://n.sinaimg.cn/translate/125/w690h1035/20180414/Rb2D-fzcyxmu4457695.jpg");
        attachmentBean2.setFileName("2.jpg");
        attachmentBean1.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        AttachmentBean attachmentBean3 = new AttachmentBean();
        attachmentBean3.setPath("https://bkimg.cdn.bcebos.com/pic/21a4462309f7905298220197bda2c0ca7bcb0a467f42");
        attachmentBean3.setFileName("3.jpg");
        attachmentBean1.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        AttachmentBean attachmentBean4 = new AttachmentBean();
        attachmentBean4.setPath("https://q8.itc.cn/images01/20240208/45d5ee19361f4f8fa824e93ebfc42a8a.jpeg");
        attachmentBean4.setFileName("4.jpg");
        attachmentBean1.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        AttachmentBean attachmentBean5 = new AttachmentBean();
        attachmentBean5.setPath("https://ww1.sinaimg.cn/mw690/008vmhs1ly1hrhly2i2jtj30j616nq9v.jpg");
        attachmentBean5.setFileName("5.jpg");
        attachmentBean1.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        AttachmentBean attachmentBean6 = new AttachmentBean();
        attachmentBean6.setPath("https://img2.baidu.com/it/u=2380808412,3135171519&fm=253&fmt=auto&app=138&f=JPEG?w=800&h=1199");
        attachmentBean6.setFileName("6.jpg");
        attachmentBean1.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        AttachmentBean attachmentBean7 = new AttachmentBean();
        attachmentBean7.setPath(DrawableUtil.resourceToBase64(Config.getInstance().getApplication(), R.mipmap.ic_launcher));
        attachmentBean6.setFileName("7.jpg");
        attachmentBean1.setFileType(AttachmentTypeEnum.IMAGE.typeValue);
        attachmentBeanList.add(attachmentBean1);
        attachmentBeanList.add(attachmentBean2);
        attachmentBeanList.add(attachmentBean3);
        attachmentBeanList.add(attachmentBean4);
        attachmentBeanList.add(attachmentBean5);
        attachmentBeanList.add(attachmentBean6);
        attachmentBeanList.add(attachmentBean7);

        imageShowAdapter = new ImageShowAdapter();
        imageShowAdapter.setList(attachmentBeanList);
        binding.mRecyclerviewImage.setAdapter(imageShowAdapter);
        binding.mRecyclerviewImage.setLayoutManager(new FullyGridLayoutManager(this, 4) {
            @Override
            public boolean canScrollVertically() {
                return false;
            }
        });
        binding.mRecyclerviewImage.addItemDecoration(new GridSpacingItemDecoration(DensityUtil.dp2px(this, 8)));

        List<AttachmentBean> videoList = new ArrayList<>();
        AttachmentBean attachmentBean8 = new AttachmentBean();
        attachmentBean8.setPath("http://alvideo.ippzone.com/zyvd/98/90/b753-55fe-11e9-b0d8-00163e0c0248");
        attachmentBean8.setFileName("8.mp4");
        attachmentBean8.setFileType(AttachmentTypeEnum.VIDEO.typeValue);
        videoList.add(attachmentBean8);
        videoShowAdapter = new VideoShowAdapter();
        videoShowAdapter.setList(videoList);
        binding.mRecyclerviewVideo.setAdapter(videoShowAdapter);
        binding.mRecyclerviewVideo.setLayoutManager(new FullyGridLayoutManager(this, 4) {
            @Override
            public boolean canScrollVertically() {
                return false;
            }
        });
        binding.mRecyclerviewVideo.addItemDecoration(new GridSpacingItemDecoration(DensityUtil.dp2px(this, 8)));
        //单选日历
        binding.calendarViewSingle.bindLifecycle(getLifecycle());
        ShapeDrawable shapeDrawable = new ShapeDrawable(new OvalShape());
        int width = DensityUtil.dp2px(this, 4f); // 宽度
        int height = DensityUtil.dp2px(this, 4f); // 高度
        shapeDrawable.setBounds(0, 0, width, height);
        shapeDrawable.getPaint().setColor(ContextCompat.getColor(this, io.coderf.arklab.common.R.color.theme_green));
        binding.calendarViewSingle.registerOnPageChangeCallback((calendarData, pos) -> {
            calendarData.getCalendarDataList().forEach(item -> item.setDrawable(shapeDrawable));
            binding.calendarViewSingle.notifyAllMonthsChanged();
            binding.tvCalendarViewSingle.setText(calendarData.getYear() + "-" + NumberUtil.formatMonthOrDay(calendarData.getMonth()) + "（单选模式）");
        });
        binding.calendarViewSingle.setOnSelectedChangedListener((startDate, endDate) -> showToast(startDate));
        //多选日历
        binding.calendarViewMulti.bindLifecycle(getLifecycle());
        binding.calendarViewMulti.registerOnPageChangeCallback((calendarData, pos) -> {
            binding.calendarViewMulti.notifyAllMonthsChanged();
            binding.tvCalendarViewMulti.setText(calendarData.getYear() + "-" + NumberUtil.formatMonthOrDay(calendarData.getMonth()) + "（区间模式）");
        });
        binding.calendarViewMulti.setOnSelectedChangedListener((startDate, endDate) -> showToast(startDate + "~" + endDate));
        Glide.with(this)
                .load("https://img1.baidu.com/it/u=805676447,2282344960&fm=253&fmt=auto&app=120&f=JPEG?w=1280&h=800")
                .into(binding.circleShapeableImageView);
        Glide.with(this)
                .load("https://n.sinaimg.cn/translate/125/w690h1035/20180414/Rb2D-fzcyxmu4457695.jpg")
                .into(binding.roundedShapeableImageView);
//        binding.customBannerPicture.setOnViewPagerSelectedListener(position -> LogUtil.show(TAG, "当前选中页：" + position));
        binding.gridMenuView.setDrawableResCurrent(DrawableUtil.createCircleDrawable(
                ContextCompat.getColor(this, io.coderf.arklab.common.R.color.theme_green),
                DensityUtil.dp2px(this, 5f)
        ));
        binding.gridMenuView.setOnMenuClickListener(menuClickListener);
        iconBadge = BadgeHelper.attach(binding.iconDotTextView,
                66,
                BadgeConfig.builder()
                        .backgroundColor(ThemeAttrs.primary(this))
                        .textColor(ThemeAttrs.onPrimary(this))
                        .horizontalOffsetDp(8)
                        .verticalOffsetDp(8)
                        .build());
    }

    @Override
    protected void onDestroy() {
        if (iconBadge != null) {
            iconBadge.detach();
            iconBadge = null;
        }
        super.onDestroy();
    }

    private void initBannerDemo(BannerView<BannerBean> bannerView, List<BannerBean> bannerData, int indicatorStyle) {
        bannerView.setIndicatorStyle(indicatorStyle);
        bannerView.initView(bannerData);
    }

    private void initAutoTextViewDemo() {
        binding.autoTextView
                .setAnimDuration(800)
                .setFlipInterval(2500)
                .setFlipUp(true)
                .setTextList(
                        "这是 AutoTextView 第 1 条：上下 3D 翻页",
                        "这是 AutoTextView 第 2 条：可配置圆角背景描边",
                        "这是 AutoTextView 第 3 条：可控制翻滚时长",
                        "这是 AutoTextView 第 4 条：自动轮播演示"
                )
                .startAutoFlip();
    }

    private void initMarqueeTextViewDemo() {
        binding.marqueeTextView
                .setMarqueeText("这是 MarqueeTextView 单行横向滚动演示，文字超出宽度后会自动滚动，可配置速度、圆角、背景色与描边")
                .setScrollSpeed(50f)
                .setScrollDirection(MarqueeTextView.DIRECTION_LEFT)
                .setAutoStart(true)
                .startScroll();
    }

    private void initInputWidgetDemo() {
        binding.clearableEditText.setOnClearListener(() -> showToast("ClearableEditText 已清除"));
    }

    private void initTitleBarDemo() {
        binding.demoTitleBar.setOnBackClickListener(() -> showToast("TitleBar 返回点击"));
        binding.demoTitleBar.setOnRightClickListener(() -> showToast("TitleBar 保存点击"));
    }

    private void initBottomNavDemo() {
        int themeColor = ThemeAttrs.primary(this);
        int normalColor = ContextCompat.getColor(this, io.coderf.arklab.common.R.color.gray);
        binding.demoBottomNavBar
                .setNavItems(Arrays.asList(
                        new BottomNavBar.NavItem(R.id.demo_nav_home, R.mipmap.ic_launcher, "首页"),
                        new BottomNavBar.NavItem(R.id.demo_nav_category, R.mipmap.ic_launcher, "分类"),
                        new BottomNavBar.NavItem(R.id.demo_nav_mine, R.mipmap.ic_launcher, "我的")
                ))
                .setNavItemColors(themeColor, normalColor)
                .setSelectedItem(R.id.demo_nav_home)
                .setOnNavItemSelectedListener(itemId -> {
                    if (itemId == R.id.demo_nav_home) {
                        showToast("BottomNavBar：首页");
                    } else if (itemId == R.id.demo_nav_category) {
                        showToast("BottomNavBar：分类");
                    } else if (itemId == R.id.demo_nav_mine) {
                        showToast("BottomNavBar：我的");
                    }
                    return true;
                });
    }

    OnMenuClickListener menuClickListener = new OnMenuClickListener() {
        @Override
        public void onMenuLongClick(@Nullable View v, @Nullable GridMenuBean menuBean, int position) {

        }

        @Override
        public void onMenuClick(@Nullable View v, @Nullable GridMenuBean menuBean, int position) {
            if (menuBean == null || TextUtils.isEmpty(menuBean.getComponentName())) {
                showToast("此页面正在研发中请稍后再试！");
                return;
            }
            Bundle bundle = new Bundle();
            UseCase useCase = new UseCase();
            useCase.setName(menuBean.getTitle());
            bundle.putParcelable("args", useCase);
            Intent intent = new Intent();
            intent.putExtras(bundle);
            intent.setClassName(getPackageName(), menuBean.getComponentName());
            startActivity(intent);
        }
    };

    public ToolbarConfig createdToolbarConfig() {
//        return new ToolbarConfig(this)
//                .setTitle(setTitleBar())
//                .setTextColor(io.coderf.arklab.common.R.color.cardOnSurface)
//                .setBackIconRes(io.coderf.arklab.common.R.drawable.icon_fh)
//                .setBackIconColor(io.coderf.arklab.common.R.color.cardOnSurface)
//                .setBgColor(io.coderf.arklab.common.R.color.themeColor)
//                .setContentUnderToolbar(true)
//                .setStatusBarIconsLight(true)
//                .setElevationDp(0f)
//                .setHeight(DensityUtil.dp2px(this, 32f))
//                .setTitleTextSizeSp(15)
//                .applyStatusBar();
        return new ToolbarConfig(this)
                .setTitle(setTitleBar())
                .setTextColor(io.coderf.arklab.common.R.color.onPrimary)
                .setBackIconRes(io.coderf.arklab.common.R.drawable.icon_fh)
                .setBgColor(io.coderf.arklab.common.R.color.themeColor)
                .setHeight(DensityUtil.dp2px(this, 32f))
                .setStatusBarIconsLight(true)
                .setTitleTextSizeSp(15)
                .applyStatusBar();
    }

    /** 默认顶在 Toolbar 下；clipToPadding=false，上滑可钻进透明区。 */
    private void applyScrollTopInsetUnderToolbar() {
        if (initPadding) {
            return;
        }
        View scroll = binding.scrollContent;
        scroll.post(() -> {
            int top = ScreenUtil.getStatusBarHeight(this)
                    + getToolbarBind().getToolbarConfig().getHeight()
                    + scroll.getPaddingTop();
            scroll.setPadding(scroll.getPaddingLeft(), top, scroll.getPaddingRight(), scroll.getPaddingBottom());
        });
        initPadding = true;
    }

    @Override
    public void initData(Bundle bundle) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            useCase = bundle.getParcelable("args", UseCase.class);
        } else {
            useCase = bundle.getParcelable("args");
        }
        getToolbarBind().getToolbarConfig().setTitle(useCase.getName());
        List<UseCase> useCaseList = UseCaseEnum.toUseCaseList();
        List<GridMenuBean> gridMenuBeanList = new ArrayList<>();
        for (int i = 0; i < useCaseList.size(); i++) {
            UseCase item = useCaseList.get(i);
            GridMenuBean gridMenuBean = new GridMenuBean(
                    i + 1,
                    R.mipmap.ic_launcher,
                    item.getName(),
                    item.getDescribe(),
                    item.getClx().getName()
            );
            if ("自定义组件".equalsIgnoreCase(item.getName())) {
                gridMenuBean.setGray(true);
            }
            if (i == 0) {
                gridMenuBean.setBadgeNumber(3);
            } else if (i == 1) {
                gridMenuBean.setBadgeText("NEW");
            }
            gridMenuBeanList.add(gridMenuBean);
        }
        binding.gridMenuView.initData(gridMenuBeanList);
    }


}
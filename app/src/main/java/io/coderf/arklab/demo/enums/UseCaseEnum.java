package io.coderf.arklab.demo.enums;

import android.os.Bundle;

import com.google.android.material.badge.ExperimentalBadgeUtils;

import java.util.ArrayList;
import java.util.List;

import io.coderf.arklab.common.activity.VideoPlayerActivity;
import io.coderf.arklab.common.widget.video.VideoPlayLaunchConfig;
import io.coderf.arklab.demo.activity.CheckBoxActivity;
import io.coderf.arklab.demo.activity.CoordinatorActivity;
import io.coderf.arklab.demo.activity.CustomCameraActivity;
import io.coderf.arklab.demo.activity.DemoSmartFlowPagingActivity;
import io.coderf.arklab.demo.activity.DemoSmartPagingActivity;
import io.coderf.arklab.demo.activity.DemoSmartPagingHeaderActivity;
import io.coderf.arklab.demo.activity.DemoSmartPagingLiveActivity;
import io.coderf.arklab.demo.activity.DialogActivity;
import io.coderf.arklab.demo.activity.EmptyLayoutDemoActivity;
import io.coderf.arklab.demo.activity.UiStateDemoActivity;
import io.coderf.arklab.demo.activity.DownloadActivity;
import io.coderf.arklab.demo.activity.UploadActivity;
import io.coderf.arklab.demo.activity.FormDetailActivity;
import io.coderf.arklab.demo.activity.GNSSActivity;
import io.coderf.arklab.demo.activity.HiltActivity;
import io.coderf.arklab.demo.activity.Material3KitActivity;
import io.coderf.arklab.demo.activity.MaterialCardViewActivity;
import io.coderf.arklab.demo.activity.MediaActivity;
import io.coderf.arklab.demo.activity.MediaCompressActivity;
import io.coderf.arklab.demo.activity.MqttDemoActivity;
import io.coderf.arklab.demo.activity.PopupWindowSampleActivity;
import io.coderf.arklab.demo.activity.WsDemoActivity;
import io.coderf.arklab.demo.activity.PreviewInfoPhotoActivity;
import io.coderf.arklab.demo.activity.RoomPagingActivity;
import io.coderf.arklab.demo.activity.ScanQrCodeActivity;
import io.coderf.arklab.demo.activity.SpeakDemoActivity;
import io.coderf.arklab.demo.activity.TargetActivity;
import io.coderf.arklab.demo.activity.ToolbarDemoActivity;
import io.coderf.arklab.demo.activity.VerifyActivity;
import io.coderf.arklab.demo.activity.VideoPlayerEmbedDemoActivity;
import io.coderf.arklab.demo.activity.ViewPagerSampleActivity;
import io.coderf.arklab.demo.activity.WebViewBasicDemoActivity;
import io.coderf.arklab.demo.activity.WebViewGnssDemoActivity;
import io.coderf.arklab.demo.activity.WebViewHybridDemoActivity;
import io.coderf.arklab.demo.activity.WebViewNetworkDemoActivity;
import io.coderf.arklab.demo.activity.WightActivity;
import io.coderf.arklab.demo.bean.UseCase;

/**
 * UseCaseEnum 枚举。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/8/14 10:19
 */
@ExperimentalBadgeUtils
public enum UseCaseEnum {
    /**
     * 自定义组件
     */
    WIGHT(WightActivity.class, "自定义组件", "自定义实现的一些View、ViewGroup", null),
    TOOLBAR(ToolbarDemoActivity.class, "Toolbar 配置", "ToolbarConfig 颜色/对齐/字重/菜单/沉浸，以及 TitleBar、搜索标题栏", null),
    EMPTY_LAYOUT(EmptyLayoutDemoActivity.class, "EmptyLayout 骨架屏", "EmptyLayout 加载样式、骨架屏与空态/错误态用法演示", null),
    UI_STATE(UiStateDemoActivity.class, "UiState 页面状态", "UiState + StateFlow 驱动内容区；与 RequestUi 遮罩正交演示", null),
    MATERIAL3_KIT(Material3KitActivity.class, "Material3 能力", "SearchBar / Chip / ToggleGroup / BottomAppBar", null),
    MATERIAL_CARD(MaterialCardViewActivity.class, "MaterialCardView", "Elevated / Filled / Outlined、可选中、媒体卡、描边与切角", null),
    DIALOG(DialogActivity.class, "自定义dialog", "自定义实现的一些Vdialog", null),
    POPUP_WINDOW(PopupWindowSampleActivity.class, "PopupWindow 封装",
            "ExposedDropdown / PopupView / Multi / Tree / Cascade 静态数据演示", null),
    PREVIEW_INFO(PreviewInfoPhotoActivity.class, "信息大图预览", "带名称/时间/定位与仿微信相册的大图预览，原 PreviewPhotoDialog 不变", null),
    MEDIA(MediaActivity.class, "媒体访问", "自定义媒体dialog可以实现选择图片、视频等", null),
    DOWNLOAD(DownloadActivity.class, "文件下载", "自定义断点续传下载功能", null),
    UPLOAD(UploadActivity.class, "文件上传", "FileApiService 上传：Minio 单文件/进度/批量（RequestResult.Progress）", null),
    COMPRESS(MediaCompressActivity.class, "文件压缩", "展示文件压缩能力", null),
    CHECK_BOX(CheckBoxActivity.class, "单选复选框Adapter", "封装支持单选复选的选择框", null),
    SMART_PAGING(DemoSmartPagingActivity.class, "SmartPaging列表示例", "Smart库+Jetpack Paging3综合列表封装", null),
    SMART_PAGING_HEADER(DemoSmartPagingHeaderActivity.class, "SmartPaging带头布局", "Paging3 + Smart + 可选列表头（示例 16:9 图）", null),
    SMART_PAGING_TAIL(DemoSmartPagingLiveActivity.class, "SmartPaging本地发消息", "Room + Paging3：历史分页 + 本地 insert 单条 + reverse 贴底（模拟发消息）", null),
    SMART_FLOW_PAGING(DemoSmartFlowPagingActivity.class, "SmartFlowPaging列表示例", "Smart库+Jetpack Paging3+flow+协程综合列表封装", null),
    ROOM_SMART_PAGING(RoomPagingActivity.class, "RoomSmartPaging列表示例", "room+Smart库+Jetpack Paging3：新增/点击编辑回显（含多类型附件）/保存刷新/长按删除", null),
    VIEW_PAGER(ViewPagerSampleActivity.class, "ViewPagerFragment", "侧滑标签页面", null),
    VIDEO_PLAYER(VideoPlayerActivity.class, "视频播放器(Activity)", "横屏 Activity 定制播放器，默认展示全部控制按钮", getVideoBundle()),
    VIDEO_PLAYER_EMBED(VideoPlayerEmbedDemoActivity.class, "视频播放器(嵌入)", "View 嵌入 Activity，非全屏仅全屏按钮", getVideoBundle()),
    COORDINATOR(CoordinatorActivity.class, "CoordinatorLayout沉浸式", "侧滑标签页面", null),
    ANNOTATION(VerifyActivity.class, "自定义注解测试", "表单注解校验：顶部可切换对齐方式、校验分组（Default/Create/Editor）与遇错即停/收集全部", null),
    FORM_UI(FormDetailActivity.class, "表单样式展示", "封装的表单预览样式，顶部可切换标签对齐（left/top）与正文对齐", null),
    SCAN_QR_CODE(ScanQrCodeActivity.class, "二维码能力", "扫码/生成单双码/大图长按识码（多码画框点选）/相册·路径·Base64·URL", null),
    GOOGLE_GPS(GNSSActivity.class, "谷歌GPS", "基于Github上的gpslogger工具的gps定位辅助类", null),
    HILT(HiltActivity.class, "Hilt依赖注入", "官方的Hilt依赖注入demo演示", null),
    LOGIN_INTERCEPTION(TargetActivity.class, "登录拦截测试", "测试@NeedLogin注解自动拦截登录功能是否有效", createTargetBundle()),
    WEB_VIEW(WebViewNetworkDemoActivity.class, "WebView 网络示例", "加载 https 页面，MaterialToolbar 菜单复制/浏览器打开/刷新，错误静态页", null),
    WEB_VIEW_BASIC(WebViewBasicDemoActivity.class, "WebView 基础能力", "common：ArkWebView.execute(service,action) + 内置插件，assets+沙盒", null),
    WEB_VIEW_HYBRID(WebViewHybridDemoActivity.class, "WebView 媒体增强", "core-media：MediaWebViewActivity / MediaHelper 选图，对比基础版", null),
    WEB_VIEW_GNSS(WebViewGnssDemoActivity.class, "WebView GNSS 增强", "core-gnss：GnssWebViewActivity，Location Bridge → GpsStarter", null),
    CUSTOM_CAMERA(CustomCameraActivity.class, "自定义相机", "通过自定义相机实现拍照录像功能", null),
    SPEAK(SpeakDemoActivity.class, "语音 Speak", "core-speak：仿微信输入法按住说话、文件契约、Room 持久化与回放", null),
    MQTT(MqttDemoActivity.class, "MQTT 组件", "mqttcomponent：Java 接入 MqttConnection / Presence 心跳示例", null),
    WEB_SOCKET(WsDemoActivity.class, "WebSocket 组件", "core-ws：鉴权/匿名直连、频道 Session、有限重连弹窗、Presence", null),

    ;

    private static Bundle getVideoBundle() {
        return VideoPlayLaunchConfig.create(
                        "http://alvideo.ippzone.com/zyvd/98/90/b753-55fe-11e9-b0d8-00163e0c0248"
                )
                .setTitle("测试标题")
                .setCacheEnable(false)
                .toBundle();
    }

    private static Bundle createTargetBundle() {
        Bundle bundle = new Bundle();
        bundle.putString(TargetActivity.ARGS, "测试拦截登录时传递的参数");
        return bundle;
    }

    UseCaseEnum(Class<?> clx, String name, String describe, Bundle args) {
        this.clx = clx;
        this.name = name;
        this.describe = describe;
        this.args = args;
    }

    private final Class<?> clx;
    private final String name;
    private final String describe;
    private final Bundle args;

    public Class<?> getClx() {
        return clx;
    }

    public String getName() {
        return name;
    }

    public String getDescribe() {
        return describe;
    }

    public Bundle getArgs() {
        return args;
    }

    /**
     * toList
     *
     * @return 示例合集
     */
    public static List<UseCase> toUseCaseList() {
        List<UseCase> useCases = new ArrayList<>();
        for (UseCaseEnum useCaseEnum : UseCaseEnum.values()) {
            useCases.add(new UseCase(useCaseEnum.getClx(), useCaseEnum.name, useCaseEnum.describe, useCaseEnum.args));
        }
        return useCases;
    }
}


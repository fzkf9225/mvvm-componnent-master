package io.coderf.arklab.gallery.bean;

import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.coderf.arklab.common.enums.AttachmentTypeEnum;
import io.coderf.arklab.core.utils.DateUtil;
import io.coderf.arklab.core.utils.FileUtil;

/**
 * 信息大图预览条目：在 {@link PreviewItem} 之上补充标题、时间、定位文案。
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/9/11
 */
public class PreviewInfoBean {

    /** 预览媒体条目 */
    @Nullable
    private PreviewItem previewItem;
    /** 图片地址（无 PreviewItem 时使用） */
    @Nullable
    private String path;
    /** 标题 */
    @Nullable
    private String title;
    /** 时间文本 */
    @Nullable
    private String timeText;
    /** 定位图标是否处于选中状态 */
    private boolean locationIconSelected = false;
    /** 定位文本 */
    @Nullable
    private String locationText;
    /** 元数据，可存 json */
    @Nullable
    private String metaData;

    public PreviewInfoBean() {
    }

    /**
     * 用预览条目创建，标题和时间稍后从条目解析
     *
     * @param previewItem 图片或视频条目
     */
    public static PreviewInfoBean of(@NonNull PreviewItem previewItem) {
        PreviewInfoBean bean = new PreviewInfoBean();
        bean.previewItem = previewItem;
        return bean;
    }

    /**
     * @param previewItem  图片或视频条目
     * @param title        自定义标题，为空时用文件名
     * @param timeText     自定义时间，为空时用条目创建时间
     * @param locationText 自定义定位，为空时用经纬度
     */
    public static PreviewInfoBean of(@NonNull PreviewItem previewItem,
                                     @Nullable String title,
                                     @Nullable String timeText,
                                     @Nullable String locationText) {
        PreviewInfoBean bean = of(previewItem);
        bean.title = title;
        bean.timeText = timeText;
        bean.locationText = locationText;
        return bean;
    }

    /**
     * @param path         图片或视频地址
     * @param title        标题
     * @param timeText     时间文案
     * @param locationText 定位文案
     */
    public static PreviewInfoBean of(@Nullable String path,
                                     @Nullable String title,
                                     @Nullable String timeText,
                                     @Nullable String locationText) {
        PreviewInfoBean bean = new PreviewInfoBean();
        bean.path = path;
        bean.title = title;
        bean.timeText = timeText;
        bean.locationText = locationText;
        return bean;
    }

    /**
     * @param items 预览条目列表，null 返回空列表
     */
    public static List<PreviewInfoBean> fromItems(@Nullable List<PreviewItem> items) {
        List<PreviewInfoBean> list = new ArrayList<>();
        if (items == null) {
            return list;
        }
        for (PreviewItem item : items) {
            if (item != null) {
                list.add(of(item));
            }
        }
        return list;
    }

    /**
     * 用路径列表创建条目，标题取文件名
     *
     * @param paths 图片或视频地址，null 返回空列表
     */
    public static List<PreviewInfoBean> fromPaths(@Nullable List<String> paths) {
        List<PreviewInfoBean> list = new ArrayList<>();
        if (paths == null) {
            return list;
        }
        for (String item : paths) {
            PreviewInfoBean bean = new PreviewInfoBean();
            bean.path = item;
            bean.title = FileUtil.getFileName(item);
            list.add(bean);
        }
        return list;
    }

    @Nullable
    public PreviewItem getPreviewItem() {
        return previewItem;
    }

    public PreviewInfoBean setPreviewItem(@Nullable PreviewItem previewItem) {
        this.previewItem = previewItem;
        return this;
    }

    @Nullable
    public String getRawPath() {
        return path;
    }

    public PreviewInfoBean setPath(@Nullable String path) {
        this.path = path;
        return this;
    }

    @Nullable
    public String getTitle() {
        return title;
    }

    public PreviewInfoBean setTitle(@Nullable String title) {
        this.title = title;
        return this;
    }

    @Nullable
    public String getTimeText() {
        return timeText;
    }

    public PreviewInfoBean setTimeText(@Nullable String timeText) {
        this.timeText = timeText;
        return this;
    }

    public boolean isLocationIconSelected() {
        return locationIconSelected;
    }

    public PreviewInfoBean setLocationIconSelected(boolean locationIconSelected) {
        this.locationIconSelected = locationIconSelected;
        return this;
    }

    @Nullable
    public String getLocationText() {
        return locationText;
    }

    public PreviewInfoBean setLocationText(@Nullable String locationText) {
        this.locationText = locationText;
        return this;
    }

    /**
     * 实际加载路径：优先预览条目 path，其次自身 path。
     */
    @NonNull
    public String getPath() {
        if (previewItem != null && !TextUtils.isEmpty(previewItem.getPath())) {
            return previewItem.getPath();
        }
        return path == null ? "" : path;
    }

    /**
     * 列表/相册条等小图展示地址。
     */
    @NonNull
    public String getDisplayPath(boolean preferThumbnail) {
        if (preferThumbnail && previewItem != null && !TextUtils.isEmpty(previewItem.getThumbnail())) {
            return previewItem.getThumbnail();
        }
        return getPath();
    }

    /** 媒体类型。没有类型时按图片处理 */
    @NonNull
    public String getFileType() {
        if (previewItem != null && !TextUtils.isEmpty(previewItem.getType())) {
            return previewItem.getType();
        }
        return AttachmentTypeEnum.IMAGE.typeValue;
    }

    /** 文件名。优先预览条目文件名，否则从路径截取 */
    @NonNull
    public String getFileName() {
        if (previewItem != null && !TextUtils.isEmpty(previewItem.getFileName())) {
            return previewItem.getFileName();
        }
        return FileUtil.getFileName(getPath());
    }

    @Nullable
    public String getMetaData() {
        return metaData;
    }

    public void setMetaData(@Nullable String metaData) {
        this.metaData = metaData;
    }

    /** 第一行：图片名称。优先自定义 title，否则文件名。 */
    @NonNull
    public String resolveTitle() {
        if (!TextUtils.isEmpty(title)) {
            return title;
        }
        String fileName = getFileName();
        return fileName == null ? "" : fileName;
    }

    /** 第二行：时间。优先自定义文案，否则格式化条目 createTime。 */
    @NonNull
    public String resolveTimeText() {
        if (!TextUtils.isEmpty(timeText)) {
            return timeText;
        }
        if (previewItem != null && previewItem.getCreateTime() > 0) {
            String formatted = DateUtil.getDateTimeFromMillis(previewItem.getCreateTime());
            return formatted == null ? "" : formatted;
        }
        return "";
    }

    /** 第三行：定位位置。优先自定义文案，否则经纬度。 */
    @NonNull
    public String resolveLocationText() {
        if (!TextUtils.isEmpty(locationText)) {
            return locationText;
        }
        if (previewItem == null) {
            return "";
        }
        Double lat = previewItem.getLatitude();
        Double lng = previewItem.getLongitude();
        if (lat == null || lng == null) {
            return "";
        }
        if (lat == 0.0 && lng == 0.0) {
            return "";
        }
        return String.format(Locale.US, "%.6f, %.6f", lat, lng);
    }

    /**
     * 转成普通预览条目，供保存/播放复用 path 与 type。
     */
    @NonNull
    public PreviewItem toPreviewItem() {
        if (previewItem != null) {
            return previewItem;
        }
        return new PreviewItem(
                getPath(),
                null,
                getFileType(),
                getFileName(),
                metaData,
                0L,
                null,
                null,
                null
        );
    }
}

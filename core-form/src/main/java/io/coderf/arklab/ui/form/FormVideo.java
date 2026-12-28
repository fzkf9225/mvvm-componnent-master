package io.coderf.arklab.ui.form;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.textview.MaterialTextView;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.lifecycle.LifecycleOwner;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.coderf.arklab.common.adapter.VideoAddAdapter;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.enums.UploadStatusEnum;
import io.coderf.arklab.common.listener.OnUploadRetryClickListener;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.media.MediaBuilder;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.bean.MediaBean;
import io.coderf.arklab.media.bean.MediaResult;
import io.coderf.arklab.media.dialog.OpenShootDialog;
import io.coderf.arklab.media.enums.MediaTypeEnum;
import io.coderf.arklab.media.compress.video.VideoExportPreset;
import io.coderf.arklab.media.listener.MediaListener;
import io.coderf.arklab.ui.R;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;

/**
 * FormVideo 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/12/26 16:27
 */
public class FormVideo extends FormMedia implements VideoAddAdapter.VideoAddListener, VideoAddAdapter.VideoClearListener, OnUploadRetryClickListener {
    /**
     * 是否启用压缩，默认为true：启用压缩
     */
    protected boolean compress ;
    /**
     * 压缩质量，默认为低质量
     */
    protected int compressVideo;
    /**
     * 适配器
     */
    protected VideoAddAdapter videoAddAdapter;
    /**
     * 媒体管理器
     */
    protected MediaHelper mediaHelper;
    /**
     * 媒体选择类型，默认为：相册相机都可
     */
    protected int mediaType;
    /**
     * 添加视频适配监听器
     */
    protected VideoAddAdapter.VideoAddListener videoAddListener;
    /**
     * 删除视频监听器
     */
    protected VideoAddAdapter.VideoClearListener videoClearListener;
    /**
     * 最大可选数量
     */
    protected int maxCount;
    /**
     * 显示数量标签文字大小
     */
    protected float formCountLabelTextSize;
    /**
     * 显示数量标签文字颜色
     */
    protected int countLabelTextColor;
    /**
     * 是否显示数量标签
     */
    protected boolean showCountLabel;
    /**
     * 拍摄视频最大时长，单位：秒，默认为30秒
     */
    protected int maxVideoDuration;

    /**
     * 显示数量标签控件
     */
    protected MaterialTextView tvCountLabel;

    public FormVideo(@NonNull Context context) {
        super(context);
    }

    public FormVideo(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public FormVideo(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void initAttr(AttributeSet attrs) {
        super.initAttr(attrs);
        if (attrs != null) {
            TypedArray typedArray = getContext().obtainStyledAttributes(attrs, R.styleable.FormUI);
            required = typedArray.getBoolean(R.styleable.FormUI_required, false);
            compress = typedArray.getBoolean(R.styleable.FormUI_compress, true);
            maxVideoDuration = typedArray.getInt(R.styleable.FormUI_maxVideoDuration, 30);
            compressVideo = typedArray.getInt(R.styleable.FormUI_compress_video, VideoExportPreset.LOW.getAttrValue());
            mediaType = typedArray.getInt(R.styleable.FormUI_mediaType, OpenShootDialog.CAMERA_ALBUM);
            maxCount = typedArray.getInt(R.styleable.FormUI_maxCount, MediaHelper.DEFAULT_ALBUM_MAX_COUNT);
            formCountLabelTextSize = typedArray.getDimension(R.styleable.FormUI_formCountLabelTextSize, DensityUtil.sp2px(getContext(), 14));
            countLabelTextColor = typedArray.getColor(R.styleable.FormUI_countLabelTextColor, ThemeAttrs.onSurfaceVariant(getContext()));
            showCountLabel = typedArray.getBoolean(R.styleable.FormUI_showCountLabel, true);
            typedArray.recycle();
        } else {
            mediaType = OpenShootDialog.CAMERA_ALBUM;
            showCountLabel = true;
            maxVideoDuration = 30;
            formCountLabelTextSize = DensityUtil.sp2px(getContext(), 14);
            countLabelTextColor = ThemeAttrs.onSurfaceVariant(getContext());
            compress = true;
            compressVideo = VideoExportPreset.LOW.getAttrValue();
            labelTextColor = io.coderf.arklab.common.utils.theme.ThemeAttrs.onSurface(getContext());
        }
    }

    /**
     * 修改mediaType值，传 OpenImageDialog.ALBUM/ OpenImageDialog.CAMERA/ OpenImageDialog.CAMERA_ALBUM
     *
     * @param mediaType
     */
    public void setMediaType(int mediaType) {
        this.mediaType = mediaType;
    }

    public MaterialTextView getTvCountLabel() {
        return tvCountLabel;
    }

    @Override
    protected void init() {
        super.init();
        if (showCountLabel) {
            createCountLabel();
            layoutCountLabel();
        }
        videoAddAdapter = new VideoAddAdapter(maxCount);
        videoAddAdapter.setBgColor(itemBgColor);
        videoAddAdapter.setRadius(radius);
        videoAddAdapter.setErrorImage(errorImage);
        videoAddAdapter.setPlaceholderImage(placeholderImage);
        videoAddAdapter.setClearImage(clearImage);
        videoAddAdapter.setClearImageWidth((int) clearImageWidth);
        videoAddAdapter.setClearImageHeight((int) clearImageHeight);
        videoAddAdapter.setClearImageTopMargin((int) clearImageTopMargin);
        videoAddAdapter.setClearImageEndMargin((int) clearImageEndMargin);
        videoAddAdapter.setVideoAddListener(this);
        videoAddAdapter.setVideoClearListener(this);
        videoAddAdapter.setOnUploadRetryClickListener(this);
        applyPreviewPhotoConfigure(videoAddAdapter);
        mediaRecyclerView.setAdapter(videoAddAdapter);
        mediaRecyclerView.setClipChildren(false);
        setClipChildren(false);
    }

    public boolean isCompress() {
        return compress;
    }

    public void setCompress(boolean compress) {
        this.compress = compress;
        syncAlbumSheetCompress(mediaHelper, compress);
    }

    public void setMaxCount(int maxCount) {
        this.maxCount = maxCount;
    }

    public int getCompressVideo() {
        return compressVideo;
    }

    public void setCompressVideo(int compressVideo) {
        this.compressVideo = compressVideo;
    }

    public int getMaxVideoDuration() {
        return maxVideoDuration;
    }

    public void setMaxVideoDuration(int maxVideoDuration) {
        this.maxVideoDuration = maxVideoDuration;
    }

    public VideoAddAdapter getAdapter() {
        return videoAddAdapter;
    }

    @Override
    public String[] defaultFileType() {
        return new String[]{"video/*"};
    }

    public void createCountLabel() {
        tvCountLabel = new MaterialTextView(getContext());
        tvCountLabel.setId(View.generateViewId());
        tvCountLabel.setLines(1);
        tvCountLabel.setTextColor(countLabelTextColor);
        tvCountLabel.setTextSize(TypedValue.COMPLEX_UNIT_PX, formCountLabelTextSize);
        tvCountLabel.setText("0/" + maxCount);
        LayoutParams params = new LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        params.setMarginStart((int) labelStartMargin);
        params.setMarginEnd((int) labelStartMargin);
        addView(tvCountLabel, params);
    }

    public void layoutCountLabel() {
        ConstraintSet constraintSet = new ConstraintSet();
        constraintSet.clone(this);
        constraintSet.connect(tvCountLabel.getId(), ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END);
        constraintSet.connect(tvCountLabel.getId(), ConstraintSet.TOP, tvLabel.getId(), ConstraintSet.TOP);
        constraintSet.connect(tvCountLabel.getId(), ConstraintSet.BOTTOM, tvLabel.getId(), ConstraintSet.BOTTOM);
        constraintSet.applyTo(this);
    }


    public void setOnVideoAddListener(VideoAddAdapter.VideoAddListener videoAddListener) {
        this.videoAddListener = videoAddListener;
    }

    public void setOnVideoClearListener(VideoAddAdapter.VideoClearListener onVideoClearListener) {
        this.videoClearListener = onVideoClearListener;
    }

    @Override
    protected void bindPreviewPhotoConfigure() {
        applyPreviewPhotoConfigure(videoAddAdapter);
    }

    public int getMaxCount() {
        return maxCount;
    }

    public List<AttachmentBean> getVideos() {
        return videoAddAdapter.getList();
    }

    @Override
    protected int getValidationItemCount() {
        if (videoAddAdapter == null || videoAddAdapter.getList() == null) {
            return 0;
        }
        return videoAddAdapter.getList().size();
    }


    @SuppressLint("NotifyDataSetChanged")
    public void setUriVideos(List<Uri> videos) {
        if (videos == null) {
            videoAddAdapter.setList(new ArrayList<>());
            videoAddAdapter.notifyDataSetChanged();
            return;
        }
        videoAddAdapter.setList(AttachmentUtil.uriListToAttachmentList(videos));
        videoAddAdapter.notifyDataSetChanged();
        refreshCountLabel();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setVideos(List<AttachmentBean> videos) {
        if (videos == null) {
            videos = new ArrayList<>();
        }
        videoAddAdapter.setList(videos);
        videoAddAdapter.notifyDataSetChanged();
        refreshCountLabel();
    }

    @Override
    public void videoAdd(View view) {
        if (videoAddListener != null) {
            videoAddListener.videoAdd(view);
            return;
        }
        mediaHelper.openShootDialog(view, mediaType);
    }

    public MediaHelper getMediaHelper() {
        return mediaHelper;
    }

    public int getMediaType() {
        return mediaType;
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void videoClear(View view, int position) {
        if (videoClearListener != null) {
            videoClearListener.videoClear(view, position);
            return;
        }
        videoAddAdapter.getList().remove(position);
        videoAddAdapter.notifyDataSetChanged();
        refreshCountLabel();
    }

    public void refreshCountLabel() {
        if (tvCountLabel == null) {
            return;
        }
        tvCountLabel.setText((videoAddAdapter.getList() == null ? 0 : videoAddAdapter.getList().size()) + "/" + maxCount);
    }

    @SuppressLint("NotifyDataSetChanged")
    public void bindLifecycle(LifecycleOwner lifecycleOwner) {
        bindUploadViewModel(lifecycleOwner, "FormVideo");
        mediaHelper = new MediaBuilder(getContext())
                .bindLifeCycle(lifecycleOwner)
                .setActivityResultKeyPrefix(resolveMediaResultKeyPrefix("FormVideo"))
                .setVideoMaxSelectedCount(maxCount == -1 ? Integer.MAX_VALUE : maxCount)
                .setChooseType(chooseType)
                .setWriteCaptureExifMetadata(writeCaptureExifMetadata)
                .setVideoPreset(VideoExportPreset.fromAttrValue(compressVideo))
                .setVideoType(fileType)
                .setDefaultVideoSubPath(saveSubPath)
                .setMaxVideoTime(maxVideoDuration)
                .setShowPermissionDialog(protocolDialog)
                .setAlbumSheetConfig(resolveAlbumSheetConfig(compress))
                .setSheetCompressEnabled(compress)
                .setVideoSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return videoAddAdapter.getList().size();
                    }
                })
                .builder();
        // 视频选择 / 压缩统一结果
        io.coderf.arklab.media.MediaUiStateBinder.bindResults(lifecycleOwner, mediaHelper, result -> {
            if (result == null || result.isEmpty()) {
                return;
            }
            MediaBean mediaBean = result.getMediaBean();
            if (result instanceof MediaResult.Pick) {
                if (mediaBean.getMediaType() != MediaTypeEnum.VIDEO) {
                    return;
                }
                // 半屏：勾选原图或 compress=false 走 Pick；未勾选且 compress=true 由 MediaHelper 压完后走 Compress。
                // 相机 / 系统选图仍是 Pick，这里按 compress 决定是否再压。
                if (compress && !mediaBean.getSendOriginal()) {
                    mediaHelper.startCompressVideo(mediaBean.getMediaList());
                    return;
                }
                appendVideosAndMaybeUpload(mediaBean.getMediaList());
            } else if (result instanceof MediaResult.Compress) {
                if (mediaBean.getMediaType() != MediaTypeEnum.VIDEO) {
                    return;
                }
                appendVideosAndMaybeUpload(mediaBean.getMediaList());
            }
        });
    }

    /**
     * Pick（未开压缩）与 Compress 共用：入列表、权限、计数、可选自动上传。
     */
    @SuppressLint("NotifyDataSetChanged")
    private void appendVideosAndMaybeUpload(List<Uri> uris) {
        List<AttachmentBean> attachmentList = AttachmentUtil.uriListToAttachmentList(uris);
        videoAddAdapter.getList().addAll(attachmentList);
        videoAddAdapter.notifyDataSetChanged();
        if (requireUriPermission) {
            AttachmentUtil.takeUriPermission(getContext(), uris);
        }
        refreshCountLabel();
        if (!autoUpload) {
            return;
        }
        uploadAttachments(attachmentList);
    }

    @Override
    protected void onUploadStatusChanged(
            @Nullable String mobileId,
            @NonNull UploadStatusEnum status,
            @NonNull String message) {
        if (videoAddAdapter != null) {
            videoAddAdapter.updateUploadStatus(mobileId, status, message);
        }
    }

    @Override
    public void onRetryClick(@NotNull View v, int pos) {
        uploadAttachments(Collections.singletonList(videoAddAdapter.getList().get(pos)));
    }

}


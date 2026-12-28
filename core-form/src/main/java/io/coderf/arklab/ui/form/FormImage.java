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

import io.coderf.arklab.common.adapter.ImageAddAdapter;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.enums.UploadStatusEnum;
import io.coderf.arklab.common.listener.OnUploadRetryClickListener;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.media.MediaBuilder;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.bean.MediaBean;
import io.coderf.arklab.media.bean.MediaResult;
import io.coderf.arklab.media.dialog.OpenImageDialog;
import io.coderf.arklab.media.enums.MediaTypeEnum;
import io.coderf.arklab.media.listener.MediaListener;
import io.coderf.arklab.ui.R;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;

/**
 * FormImage 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/12/26 16:27
 */
public class FormImage extends FormMedia implements ImageAddAdapter.ImageViewAddListener, ImageAddAdapter.ImageViewClearListener, OnUploadRetryClickListener {
    /**
     * 是否压缩，默认为true：启用压缩
     */
    protected boolean compress;
    /**
     * 压缩图片大小，默认为300kb
     */
    protected int compressImageSize;
    /**
     * 适配器
     */
    protected ImageAddAdapter imageAddAdapter;
    /**
     * 媒体管理器
     */
    protected MediaHelper mediaHelper;
    /**
     * 媒体选择类型，默认：相机和相册
     */
    protected int mediaType;
    /**
     * 添加图片监听器
     */
    protected ImageAddAdapter.ImageViewAddListener onImageAddListener;
    /**
     * 删除图片监听器
     */
    protected ImageAddAdapter.ImageViewClearListener onImageClearListener;
    /**
     * 最大可选数量
     */
    protected int maxCount;
    /**
     * 显示数量标签文字大小
     */
    protected float formCountLabelTextSize;
    /**
     * 显示数量标签颜色
     */
    protected int countLabelTextColor;
    /**
     * 是否显示数量标签
     */
    protected boolean showCountLabel;
    /**
     * 数量标签控件
     */
    protected MaterialTextView tvCountLabel;

    public FormImage(@NonNull Context context) {
        super(context);
    }

    public FormImage(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public FormImage(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    private boolean isInitialized = false;  // 添加初始化标志

    @Override
    protected void initAttr(AttributeSet attrs) {
        if (isInitialized) {
            return;
        }
        super.initAttr(attrs);
        if (attrs != null) {
            TypedArray typedArray = getContext().obtainStyledAttributes(attrs, R.styleable.FormUI);
            compress = typedArray.getBoolean(R.styleable.FormUI_compress, true);
            formCountLabelTextSize = typedArray.getDimension(R.styleable.FormUI_formCountLabelTextSize, DensityUtil.sp2px(getContext(), 14));
            countLabelTextColor = typedArray.getColor(R.styleable.FormUI_countLabelTextColor, ThemeAttrs.onSurfaceVariant(getContext()));
            showCountLabel = typedArray.getBoolean(R.styleable.FormUI_showCountLabel, true);
            compressImageSize = typedArray.getInt(R.styleable.FormUI_compressImageSize, 300);
            mediaType = typedArray.getInt(R.styleable.FormUI_mediaType, OpenImageDialog.CAMERA_ALBUM);
            maxCount = typedArray.getInt(R.styleable.FormUI_maxCount, MediaHelper.DEFAULT_ALBUM_MAX_COUNT);
            typedArray.recycle();
        } else {
            showCountLabel = true;
            formCountLabelTextSize = DensityUtil.sp2px(getContext(), 14);
            countLabelTextColor = ThemeAttrs.onSurfaceVariant(getContext());
            compress = true;
            compressImageSize = 300;
            labelTextColor = io.coderf.arklab.common.utils.theme.ThemeAttrs.onSurface(getContext());
        }
        isInitialized = true;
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

    public int getCompressImageSize() {
        return compressImageSize;
    }

    public void setCompressImageSize(int compressImageSize) {
        this.compressImageSize = compressImageSize;
    }

    @Override
    public String[] defaultFileType() {
        return new String[]{"image/*"};
    }

    public MaterialTextView getTvCountLabel() {
        return tvCountLabel;
    }

    /**
     * 修改mediaType值，传 OpenImageDialog.ALBUM/ OpenImageDialog.CAMERA/ OpenImageDialog.CAMERA_ALBUM
     *
     * @param mediaType
     */
    public void setMediaType(int mediaType) {
        this.mediaType = mediaType;
    }

    @Override
    protected void init() {
        super.init();
        if (showCountLabel) {
            createCountLabel();
            layoutCountLabel();
        }
        imageAddAdapter = new ImageAddAdapter(maxCount);
        imageAddAdapter.setBgColor(itemBgColor);
        imageAddAdapter.setRadius(radius);
        imageAddAdapter.setErrorImage(errorImage);
        imageAddAdapter.setPlaceholderImage(placeholderImage);
        imageAddAdapter.setClearImage(clearImage);
        imageAddAdapter.setClearImageWidth((int) clearImageWidth);
        imageAddAdapter.setClearImageHeight((int) clearImageHeight);
        imageAddAdapter.setClearImageTopMargin((int) clearImageTopMargin);
        imageAddAdapter.setClearImageEndMargin((int) clearImageEndMargin);
        imageAddAdapter.setImageViewAddListener(this);
        imageAddAdapter.setImageViewClearListener(this);
        imageAddAdapter.setOnUploadRetryClickListener(this);
        applyPreviewPhotoConfigure(imageAddAdapter);
        mediaRecyclerView.setAdapter(imageAddAdapter);
        mediaRecyclerView.setClipChildren(false);
        setClipChildren(false);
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

    public void setOnImageAddListener(ImageAddAdapter.ImageViewAddListener onImageAddListener) {
        this.onImageAddListener = onImageAddListener;
    }

    public void setOnImageClearListener(ImageAddAdapter.ImageViewClearListener onImageClearListener) {
        this.onImageClearListener = onImageClearListener;
    }

    @Override
    protected void bindPreviewPhotoConfigure() {
        applyPreviewPhotoConfigure(imageAddAdapter);
    }

    public int getMaxCount() {
        return maxCount;
    }

    public List<AttachmentBean> getImages() {
        return imageAddAdapter.getList();
    }

    @Override
    protected int getValidationItemCount() {
        if (imageAddAdapter == null || imageAddAdapter.getList() == null) {
            return 0;
        }
        return imageAddAdapter.getList().size();
    }

    public ImageAddAdapter getAdapter() {
        return imageAddAdapter;
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    public void setUriImages(List<Uri> images) {
        if (images == null) {
            imageAddAdapter.setList(new ArrayList<>());
            imageAddAdapter.notifyDataSetChanged();
            return;
        }
        List<AttachmentBean> attachmentList = AttachmentUtil.uriListToAttachmentList(images);
        imageAddAdapter.setList(attachmentList);
        imageAddAdapter.notifyDataSetChanged();
        AttachmentUtil.enrichLiveInfoAsync(getContext(), attachmentList,
                () -> imageAddAdapter.notifyDataSetChanged());
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    public void setImages(List<AttachmentBean> images) {
        if (images == null) {
            images = new ArrayList<>();
        }
        imageAddAdapter.setList(images);
        imageAddAdapter.notifyDataSetChanged();
        AttachmentUtil.enrichLiveInfoAsync(getContext(), images,
                () -> imageAddAdapter.notifyDataSetChanged());
        refreshCountLabel();
    }

    @SuppressLint("SetTextI18n")
    public void refreshCountLabel() {
        if (tvCountLabel == null) {
            return;
        }
        tvCountLabel.setText((imageAddAdapter.getList() == null ? 0 : imageAddAdapter.getList().size()) + "/" + maxCount);
    }

    @Override
    public void imgAdd(View view) {
        if (onImageAddListener != null) {
            onImageAddListener.imgAdd(view);
            return;
        }
        mediaHelper.openImageDialog(view, mediaType);
    }

    public MediaHelper getMediaHelper() {
        return mediaHelper;
    }

    public int getMediaType() {
        return mediaType;
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    @Override
    public void imgClear(View view, int position) {
        if (onImageClearListener != null) {
            onImageClearListener.imgClear(view, position);
            return;
        }
        imageAddAdapter.getList().remove(position);
        imageAddAdapter.notifyDataSetChanged();
        refreshCountLabel();
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    public void bindLifecycle(LifecycleOwner lifecycleOwner) {
        bindUploadViewModel(lifecycleOwner, "FormImage");
        mediaHelper = new MediaBuilder(getContext())
                .bindLifeCycle(lifecycleOwner)
                .setActivityResultKeyPrefix(resolveMediaResultKeyPrefix("FormImage"))
                .setImageMaxSelectedCount(maxCount == -1 ? Integer.MAX_VALUE : maxCount)
                .setChooseType(chooseType)
                .setShowPermissionDialog(protocolDialog)
                .setDefaultImageSubPath(saveSubPath)
                .setWriteCaptureExifMetadata(writeCaptureExifMetadata)
                .setImageType(fileType)
                .setImageSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return imageAddAdapter.getList().size();
                    }
                })
                .setImageTargetSizeKb(compressImageSize)
                .setImageSkipUnderKb(compressImageSize)
                .setAlbumSheetConfig(resolveAlbumSheetConfig(compress))
                .setSheetCompressEnabled(compress)
                .builder();
        // 图片选择 / 压缩统一结果
        io.coderf.arklab.media.MediaUiStateBinder.bindResults(lifecycleOwner, mediaHelper, result -> {
            if (result == null || result.isEmpty()) {
                return;
            }
            MediaBean mediaBean = result.getMediaBean();
            if (result instanceof MediaResult.Pick) {
                if (mediaBean.getMediaType() != MediaTypeEnum.IMAGE) {
                    return;
                }
                // 半屏：勾选原图或 compress=false 走 Pick；未勾选且 compress=true 由 MediaHelper 压完后走 Compress。
                // 相机 / 系统选图仍是 Pick，这里按 compress 决定是否再压。
                if (compress && !mediaBean.getSendOriginal()) {
                    mediaHelper.startCompressImage(mediaBean.getMediaList());
                    return;
                }
                appendImagesAndMaybeUpload(mediaBean.getMediaList());
            } else if (result instanceof MediaResult.Compress) {
                if (mediaBean.getMediaType() != MediaTypeEnum.IMAGE) {
                    return;
                }
                appendImagesAndMaybeUpload(mediaBean.getMediaList());
            }
        });
    }

    /**
     * Pick（未开压缩）与 Compress 共用：入列表、实况识别、权限、计数、可选自动上传。
     */
    @SuppressLint("NotifyDataSetChanged")
    private void appendImagesAndMaybeUpload(List<Uri> uris) {
        List<AttachmentBean> attachmentList = AttachmentUtil.uriListToAttachmentList(uris);
        imageAddAdapter.getList().addAll(attachmentList);
        imageAddAdapter.notifyDataSetChanged();
        // 异步识别实况，供九宫格角标与大图预览使用
        AttachmentUtil.enrichLiveInfoAsync(getContext(), attachmentList,
                () -> imageAddAdapter.notifyDataSetChanged());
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
        if (imageAddAdapter != null) {
            imageAddAdapter.updateUploadStatus(mobileId, status, message);
        }
    }

    @Override
    public void onRetryClick(@NotNull View v, int pos) {
        uploadAttachments(Collections.singletonList(imageAddAdapter.getList().get(pos)));
    }
}


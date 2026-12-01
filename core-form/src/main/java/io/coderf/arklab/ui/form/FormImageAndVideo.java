package io.coderf.arklab.ui.form;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.textview.MaterialTextView;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.coderf.arklab.common.adapter.MediaAddAdapter;
import io.coderf.arklab.common.api.ErrorConsumer;
import io.coderf.arklab.common.bean.ApiRequestOptions;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.enums.UploadStatusEnum;
import io.coderf.arklab.common.listener.OnUploadRetryClickListener;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.core.utils.CollectionUtil;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.common.utils.common.FileUploadUtil;
import io.coderf.arklab.core.utils.FileUtil;
import io.coderf.arklab.media.MediaBuilder;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.bean.MediaBean;
import io.coderf.arklab.media.bean.MediaResult;
import io.coderf.arklab.media.dialog.OpenMediaDialog;
import io.coderf.arklab.media.enums.MediaPickerTypeEnum;
import io.coderf.arklab.media.enums.MediaTypeEnum;
import io.coderf.arklab.media.compress.video.VideoExportPreset;
import io.coderf.arklab.media.listener.MediaListener;
import io.coderf.arklab.ui.R;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import okhttp3.MultipartBody;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;

/**
 * FormImageAndVideo 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/12/26 16:27
 */
public class FormImageAndVideo extends FormMedia implements MediaAddAdapter.MediaAddListener, MediaAddAdapter.MediaClearListener , OnUploadRetryClickListener {
    /**
     * 是否压缩，默认为true：启用压缩
     */
    protected boolean compress;
    /**
     * 压缩图片大小，默认为300kb
     */
    protected int compressImageSize;
    /**
     * 压缩质量，默认为低质量
     */
    protected int compressVideo;
    /**
     * 适配器
     */
    protected MediaAddAdapter mediaAddAdapter;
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
    protected MediaAddAdapter.MediaAddListener onMediaAddListener;
    /**
     * 删除图片监听器
     */
    protected MediaAddAdapter.MediaClearListener onMediaClearListener;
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
    /**
     * 拍摄视频最大时长，单位：秒，默认为30秒
     */
    protected int maxVideoDuration;

    public FormImageAndVideo(@NonNull Context context) {
        super(context);
    }

    public FormImageAndVideo(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public FormImageAndVideo(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void initAttr(AttributeSet attrs) {
        super.initAttr(attrs);
        if (attrs != null) {
            TypedArray typedArray = getContext().obtainStyledAttributes(attrs, R.styleable.FormUI);
            compress = typedArray.getBoolean(R.styleable.FormUI_compress, true);
            maxVideoDuration = typedArray.getInt(R.styleable.FormUI_maxVideoDuration, 30);
            formCountLabelTextSize = typedArray.getDimension(R.styleable.FormUI_formCountLabelTextSize, DensityUtil.sp2px(getContext(), 14));
            compressVideo = typedArray.getInt(R.styleable.FormUI_compress_video, VideoExportPreset.LOW.getAttrValue());
            countLabelTextColor = typedArray.getColor(R.styleable.FormUI_countLabelTextColor, ThemeAttrs.onSurfaceVariant(getContext()));
            showCountLabel = typedArray.getBoolean(R.styleable.FormUI_showCountLabel, true);
            compressImageSize = typedArray.getInt(R.styleable.FormUI_compressImageSize, 300);
            mediaType = typedArray.getInt(R.styleable.FormUI_mediaType, OpenMediaDialog.CAMERA_SHOOT_ALBUM);
            maxCount = typedArray.getInt(R.styleable.FormUI_maxCount, MediaHelper.DEFAULT_ALBUM_MAX_COUNT);
            typedArray.recycle();
        } else {
            mediaType = OpenMediaDialog.CAMERA_SHOOT_ALBUM;
            showCountLabel = true;
            formCountLabelTextSize = DensityUtil.sp2px(getContext(), 14);
            countLabelTextColor = ThemeAttrs.onSurfaceVariant(getContext());
            compress = true;
            compressImageSize = 300;
            maxVideoDuration = 30;
            compressVideo = VideoExportPreset.LOW.getAttrValue();
            labelTextColor = io.coderf.arklab.common.utils.theme.ThemeAttrs.onSurface(getContext());
        }
    }

    public int getMaxVideoDuration() {
        return maxVideoDuration;
    }

    public void setMaxVideoDuration(int maxVideoDuration) {
        this.maxVideoDuration = maxVideoDuration;
    }

    public boolean isShowCountLabel() {
        return showCountLabel;
    }

    public void setShowCountLabel(boolean showCountLabel) {
        this.showCountLabel = showCountLabel;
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

    public int getCompressImageSize() {
        return compressImageSize;
    }

    public void setCompressImageSize(int compressImageSize) {
        this.compressImageSize = compressImageSize;
    }

    public boolean isCompress() {
        return compress;
    }

    public void setCompress(boolean compress) {
        this.compress = compress;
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
    public void upload(String url, List<AttachmentBean> attachmentList) {
        if (CollectionUtil.isEmpty(attachmentList)) {
            return;
        }

        if (fileApiService == null) {
            throw new NullPointerException("fileApiService is null");
        }
        Disposable disposable = Observable.fromIterable(attachmentList)
                .flatMap(attachmentBean -> {
                    // 创建文件部分并处理上传进度
                    MultipartBody.Part filePart = FileUploadUtil.createTempFilePart(getContext(),
                            Uri.parse(attachmentBean.getPath()),
                            (uri, currentPos, totalCount, percent) -> handler.post(() ->
                                    mediaAddAdapter.updateUploadStatus(attachmentBean.getMobileId(),
                                            percent == 100 ? UploadStatusEnum.SUCCESS : UploadStatusEnum.UPLOADING,
                                            percent + "")
                            ));
                    // 执行上传请求
                    return fileApiService.performUpload(url, filePart)
                            .doOnSubscribe(dis-> handler.post(() ->
                                    mediaAddAdapter.updateUploadStatus(attachmentBean.getMobileId(),
                                            UploadStatusEnum.UPLOADING, "开始上传")
                            ))
                            .doOnNext(responseBody -> {
                                attachmentBean.setUploadInfo(responseBody);
                                handler.post(() ->
                                        mediaAddAdapter.updateUploadStatus(attachmentBean.getMobileId(),
                                                UploadStatusEnum.SUCCESS, "上传成功")
                                );
                            })
                            .onErrorResumeNext(throwable -> {
                                handler.post(() ->
                                        mediaAddAdapter.updateUploadStatus(attachmentBean.getMobileId(),
                                                UploadStatusEnum.FAILURE, "点击重试")
                                );
                                return Observable.empty();
                            });
                })
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    // 处理成功响应
                }, requestUi == null ? error -> {
                    // 处理错误
                } : new ErrorConsumer(requestUi, new ApiRequestOptions.Builder()
                        .setShowDialog(false)
                        .setShowToast(true)
                        .build()));
    }

    public MediaAddAdapter getAdapter() {
        return mediaAddAdapter;
    }

    @Override
    protected void init() {
        super.init();
        if (showCountLabel) {
            createCountLabel();
            layoutCountLabel();
        }
        mediaAddAdapter = new MediaAddAdapter(maxCount);
        mediaAddAdapter.setBgColor(itemBgColor);
        mediaAddAdapter.setRadius(radius);
        mediaAddAdapter.setErrorImage(errorImage);
        mediaAddAdapter.setPlaceholderImage(placeholderImage);
        mediaAddAdapter.setClearImage(clearImage);
        mediaAddAdapter.setClearImageWidth((int) clearImageWidth);
        mediaAddAdapter.setClearImageHeight((int) clearImageHeight);
        mediaAddAdapter.setClearImageTopMargin((int) clearImageTopMargin);
        mediaAddAdapter.setClearImageEndMargin((int) clearImageEndMargin);
        mediaAddAdapter.setMediaAddListener(this);
        mediaAddAdapter.setMediaClearListener(this);
        mediaAddAdapter.setOnUploadRetryClickListener(this);
        applyPreviewPhotoConfigure(mediaAddAdapter);
        mediaRecyclerView.setAdapter(mediaAddAdapter);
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

    public void setOnMediaClearListener(MediaAddAdapter.MediaClearListener onMediaClearListener) {
        this.onMediaClearListener = onMediaClearListener;
    }

    public void setOnMediaAddListener(MediaAddAdapter.MediaAddListener onMediaAddListener) {
        this.onMediaAddListener = onMediaAddListener;
    }

    @Override
    protected void bindPreviewPhotoConfigure() {
        applyPreviewPhotoConfigure(mediaAddAdapter);
    }

    public int getMaxCount() {
        return maxCount;
    }

    public List<AttachmentBean> getMedia() {
        return mediaAddAdapter.getList();
    }

    @Override
    protected int getValidationItemCount() {
        if (mediaAddAdapter == null || mediaAddAdapter.getList() == null) {
            return 0;
        }
        return mediaAddAdapter.getList().size();
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    public void setUriMedia(List<Uri> mediaList) {
        if (mediaList == null) {
            mediaAddAdapter.setList(new ArrayList<>());
            mediaAddAdapter.notifyDataSetChanged();
            return;
        }
        List<AttachmentBean> attachmentList = AttachmentUtil.uriListToAttachmentList(mediaList);
        mediaAddAdapter.setList(attachmentList);
        mediaAddAdapter.notifyDataSetChanged();
        AttachmentUtil.enrichLiveInfoAsync(getContext(), attachmentList,
                () -> mediaAddAdapter.notifyDataSetChanged());
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    public void setMedia(List<AttachmentBean> mediaList) {
        if (mediaList == null) {
            mediaList = new ArrayList<>();
        }
        mediaAddAdapter.setList(mediaList);
        mediaAddAdapter.notifyDataSetChanged();
        AttachmentUtil.enrichLiveInfoAsync(getContext(), mediaList,
                () -> mediaAddAdapter.notifyDataSetChanged());
        refreshCountLabel();
    }

    @SuppressLint("SetTextI18n")
    public void refreshCountLabel() {
        if (tvCountLabel == null) {
            return;
        }
        tvCountLabel.setText((mediaAddAdapter.getList() == null ? 0 : mediaAddAdapter.getList().size()) + "/" + maxCount);
    }


    @Override
    public void mediaAdd(View view) {
        if (onMediaAddListener != null) {
            onMediaAddListener.mediaAdd(view);
            return;
        }
        mediaHelper.openMediaDialog(view, mediaType);
    }

    @Override
    public void mediaClear(View view, int position) {
        if (onMediaClearListener != null) {
            onMediaClearListener.mediaClear(view, position);
            return;
        }
        mediaAddAdapter.getList().remove(position);
        mediaAddAdapter.notifyDataSetChanged();
        refreshCountLabel();
    }

    public MediaHelper getMediaHelper() {
        return mediaHelper;
    }

    public int getMediaType() {
        return mediaType;
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    public void bindLifecycle(LifecycleOwner lifecycleOwner) {
        mediaHelper = new MediaBuilder(getContext())
                .bindLifeCycle(lifecycleOwner)
                .setMediaMaxSelectedCount(maxCount == -1 ? Integer.MAX_VALUE : maxCount)
                .setChooseType(MediaPickerTypeEnum.PICK)
                .setImageTargetSizeKb(compressImageSize)
                .setImageSkipUnderKb(compressImageSize)
                .setWriteCaptureExifMetadata(writeCaptureExifMetadata)
                .setMaxVideoTime(maxVideoDuration)
                .setDefaultVideoSubPath(saveSubPath)
                .setDefaultImageSubPath(saveSubPath)
                .setVideoPreset(VideoExportPreset.fromAttrValue(compressVideo))
                .setShowPermissionDialog(protocolDialog)
                .setMediaType(fileType)
                .setImageSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return mediaAddAdapter.getList().size();
                    }
                })
                .builder();
        // 图/视频选择 / 压缩统一结果
        mediaHelper.getMediaResultLiveData().observe(lifecycleOwner, result -> {
            if (result == null || result.isEmpty()) {
                return;
            }
            MediaBean mediaBean = result.getMediaBean();
            if (result instanceof MediaResult.Pick) {
                if (mediaBean.getMediaType() != MediaTypeEnum.IMAGE_AND_VIDEO) {
                    return;
                }
                if (compress) {
                    mediaHelper.startCompressMedia(mediaBean.getMediaList());
                } else {
                    List<AttachmentBean> attachmentList = AttachmentUtil.uriListToAttachmentList(mediaBean.getMediaList());

                    mediaAddAdapter.getList().addAll(attachmentList);
                    mediaAddAdapter.notifyDataSetChanged();
                    // 异步识别实况，供九宫格角标与大图预览使用
                    AttachmentUtil.enrichLiveInfoAsync(getContext(), attachmentList,
                            () -> mediaAddAdapter.notifyDataSetChanged());
                    if (requireUriPermission) {
                        AttachmentUtil.takeUriPermission(getContext(), mediaBean.getMediaList());
                    }
                    refreshCountLabel();
                    if (!autoUpload) {
                        return;
                    }
                    if (handler == null) {
                        handler = new Handler(Looper.getMainLooper());
                    }
                    upload(uploadUrl, attachmentList);
                }
            } else if (result instanceof MediaResult.Compress) {
                if (mediaBean.getMediaType() != MediaTypeEnum.IMAGE_AND_VIDEO) {
                    return;
                }
                List<AttachmentBean> attachmentList = AttachmentUtil.uriListToAttachmentList(mediaBean.getMediaList());

                mediaAddAdapter.getList().addAll(attachmentList);
                mediaAddAdapter.notifyDataSetChanged();
                AttachmentUtil.enrichLiveInfoAsync(getContext(), attachmentList,
                        () -> mediaAddAdapter.notifyDataSetChanged());
                if (requireUriPermission) {
                    AttachmentUtil.takeUriPermission(getContext(), mediaBean.getMediaList());
                }
                refreshCountLabel();
                if (!autoUpload) {
                    return;
                }
                if (handler == null) {
                    handler = new Handler(Looper.getMainLooper());
                }
                upload(uploadUrl, attachmentList);
            }
        });
    }

    @Override
    public void onRetryClick(@NotNull View v, int pos) {
        upload(uploadUrl, Collections.singletonList(mediaAddAdapter.getList().get(pos)));
    }

}


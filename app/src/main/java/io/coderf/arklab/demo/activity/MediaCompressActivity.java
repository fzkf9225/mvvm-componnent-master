package io.coderf.arklab.demo.activity;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.video.widget.VideoPlayLaunchConfig;
import io.coderf.arklab.video.widget.VideoPlayerHelper;
import io.coderf.arklab.common.adapter.MediaAddAdapter;
import io.coderf.arklab.common.base.BaseActivity;
import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.common.widget.recyclerview.GridSpacingItemDecoration;
import io.coderf.arklab.gallery.PreviewPhotoDialog;
import io.coderf.arklab.common.widget.recyclerview.FullyGridLayoutManager;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.bean.UseCase;
import io.coderf.arklab.demo.databinding.ActivityMediaCompressBinding;
import io.coderf.arklab.demo.viewmodel.MediaCompressViewModel;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.bean.MediaBean;
import io.coderf.arklab.media.bean.MediaResult;
import io.coderf.arklab.media.dialog.OpenImageDialog;
import io.coderf.arklab.media.dialog.OpenMediaDialog;
import io.coderf.arklab.media.dialog.OpenShootDialog;
import io.coderf.arklab.media.enums.MediaTypeEnum;
import io.coderf.arklab.media.compress.video.VideoExportPreset;
import io.coderf.arklab.media.module.ActivityMediaHelper;

/**
 * MediaCompressActivity 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@AndroidEntryPoint
public class MediaCompressActivity extends BaseActivity<MediaCompressViewModel, ActivityMediaCompressBinding> implements MediaAddAdapter.MediaClearListener, MediaAddAdapter.MediaAddListener {
    private UseCase useCase;
    @Inject
    @ActivityMediaHelper
    MediaHelper mediaHelper;

    private MediaAddAdapter mediaAddAdapter;

    @Override
    protected int getLayoutId() {
        return R.layout.activity_media_compress;
    }

    @Override
    public String setTitleBar() {
        return null;
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        mediaAddAdapter = new MediaAddAdapter(mediaHelper.getMediaBuilder().mediaMaxSelectedCount);
        mediaAddAdapter.setBgColor(Color.WHITE);
        mediaAddAdapter.setMediaClearListener(this);
        mediaAddAdapter.setMediaAddListener(this);
        getBinding().imageVideoRecyclerView.addItemDecoration(new GridSpacingItemDecoration(DensityUtil.dp2px(this,12)));
        getBinding().imageVideoRecyclerView.setLayoutManager(new FullyGridLayoutManager(this, 3) {
            @Override
            public boolean canScrollVertically() {
                return false;
            }
        });
        getBinding().imageVideoRecyclerView.setAdapter(mediaAddAdapter);

        getBinding().buttonImage.setOnClickListener(v -> mediaHelper.openImageDialog(v, OpenImageDialog.CAMERA_ALBUM));
        getBinding().buttonVideo.setOnClickListener(v -> mediaHelper.openShootDialog(v, OpenShootDialog.CAMERA_ALBUM));

        // 点击源视频 / 压缩后视频缩略图，跳转视频播放页
        getBinding().video.setOnClickListener(v -> playVideoIfPresent(getBinding().getSourceVideoPath(), "源视频"));
        getBinding().videoCompress.setOnClickListener(v -> playVideoIfPresent(getBinding().getCompressVideoPath(), "压缩后视频"));
        getBinding().image.setOnClickListener(v -> showPreviewPhoto(getBinding().getSourceImagePath()));
        getBinding().imageCompress.setOnClickListener(v -> showPreviewPhoto(getBinding().getCompressImagePath()));
    }

    /**
     * 打开大图预览
     */
    protected void showPreviewPhoto(Uri imagePath) {
        if (imagePath == null) {
            return;
        }
        new PreviewPhotoDialog(this)
                .createUriImageInfo(imagePath)
                .currentPosition(0)
                .show();
    }

    /**
     * 有有效 Uri 时打开视频播放页；本地 Uri 默认关闭缓存。
     *
     * @param uri   视频 Uri，null 时仅提示
     * @param title 播放页标题
     */
    private void playVideoIfPresent(Uri uri, String title) {
        if (uri == null) {
            showToast("暂无可播放的视频");
            return;
        }
        VideoPlayerHelper.show(
                this,
                VideoPlayLaunchConfig.create(uri).setTitle(title)
        );
    }

    @Override
    public void initData(Bundle bundle) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            useCase = bundle.getParcelable("args", UseCase.class);
        } else {
            useCase = bundle.getParcelable("args");
        }
        getToolbarBind().getToolbarConfig().setTitle(useCase.getName());

        mediaHelper.getMediaBuilder()
                .setImageMaxSelectedCount(1)
                .setVideoMaxSelectedCount(1)
                .setImageTargetSizeKb(300)
                .setImageSkipUnderKb(300)
                .setVideoPreset(VideoExportPreset.LOW)
                // 相册 HEVC/高分辨率视频偶发卡在 98%/99%，设置超时后回调 CompressListener.onResult 失败
                .setVideoCompressTimeoutMs(90_000L);
        // 选择 / 压缩统一结果
        mediaHelper.getMediaResultLiveData().observe(this, result -> {
            if (result == null || result.isEmpty()) {
                if (result instanceof MediaResult.Pick) {
                    showToast("未选择图片");
                }
                return;
            }
            MediaBean mediaBean = result.getMediaBean();
            if (result instanceof MediaResult.Pick) {
                if (mediaBean.getMediaType() == MediaTypeEnum.IMAGE) {
                    getBinding().setSourceImagePath(mediaBean.getMediaList().get(0));
                    mediaHelper.startCompressImage(mediaBean.getMediaList());
                } else if (mediaBean.getMediaType() == MediaTypeEnum.VIDEO) {
                    getBinding().setSourceVideoPath(mediaBean.getMediaList().get(0));
                    mediaHelper.startCompressVideo(mediaBean.getMediaList());
                } else if (mediaBean.getMediaType() == MediaTypeEnum.IMAGE_AND_VIDEO) {
                    mediaHelper.startCompressMedia(mediaBean.getMediaList());
                }
            } else if (result instanceof MediaResult.Compress) {
                if (mediaBean.getMediaType() == MediaTypeEnum.IMAGE) {
                    getBinding().setCompressImagePath(mediaBean.getMediaList().get(0));
                } else if (mediaBean.getMediaType() == MediaTypeEnum.VIDEO) {
                    getBinding().setCompressVideoPath(mediaBean.getMediaList().get(0));
                } else if (mediaBean.getMediaType() == MediaTypeEnum.IMAGE_AND_VIDEO) {
                    mediaAddAdapter.addAll(AttachmentUtil.uriListToAttachmentList(mediaBean.getMediaList()));
                    mediaAddAdapter.notifyDataSetChanged();
                }
            }
        });
    }

    @Override
    public void mediaAdd(View view) {
        mediaHelper.openMediaDialog(view, OpenMediaDialog.CAMERA_SHOOT_ALBUM);
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void mediaClear(View view, int position) {
        mediaAddAdapter.getList().remove(position);
        mediaAddAdapter.notifyDataSetChanged();
    }
}
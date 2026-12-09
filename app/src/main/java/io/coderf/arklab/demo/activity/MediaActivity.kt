package io.coderf.arklab.demo.activity;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.google.gson.Gson;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.common.adapter.ImageAddAdapter;
import io.coderf.arklab.common.adapter.MediaAddAdapter;
import io.coderf.arklab.common.adapter.VideoAddAdapter;
import io.coderf.arklab.common.base.BaseActivity;
import io.coderf.arklab.common.enums.UploadStatusEnum;
import io.coderf.arklab.common.utils.common.AttachmentUtil;
import io.coderf.arklab.core.utils.DensityUtil;
import io.coderf.arklab.common.utils.log.LogUtil;
import io.coderf.arklab.common.widget.gallery.PreviewPhotoDialog;
import io.coderf.arklab.common.widget.recyclerview.FullyGridLayoutManager;
import io.coderf.arklab.common.widget.recyclerview.GridSpacingItemDecoration;
import io.coderf.arklab.demo.R;
import io.coderf.arklab.demo.bean.UseCase;
import io.coderf.arklab.demo.databinding.ActivityMediaBinding;
import io.coderf.arklab.demo.viewmodel.MediaViewModel;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.bean.MediaBean;
import io.coderf.arklab.media.bean.MediaResult;
import io.coderf.arklab.media.crop.CropShapeEnum;
import io.coderf.arklab.media.crop.ImageCropBuilder;
import io.coderf.arklab.media.crop.OnImageCropListener;
import io.coderf.arklab.media.dialog.OpenFileDialog;
import io.coderf.arklab.media.dialog.OpenImageDialog;
import io.coderf.arklab.media.dialog.OpenMediaDialog;
import io.coderf.arklab.media.dialog.OpenShootDialog;
import io.coderf.arklab.media.enums.MediaPickerTypeEnum;
import io.coderf.arklab.media.enums.MediaTypeEnum;
import io.coderf.arklab.media.listener.MediaListener;
import io.coderf.arklab.media.module.ActivityMediaHelper;
import io.coderf.arklab.media.utils.ExifUtil;

/**
 * MediaActivity 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@AndroidEntryPoint
public class MediaActivity extends BaseActivity<MediaViewModel, ActivityMediaBinding> implements ImageAddAdapter.ImageViewAddListener, ImageAddAdapter.ImageViewClearListener,
        VideoAddAdapter.VideoAddListener, VideoAddAdapter.VideoClearListener, MediaAddAdapter.MediaClearListener, MediaAddAdapter.MediaAddListener {

    private UseCase useCase;
    private ImageAddAdapter imageAddAdapter;
    private VideoAddAdapter videoAddAdapter;
    private MediaAddAdapter mediaAddAdapter;

    @Inject
    @ActivityMediaHelper
    MediaHelper mediaHelper;

    private final List<String> audioList = new ArrayList<>();
    private final List<String> fileList = new ArrayList<>();

    @Override
    protected int getLayoutId() {
        return R.layout.activity_media;
    }

    @Override
    public String setTitleBar() {
        return null;
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void initView(Bundle savedInstanceState) {
        binding.imageRecyclerView.setClipChildren(false);
        binding.videoRecyclerView.setClipChildren(false);
        binding.imageVideoRecyclerView.setClipChildren(false);
        //初始化一些媒体配置
        //新api实现最大可选数量比较鸡肋因此我直接判断选择完的回调方法，当然应该也可以通过重新PickMultipleVisualMedia去实现，没试过看源码应该是可以实现的
        mediaHelper.getMediaBuilder()
                .setImageMaxSelectedCount(5)
                .setVideoMaxSelectedCount(2)
                .setMediaMaxSelectedCount(6)
                .setChooseType(MediaPickerTypeEnum.PICK)
                .setWriteCaptureExifMetadata(true)
                .setWaterMark("仅测试使用")
                .setWaterMarkTextSize(DensityUtil.dp2px(this, 24))
                .setImageSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return imageAddAdapter.getList().size();
                    }
                })
                .setVideoSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return videoAddAdapter.getList().size();
                    }
                })

                .setAudioSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return audioList.size();
                    }
                })

                .setFileSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return fileList.size();
                    }
                })

                .setImageAndVideoSelectedListener(new MediaListener() {
                    @Override
                    public int onSelectedCount() {
                        return mediaAddAdapter.getList().size();
                    }
                })
                .setImageTargetSizeKb(200)
                .setImageSkipUnderKb(200);
        binding.buttonImage.setOnClickListener(v -> {
            try {
                if (binding.getSourceImagePath() == null) {
                    showToast("请先选择图片");
                    return;
                }
                InputStream inputStream = getContentResolver().openInputStream(binding.getSourceImagePath());
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                mediaHelper.startWaterMark(bitmap, 66);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
                showToast(e.getMessage());
            }
        });
        // 图片/视频选择与水印统一结果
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
                    if (mediaBean.getMediaList() != null && !mediaBean.getMediaList().isEmpty()) {
                        binding.setSourceImagePath(mediaBean.getMediaList().get(0));
                    }
                    Uri imageUri = mediaBean.getMediaList().get(0);
                    ExifUtil.ExifData exifData = ExifUtil.getExifData(this, imageUri);
                    LogUtil.logger(TAG, "拍照元数据：" + exifData);
                    binding.tvCaptureExif.setText("拍照元数据（" + imageUri + "）\n" + exifData.toDisplayString());
                    imageAddAdapter.getList().addAll(AttachmentUtil.uriListToAttachmentList(mediaBean.getMediaList()));
                    imageAddAdapter.notifyDataSetChanged();
                    percentage = 0;
                    handler.post(runnable);
                    binding.tvImage.setText("图片选择（" + imageAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getImageMaxSelectedCount() + "）");
                } else if (mediaBean.getMediaType() == MediaTypeEnum.VIDEO) {
                    videoAddAdapter.getList().addAll(AttachmentUtil.uriListToAttachmentList(mediaBean.getMediaList()));
                    videoAddAdapter.notifyDataSetChanged();
                    binding.tvVideo.setText("视频选择（" + videoAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getVideoMaxSelectedCount() + "）");
                } else if (mediaBean.getMediaType() == MediaTypeEnum.IMAGE_AND_VIDEO) {
                    mediaAddAdapter.getList().addAll(AttachmentUtil.uriListToAttachmentList(mediaBean.getMediaList()));
                    mediaAddAdapter.notifyDataSetChanged();
                    binding.tvImageVideo.setText("图片、视频混合选择（" + mediaAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getMediaMaxSelectedCount() + "）");
                } else if (mediaBean.getMediaType() == MediaTypeEnum.AUDIO) {
                    audioList.clear();
                    audioList.addAll(coverUriToString(mediaBean.getMediaList()));
                    binding.chooseAudioResult.setText("音频选择结果：" + new Gson().toJson(audioList));
                } else if (mediaBean.getMediaType() == MediaTypeEnum.FILE) {
                    fileList.clear();
                    fileList.addAll(coverUriToString(mediaBean.getMediaList()));
                    binding.chooseFileResult.setText("文件选择结果：" + new Gson().toJson(fileList));
                }
            } else if (result instanceof MediaResult.WaterMark) {
                binding.setWaterMarkImagePath(mediaBean.getMediaList().get(0));
            }
        });
        imageAddAdapter = new ImageAddAdapter(mediaHelper.getMediaBuilder().imageMaxSelectedCount);
        imageAddAdapter.setBgColor(Color.WHITE);
        binding.imageRecyclerView.addItemDecoration(new GridSpacingItemDecoration(DensityUtil.dp2px(this, 12)));
        imageAddAdapter.setImageViewAddListener(this);
        imageAddAdapter.setImageViewClearListener(this);
        binding.imageRecyclerView.setLayoutManager(new FullyGridLayoutManager(this, 4) {
            @Override
            public boolean canScrollVertically() {
                return false;
            }
        });
        binding.imageRecyclerView.setAdapter(imageAddAdapter);

        videoAddAdapter = new VideoAddAdapter(mediaHelper.getMediaBuilder().videoMaxSelectedCount);
        videoAddAdapter.setVideoAddListener(this);
        videoAddAdapter.setVideoClearListener(this);
        videoAddAdapter.setBgColor(Color.WHITE);
        binding.videoRecyclerView.addItemDecoration(new GridSpacingItemDecoration(DensityUtil.dp2px(this, 12)));
        binding.videoRecyclerView.setLayoutManager(new FullyGridLayoutManager(this, 4) {
            @Override
            public boolean canScrollVertically() {
                return false;
            }
        });
        binding.videoRecyclerView.setAdapter(videoAddAdapter);

        mediaAddAdapter = new MediaAddAdapter(mediaHelper.getMediaBuilder().mediaMaxSelectedCount);
        mediaAddAdapter.setMediaClearListener(this);
        mediaAddAdapter.setMediaAddListener(this);
        mediaAddAdapter.setBgColor(Color.WHITE);
        binding.imageVideoRecyclerView.addItemDecoration(new GridSpacingItemDecoration(DensityUtil.dp2px(this, 12)));
        binding.imageVideoRecyclerView.setLayoutManager(new FullyGridLayoutManager(this, 4) {
            @Override
            public boolean canScrollVertically() {
                return false;
            }
        });
        binding.imageVideoRecyclerView.setAdapter(mediaAddAdapter);

        binding.tvImage.setText("图片选择（" + imageAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getImageMaxSelectedCount() + "）");
        binding.tvVideo.setText("视频选择（" + videoAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getVideoMaxSelectedCount() + "）");
        binding.tvImageVideo.setText("图片、视频混合选择（" + mediaAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getMediaMaxSelectedCount() + "）");
        binding.chooseAudio.setOnClickListener(v -> mediaHelper.openFileDialog(v, null, OpenFileDialog.AUDIO));
        binding.chooseFile.setOnClickListener(v -> mediaHelper.openFileDialog(v, null, OpenFileDialog.FILE));
        binding.waterMarkImage.setOnClickListener(v -> {
            if (binding.getWaterMarkImagePath() == null) {
                return;
            }
            new PreviewPhotoDialog(MediaActivity.this)
                    .createUriImageInfo(binding.getWaterMarkImagePath())
                    .currentPosition(0)
                    .show();
        });
        binding.btnCropCircle.setOnClickListener(v -> startCropDemo(CropShapeEnum.CIRCLE));
        binding.btnCropSquare.setOnClickListener(v -> startCropDemo(CropShapeEnum.SQUARE));
        binding.btnCropRect.setOnClickListener(v -> startCropDemo(CropShapeEnum.RECTANGLE));
        binding.cropResultImage.setOnClickListener(v -> {
            if (binding.getCropResultImagePath() == null) {
                return;
            }
            new PreviewPhotoDialog(MediaActivity.this)
                    .createUriImageInfo(binding.getCropResultImagePath())
                    .currentPosition(0)
                    .show();
        });
    }

    /**
     * 演示图片裁剪：使用当前已选源图，按指定形状打开裁剪页。
     *
     * @param cropShape 裁剪框形状
     */
    private void startCropDemo(CropShapeEnum cropShape) {
        if (binding.getSourceImagePath() == null) {
            showToast("请先选择图片");
            return;
        }
        ImageCropBuilder builder = new ImageCropBuilder(this)
                .setSourceUri(binding.getSourceImagePath())
                .setCropShape(cropShape)
                // 裁剪框可缩放拖动，描边颜色可配
                .setCropFrameScalable(true)
                .setBorderColor(0xFFFFFFFF)
                .setDimColor(0x99000000)
                // 裁剪框距边缘留白，避免与系统返回手势冲突；初始框不铺满
                .setCropEdgeInsetDp(16f)
                .setInitialCropScale(0.7f)
                // 取消 / 确定按钮文案、颜色、字号、背景色均可配
                .setCancelText("取消")
                .setCancelTextColor(0xFFFFFFFF)
                .setCancelTextSizeSp(16f)
                .setCancelBackgroundColor(0x33FFFFFF)
                .setConfirmText("完成")
                .setConfirmTextColor(0xFFFFFFFF)
                .setConfirmTextSizeSp(16f)
                .setConfirmBackgroundColor(0xFF2D8CF0)
                .setCancelButtonSizeDp(0, 48)
                .setConfirmButtonSizeDp(0, 48)
                .setOnImageCropListener(new OnImageCropListener() {
                    @Override
                    public void onCropSuccess(@androidx.annotation.NonNull File outputFile,
                                              @androidx.annotation.NonNull Uri outputUri) {
                        binding.setCropResultImagePath(outputUri);
                        showToast("裁剪成功：" + outputFile.getAbsolutePath());
                        LogUtil.logger(TAG, "裁剪成功 path=" + outputFile.getAbsolutePath() + ", uri=" + outputUri);
                    }

                    @Override
                    public void onCropCancel() {
                        showToast("已取消裁剪");
                    }

                    @Override
                    public void onCropError(@androidx.annotation.Nullable String message,
                                            @androidx.annotation.Nullable Throwable throwable) {
                        showToast(message == null ? "裁剪失败" : message);
                        LogUtil.logger(TAG, "裁剪失败：" + message);
                    }
                });
        if (cropShape == CropShapeEnum.RECTANGLE) {
            // 长方形示例：自由裁剪（不锁宽高比）；若要固定比例可改用 setAspectRatio(16, 9)
            builder.setFreeCrop(true);
        }
        if (cropShape == CropShapeEnum.CIRCLE) {
            // 圆形示例：绿色描边 + 绿色确定按钮
            builder.setBorderColor(0xFF4CAF50)
                    .setConfirmBackgroundColor(0xFF4CAF50)
                    .setConfirmText("确认裁剪");
        }
        builder.builder().start(this);
    }

    private double percentage = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());

    public Runnable runnable = new Runnable() {
        @Override
        public void run() {
            if (percentage >= 100) {
                imageAddAdapter.updateUploadStatus(0, UploadStatusEnum.SUCCESS, "上传成功！");
                handler.removeCallbacks(runnable);
                return;
            }
            percentage++;
            imageAddAdapter.updateUploadStatus(0, UploadStatusEnum.UPLOADING, percentage + "%");
            handler.postDelayed(runnable, 300);
        }
    };

    private List<String> coverUriToString(List<Uri> uriList) {
        if (uriList == null) {
            return null;
        }
        List<String> resultList = new ArrayList<>();
        for (Uri uri : uriList) {
            resultList.add(uri.toString());
        }
        return resultList;
    }

    @Override
    public void initData(Bundle bundle) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            useCase = bundle.getParcelable("args", UseCase.class);
        } else {
            useCase = bundle.getParcelable("args");
        }
        toolbarBind.getToolbarConfig().setTitle(useCase.getName());
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void imgClear(View view, int position) {
        imageAddAdapter.getList().remove(position);
        imageAddAdapter.notifyDataSetChanged();
        binding.tvImage.setText("图片选择（" + imageAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getImageMaxSelectedCount() + "）");
    }

    @Override
    public void imgAdd(View view) {
        LogUtil.logger(TAG, "上传是否成功：" + imageAddAdapter.isUploadingSuccess());
        mediaHelper.openImageDialog(view, OpenImageDialog.CAMERA_ALBUM);
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void videoClear(View view, int position) {
        videoAddAdapter.getList().remove(position);
        videoAddAdapter.notifyDataSetChanged();
        binding.tvVideo.setText("视频选择（" + videoAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getVideoMaxSelectedCount() + "）");
    }

    @Override
    public void videoAdd(View view) {
        mediaHelper.openShootDialog(view, OpenShootDialog.CAMERA_ALBUM);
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
        binding.tvImageVideo.setText("图片、视频混合选择（" + mediaAddAdapter.getList().size() + "/" + mediaHelper.getMediaBuilder().getMediaMaxSelectedCount() + "）");
    }
}
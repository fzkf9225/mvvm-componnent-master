package io.coderf.arklab.demo.activity;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Base64;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LifecycleOwnerKt;

import com.google.zxing.Result;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.coderf.arklab.scan.CaptureActivity;
import io.coderf.arklab.common.base.BaseException;
import io.coderf.arklab.common.base.viewbinding.BaseVbActivity;
import io.coderf.arklab.scan.action.OnQrCodeRiskListener;
import io.coderf.arklab.scan.decode.QRCodeUtil;
import io.coderf.arklab.scan.model.QrCodeConfig;
import io.coderf.arklab.scan.scan.QrScanConfig;
import io.coderf.arklab.scan.scan.QrScanHelper;
import io.coderf.arklab.common.utils.download.DownloadClient;
import io.coderf.arklab.common.utils.download.core.config.DownloadConfig;
import io.coderf.arklab.common.utils.theme.ThemeAttrs;
import io.coderf.arklab.common.widget.dialog.MessageDialog;
import io.coderf.arklab.gallery.PreviewPhotoDialog;
import io.coderf.arklab.core.ui.state.ScreenUiState;
import io.coderf.arklab.demo.databinding.ActivityQrCodeBinding;
import io.coderf.arklab.demo.state.ScanQrCodeUiState;
import io.coderf.arklab.demo.viewmodel.ScanQrCodeViewModel;
import io.coderf.arklab.media.MediaHelper;
import io.coderf.arklab.media.bean.MediaBean;
import io.coderf.arklab.media.bean.MediaResult;
import io.coderf.arklab.media.dialog.OpenImageDialog;
import io.coderf.arklab.media.enums.MediaPickerTypeEnum;
import io.coderf.arklab.media.enums.MediaTypeEnum;
import io.coderf.arklab.media.module.ActivityMediaHelper;

/**
 * 二维码能力演示：实时扫码、生成单/双码、大图预览长按识码、相册/路径/Base64/URL 识别。
 * <p>扫码页统一使用 {@link CaptureActivity}（支持相册选图识码）。结果文案由 {@link ScanQrCodeUiState} 驱动 {@link #render(ScreenUiState)}。</p>
 *
 * @author fz
 * @version 1.6
 * @since 1.0
 * @updated 2026/12/25
 */
@AndroidEntryPoint
public class ScanQrCodeActivity extends BaseVbActivity<ScanQrCodeViewModel, ActivityQrCodeBinding> {

    private final ExecutorService decodeExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Inject
    @ActivityMediaHelper
    MediaHelper mediaHelper;

    private QrScanHelper qrScanHelper;
    private CallbackContext callbackContext;
    @Nullable
    private Bitmap previewBitmap;

    @Override
    public String setTitleBar() {
        return "二维码能力";
    }

    @Override
    public void initView(Bundle savedInstanceState) {
        callbackContext = new CallbackContext() {
            @Override
            public void success(String data) {
                getMViewModel().showInfo("识别成功\n" + data);
            }

            @Override
            public void error(String msg) {
                getMViewModel().showInfo(msg);
            }
        };

        // 与 MediaActivity 相同：注入 MediaHelper + PICK，选图后用 Uri 直接识码（勿 toString 再 parse）
        mediaHelper.getMediaBuilder()
                .setImageMaxSelectedCount(1)
                .setChooseType(MediaPickerTypeEnum.PICK);
        io.coderf.arklab.media.MediaUiStateBinder.bindResults(this, mediaHelper, result -> {
            if (result == null || result.isEmpty() || !(result instanceof MediaResult.Pick)) {
                return;
            }
            MediaBean mediaBean = result.getMediaBean();
            if (mediaBean.getMediaType() != MediaTypeEnum.IMAGE
                    || mediaBean.getMediaList() == null
                    || mediaBean.getMediaList().isEmpty()) {
                return;
            }
            identifyUri(mediaBean.getMediaList().get(0), callbackContext);
        });

        qrScanHelper = new QrScanHelper(this, new QrScanHelper.Callback() {
            @Override
            public void onSuccess(@NonNull String content) {
                getMViewModel().showInfo("扫码结果\n" + content);
            }

            @Override
            public void onCancel() {
                getMViewModel().showInfo("已取消扫码");
            }

            @Override
            public void onError(@NonNull String message) {
                getMViewModel().showInfo(message);
            }
        });
    }

    @Override
    public void initData(Bundle bundle) {
        binding.buttonScan.setOnClickListener(v -> {
            getMViewModel().showInfo("扫码页：多码冻帧点选；http(s)/文本在页内处理。");
            qrScanHelper.setOnQrCodeRiskListener(null);
            qrScanHelper.launch(
                    QrScanConfig.defaults()
                            .setMultiCodePickEnabled(true)
                            .setHandleResultInPage(true)
            );
        });
        binding.buttonCustomScan.setOnClickListener(v -> {
            getMViewModel().showInfo(
                    "自定义样式 + 黑名单 example.com / 白名单 baidu.com；页内风险拦截。");
            qrScanHelper.setOnQrCodeRiskListener(hit -> {
                new MessageDialog(this)
                        .setMessageType("扫码风险")
                        .setMessage("业务接管风险链接：\n" + hit.getRawValue())
                        .setPositiveText("知道了")
                        .builder()
                        .show();
                getMViewModel().showInfo("扫码风险已接管\n" + hit.getRawValue());
                return true;
            });
            qrScanHelper.launch(
                    QrScanConfig.defaults()
                            .setScanColor(ThemeAttrs.error(this))
                            .setShowFlashLight(false)
                            .setShowGallery(true)
                            .setMultiCodePickEnabled(true)
                            .setHandleResultInPage(true)
                            .setQrCodeConfig(QrCodeConfig.ofHostLists(
                                    true,
                                    Collections.singleton("example.com"),
                                    true,
                                    Collections.singleton("baidu.com")
                            ))
            );
        });
        binding.createQrCode.setOnClickListener(v -> {
            String content = textOf(binding.editCreateQrcode);
            if (TextUtils.isEmpty(content)) {
                content = "https://www.baidu.com";
            }
            createSingleQr(content);
        });
        binding.createMultiQrCode.setOnClickListener(v -> {
            String content = textOf(binding.editCreateQrcode);
            if (TextUtils.isEmpty(content)) {
                content = "https://www.baidu.com";
            }
            createMultiQr(content, "https://chat.deepseek.com/");
        });
        binding.buttonPreviewRecognize.setOnClickListener(v -> openPreviewRecognize(false));
        binding.buttonPreviewConfirm.setOnClickListener(v -> openPreviewRecognize(true));
        binding.buttonPreviewRisk.setOnClickListener(v -> openRiskPreview(false));
        binding.buttonPreviewRiskCustom.setOnClickListener(v -> openRiskPreview(true));
        binding.buttonUri.setOnClickListener(v ->
                mediaHelper.openImageDialog(v, OpenImageDialog.ALBUM));
        binding.buttonBase64.setOnClickListener(v ->
                identifyBase64(textOf(binding.editBase64), callbackContext));
        binding.buttonUrl.setOnClickListener(v ->
                identifyUrl(textOf(binding.editUrl), callbackContext));
        binding.buttonString.setOnClickListener(v -> {
            String path = textOf(binding.editLocalPath);
            if (TextUtils.isEmpty(path)) {
                showToast("请输入本地图片绝对路径");
                return;
            }
            identifyLocalString(path, callbackContext);
        });

        // 默认生成一张单码，方便直接预览
        createSingleQr("https://www.baidu.com");
    }

    private void createSingleQr(@NonNull String content) {
        Bitmap bitmap = QRCodeUtil.createQRCodeBitmap(
                content,
                ThemeAttrs.primary(this)
        );
        if (bitmap == null) {
            showToast("生成二维码失败");
            return;
        }
        setPreviewBitmap(bitmap);
        getMViewModel().showInfo("已生成单码，点击下方「大图预览」后长按图片识别。");
    }

    private boolean createMultiQr(@NonNull String leftContent, @NonNull String rightContent) {
        int accent = ThemeAttrs.primary(this);
        Bitmap left = QRCodeUtil.createQRCodeBitmap(leftContent, accent);
        Bitmap right = QRCodeUtil.createQRCodeBitmap(rightContent, Color.parseColor("#FF2E7D32"));
        if (left == null || right == null) {
            showToast("生成双码失败");
            return false;
        }
        int gap = 96;
        int sidePad = 40;
        int topPad = 40;
        int width = sidePad * 2 + left.getWidth() + gap + right.getWidth();
        int height = topPad * 2 + Math.max(left.getHeight(), right.getHeight());
        Bitmap composed = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(composed);
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(left, sidePad, topPad, null);
        canvas.drawBitmap(right, sidePad + left.getWidth() + gap, topPad, null);
        setPreviewBitmap(composed);
        getMViewModel().showInfo("已生成双码图。大图预览长按 → 识别图中二维码 → 点击圆点选择。");
        return true;
    }

    private void setPreviewBitmap(@NonNull Bitmap bitmap) {
        previewBitmap = bitmap;
        binding.imageQrCode.setImageBitmap(bitmap);
    }

    /**
     * @param confirmBeforeOpen true 时 http(s) 先弹出确认框，确定后才打开内置网页
     */
    private void openPreviewRecognize(boolean confirmBeforeOpen) {
        QrCodeConfig config = confirmBeforeOpen
                ? new QrCodeConfig(
                true,
                true,
                true,
                QrCodeConfig.HttpOpenMode.INTERNAL_WEBVIEW,
                null,
                QrCodeConfig.MultiCodePickMode.MARKER)
                : QrCodeConfig.defaults();
        if (confirmBeforeOpen) {
            getMViewModel().showInfo("已开启打开前确认。长按识别后，http(s) 会先弹出链接确认框，点确定才打开。");
        }
        showPreview(config);
    }

    /**
     * 左码 www.baidu.com 命中白名单，直接打开；右码 risk.example.com 命中黑名单。
     *
     * @param customRisk true 时右码由业务弹框接管，false 使用默认风险说明
     */
    private void openRiskPreview(boolean customRisk) {
        if (!createMultiQr("https://www.baidu.com", "https://risk.example.com/phish")) {
            return;
        }
        getMViewModel().showInfo(customRisk
                ? "已开启自定义风险处理。左码仍直接打开，右码由业务弹框接管。"
                : "已开启黑名单 example.com、白名单 baidu.com。\n左码直接打开，右码弹出风险提示并阻止打开。");
        OnQrCodeRiskListener riskListener = customRisk ? hit -> {
            new MessageDialog(this)
                    .setMessageType("业务拦截")
                    .setMessage("已由业务接管该风险链接，未使用默认风险弹框。\n" + hit.getRawValue())
                    .setPositiveText("知道了")
                    .builder()
                    .show();
            getMViewModel().showInfo("自定义风险处理\n" + hit.getRawValue());
            return true;
        } : null;
        showPreview(QrCodeConfig.ofHostLists(
                true,
                Collections.singleton("example.com"),
                true,
                Collections.singleton("baidu.com")
        ), riskListener);
    }

    private void showPreview(@NonNull QrCodeConfig config) {
        showPreview(config, null);
    }

    private void showPreview(@NonNull QrCodeConfig config,
                             @Nullable OnQrCodeRiskListener riskListener) {
        if (previewBitmap == null) {
            showToast("请先生成二维码");
            return;
        }
        // 每次新文件名，避免同路径被 Glide 缓存成上一张（单码/双码切换）
        File cacheFile = new File(getCacheDir(), "preview_qr_demo_" + System.currentTimeMillis() + ".png");
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(cacheFile)) {
            if (!previewBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                showToast("准备预览失败");
                return;
            }
            fos.flush();
        } catch (IOException e) {
            showToast("准备预览失败");
            return;
        }
        new PreviewPhotoDialog(this)
                .createImageInfo(cacheFile.getAbsolutePath())
                .setCanSaveImage(true)
                .setQrCodeConfig(config)
                .setOnQrCodeRiskListener(riskListener)
                .setOnQrCodeActionListener(hit -> {
                    getMViewModel().showInfo("预览识码结果\n" + hit.getRawValue());
                    // false：不拦截，继续走默认处理（确认框 / 纯文本展示）
                    return false;
                })
                .show();
    }

    @Nullable
    private static String textOf(@Nullable android.widget.EditText editText) {
        if (editText == null || editText.getText() == null) {
            return "";
        }
        return editText.getText().toString().trim();
    }

    private void identifyUri(@Nullable Uri imageUri, CallbackContext callbackContext) {
        if (imageUri == null || Uri.EMPTY.equals(imageUri)) {
            callbackContext.error("识别失败：地址为空");
            return;
        }
        getMViewModel().showInfo("识别中…");
        decodeExecutor.execute(() -> {
            try {
                Bitmap bitmap = QRCodeUtil.decodeUri(this, imageUri);
                postDecodeResult(bitmap, callbackContext);
            } catch (OutOfMemoryError oom) {
                oom.printStackTrace();
                mainHandler.post(() -> callbackContext.error("识别失败: 图片过大"));
            } catch (Exception e) {
                e.printStackTrace();
                mainHandler.post(() -> callbackContext.error("识别失败: " + e.getMessage()));
            }
        });
    }

    private void identifyLocalString(String imagePath, CallbackContext callbackContext) {
        if (TextUtils.isEmpty(imagePath)) {
            callbackContext.error("识别失败：路径为空");
            return;
        }
        File imageFile = new File(imagePath);
        if (!imageFile.exists()) {
            callbackContext.error("图片不存在: " + imagePath);
            return;
        }
        getMViewModel().showInfo("识别中…");
        decodeExecutor.execute(() -> {
            try {
                Bitmap bitmap = QRCodeUtil.decodeFile(
                        imageFile.getAbsolutePath(),
                        QRCodeUtil.DEFAULT_DECODE_MAX_SIDE
                );
                postDecodeResult(bitmap, callbackContext);
            } catch (OutOfMemoryError oom) {
                oom.printStackTrace();
                mainHandler.post(() -> callbackContext.error("识别失败: 图片过大"));
            } catch (Exception e) {
                e.printStackTrace();
                mainHandler.post(() -> callbackContext.error("识别失败: " + e.getMessage()));
            }
        });
    }

    private void identifyBase64(String image, CallbackContext callbackContext) {
        if (TextUtils.isEmpty(image)) {
            callbackContext.error("识别失败：Base64 为空");
            return;
        }
        getMViewModel().showInfo("识别中…");
        decodeExecutor.execute(() -> {
            try {
                byte[] decodedBytes = Base64.decode(image, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                postDecodeResult(bitmap, callbackContext);
            } catch (OutOfMemoryError oom) {
                oom.printStackTrace();
                mainHandler.post(() -> callbackContext.error("识别失败: 图片过大"));
            } catch (Exception e) {
                e.printStackTrace();
                mainHandler.post(() -> callbackContext.error("识别失败: " + e.getMessage()));
            }
        });
    }

    private void identifyUrl(String imageUrl, CallbackContext callbackContext) {
        if (TextUtils.isEmpty(imageUrl)) {
            callbackContext.error("识别失败：URL 为空");
            return;
        }
        getMViewModel().showInfo("识别中…");
        DownloadClient.downloadAsync(
                new DownloadConfig.Builder(this, imageUrl.trim()).build(),
                LifecycleOwnerKt.getLifecycleScope(this),
                new DownloadClient.DownloadCallback() {
                    @Override
                    public void onSuccess(File file) {
                        decodeExecutor.execute(() -> {
                            try {
                                Bitmap bitmap = QRCodeUtil.decodeFile(
                                        file.getAbsolutePath(),
                                        QRCodeUtil.DEFAULT_DECODE_MAX_SIDE
                                );
                                postDecodeResult(bitmap, callbackContext);
                            } catch (OutOfMemoryError oom) {
                                mainHandler.post(() -> callbackContext.error("识别失败：图片过大"));
                            } catch (Exception e) {
                                mainHandler.post(() -> callbackContext.error("识别失败: " + e.getMessage()));
                            }
                        });
                    }

                    @Override
                    public void onError(Throwable throwable) {
                        if (throwable instanceof BaseException baseException) {
                            callbackContext.error("识别失败: " + baseException.getErrorMsg());
                        } else {
                            callbackContext.error("识别失败: " + throwable.getMessage());
                        }
                    }
                }
        );
    }

    private void postDecodeResult(@Nullable Bitmap bitmap, CallbackContext callbackContext) {
        try {
            if (bitmap == null) {
                mainHandler.post(() -> callbackContext.error("未识别二维码：无法解码图片"));
                return;
            }
            List<Result> results = QRCodeUtil.getAllRawResults(bitmap);
            if (results.isEmpty()) {
                mainHandler.post(() -> {
                    Toast.makeText(this, "未识别二维码", Toast.LENGTH_SHORT).show();
                    callbackContext.error("未识别二维码");
                });
                return;
            }
            if (results.size() == 1) {
                String text = results.get(0).getText();
                mainHandler.post(() -> callbackContext.success(text));
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < results.size(); i++) {
                if (i > 0) {
                    sb.append('\n');
                }
                sb.append(i + 1).append(". ").append(results.get(i).getText());
            }
            String multi = sb.toString();
            mainHandler.post(() -> callbackContext.success(multi));
        } catch (OutOfMemoryError oom) {
            oom.printStackTrace();
            mainHandler.post(() -> callbackContext.error("识别失败: 图片过大"));
        } catch (Exception e) {
            e.printStackTrace();
            mainHandler.post(() -> callbackContext.error("识别失败: " + e.getMessage()));
        }
    }

    @Override
    protected void render(ScreenUiState state) {
        if (!(state instanceof ScanQrCodeUiState scanState)) {
            return;
        }
        binding.tvScanInfo.setText(scanState.getInfoText());
    }

    @Override
    protected void onDestroy() {
        decodeExecutor.shutdownNow();
        super.onDestroy();
    }

    private interface CallbackContext {
        void success(String data);

        void error(String msg);
    }
}

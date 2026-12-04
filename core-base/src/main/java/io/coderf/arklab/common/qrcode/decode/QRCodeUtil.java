package io.coderf.arklab.common.qrcode.decode;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.ResultPoint;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.CharacterSetECI;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.multi.GenericMultipleBarcodeReader;
import com.google.zxing.multi.qrcode.QRCodeMultiReader;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Hashtable;
import java.util.List;
import java.util.Objects;
import java.util.Vector;


/**
 * 二维码生成与图片识码。
 * <p>
 * 生成走 ZXing {@link QRCodeWriter}；识码优先 {@link QRCodeMultiReader}，
 * 并按左右、上下分区补扫，避免并排多码只解出第一个。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2023/11/9 13:35
 * @updated 2026/12/4 14:55
 */
public class QRCodeUtil {

    private static final String TAG = "QRCodeUtil";

    /** 商品条码：UPC / EAN / RSS */
    private static final Collection<BarcodeFormat> PRODUCT_FORMATS;
    /** 一维码，含 {@link #PRODUCT_FORMATS} */
    private static final Collection<BarcodeFormat> ONE_D_FORMATS;
    /** 二维码 */
    private static final Collection<BarcodeFormat> QR_CODE_FORMATS = EnumSet
            .of(BarcodeFormat.QR_CODE);
    /** Data Matrix */
    private static final Collection<BarcodeFormat> DATA_MATRIX_FORMATS = EnumSet
            .of(BarcodeFormat.DATA_MATRIX);

    static {
        PRODUCT_FORMATS = EnumSet.of(BarcodeFormat.UPC_A, BarcodeFormat.UPC_E,
                BarcodeFormat.EAN_13, BarcodeFormat.EAN_8,
                BarcodeFormat.RSS_14, BarcodeFormat.RSS_EXPANDED);
        ONE_D_FORMATS = EnumSet.of(BarcodeFormat.CODE_39,
                BarcodeFormat.CODE_93, BarcodeFormat.CODE_128,
                BarcodeFormat.ITF, BarcodeFormat.CODABAR);
        ONE_D_FORMATS.addAll(PRODUCT_FORMATS);
    }

    /**
     * 生成 400×400 的二维码。
     *
     * @param content 编码内容
     * @return 失败时为 null
     */
    public static Bitmap createQrCode(String content) {
        BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
        try {
            return barcodeEncoder.encodeBitmap(content, BarcodeFormat.QR_CODE, 400, 400);
        } catch (WriterException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 按指定尺寸生成二维码。
     *
     * @param content 编码内容
     * @param width   宽度，单位 px
     * @param height  高度，单位 px
     * @return 失败时为 null
     */
    public static Bitmap createQrCode(String content, int width, int height) {
        BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
        try {
            return barcodeEncoder.encodeBitmap(content, BarcodeFormat.QR_CODE, width, height);
        } catch (WriterException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 生成 400×400 黑白二维码，无 logo。
     *
     * @param content 编码内容
     */
    public static Bitmap createQRCodeBitmap(String content) {
        return createQRCodeBitmap(content, 400, 400, null, null, null, 0xff000000, 0xffffffff, null, 0.2f);
    }

    /**
     * @param content    编码内容
     * @param colorBlack 深色模块颜色，背景仍为白
     */
    public static Bitmap createQRCodeBitmap(String content, @ColorInt int colorBlack) {
        return createQRCodeBitmap(content, 400, 400, null, null, null, colorBlack, 0xffffffff, null, 0.2f);
    }

    /**
     * @param content    编码内容
     * @param colorBlack 深色模块颜色
     * @param colorWhite 浅色背景颜色
     */
    public static Bitmap createQRCodeBitmap(String content, @ColorInt int colorBlack, @ColorInt int colorWhite) {
        return createQRCodeBitmap(content, 400, 400, null, null, null, colorBlack, colorWhite, null, 0.2f);
    }

    /**
     * @param content    编码内容
     * @param margin     静区边距，整数字符串；null 时由实现决定
     * @param colorBlack 深色模块颜色
     * @param colorWhite 浅色背景颜色
     */
    public static Bitmap createQRCodeBitmap(String content, String margin, @ColorInt int colorBlack, @ColorInt int colorWhite) {
        return createQRCodeBitmap(content, 400, 400, null, null, margin, colorBlack, colorWhite, null, 0.2f);
    }


    /**
     * @param width      宽度，单位 px
     * @param height     高度，单位 px
     * @param margin     静区边距
     * @param colorBlack 深色模块颜色
     * @param colorWhite 浅色背景颜色
     */
    public static Bitmap createQRCodeBitmap(String content, int width, int height, String margin, @ColorInt int colorBlack, @ColorInt int colorWhite) {
        return createQRCodeBitmap(content, width, height, null, null, margin, colorBlack, colorWhite, null, 0.2f);
    }

    /**
     * @param logoBitmap  中心 logo，可为 null
     * @param logoPercent logo 相对二维码的边长占比，超出 [0,1] 时按 0.2
     */
    public static Bitmap createQRCodeBitmap(String content, Bitmap logoBitmap, float logoPercent) {
        return createQRCodeBitmap(content, 400, 400, null, null, null, 0xff000000, 0xffffffff, logoBitmap, logoPercent);
    }

    /**
     * @param colorBlack  深色模块颜色
     * @param colorWhite  浅色背景颜色
     * @param logoBitmap  中心 logo
     * @param logoPercent logo 占比
     */
    public static Bitmap createQRCodeBitmap(String content, @ColorInt int colorBlack, @ColorInt int colorWhite, Bitmap logoBitmap, float logoPercent) {
        return createQRCodeBitmap(content, 400, 400, null, null, null, colorBlack, colorWhite, logoBitmap, logoPercent);
    }

    /**
     * @param colorBlack  深色模块颜色，背景为白
     * @param logoBitmap  中心 logo
     * @param logoPercent logo 占比
     */
    public static Bitmap createQRCodeBitmap(String content, @ColorInt int colorBlack,  Bitmap logoBitmap, float logoPercent) {
        return createQRCodeBitmap(content, 400, 400, null, null, null, colorBlack, 0xffffffff, logoBitmap, logoPercent);
    }

    /**
     * @param margin      静区边距
     * @param logoBitmap  中心 logo
     * @param logoPercent logo 占比
     */
    public static Bitmap createQRCodeBitmap(String content, String margin, @ColorInt int colorBlack, @ColorInt int colorWhite, Bitmap logoBitmap, float logoPercent) {
        return createQRCodeBitmap(content, 400, 400, null, null, margin, colorBlack, colorWhite, logoBitmap, logoPercent);
    }

    /**
     * @param width       宽度，单位 px
     * @param height      高度，单位 px
     * @param margin      静区边距
     * @param logoBitmap  中心 logo
     * @param logoPercent logo 占比
     */
    public static Bitmap createQRCodeBitmap(String content, int width, int height, String margin, @ColorInt int colorBlack, @ColorInt int colorWhite, Bitmap logoBitmap, float logoPercent) {
        return createQRCodeBitmap(content, width, height, null, null, margin, colorBlack, colorWhite, logoBitmap, logoPercent);
    }

    /**
     * 创建二维码位图 (支持自定义配置和自定义样式)
     *
     * @param content         字符串内容
     * @param width           位图宽度,要求>=0(单位:px)
     * @param height          位图高度,要求>=0(单位:px)
     * @param characterSet    字符集/字符转码格式 (支持格式:{@link CharacterSetECI })。传null时,zxing源码默认使用 "ISO-8859-1"
     * @param errorCorrection 容错级别 (支持级别:{@link ErrorCorrectionLevel })。传null时,zxing源码默认使用 "L"
     * @param margin          空白边距 (可修改,要求:整型且>=0), 传null时,zxing源码默认使用"4"。
     * @param colorBlack      黑色色块的自定义颜色值
     * @param colorWhite      白色色块的自定义颜色值
     * @param logoBitmap      logo小图片
     * @param logoPercent     logo小图片在二维码图片中的占比大小,范围[0F,1F],超出范围->默认使用0.2F。
     * @return
     */
    public static Bitmap createQRCodeBitmap(String content, int width, int height, EncodeHintType characterSet, EncodeHintType errorCorrection, String margin, @ColorInt int colorBlack, @ColorInt int colorWhite, Bitmap logoBitmap, float logoPercent) {
        /* 1.参数合法性判断  */
        if (width < 0 || height < 0) {
            // 宽和高都需要>=0
            return null;
        }
        try {
            /* 2.设置二维码相关配置,生成BitMatrix(位矩阵)对象  */
            Hashtable<EncodeHintType, Object> hints = new Hashtable<>();
            // 字符转码格式设置
            hints.put(EncodeHintType.CHARACTER_SET, Objects.requireNonNullElse(characterSet, CharacterSetECI.UTF8));
            // 容错级别设置
            hints.put(EncodeHintType.ERROR_CORRECTION, Objects.requireNonNullElse(errorCorrection, ErrorCorrectionLevel.H));
            // 空白边距设置
            hints.put(EncodeHintType.MARGIN, !TextUtils.isEmpty(margin) ? margin : Integer.valueOf(0));
            BitMatrix bitMatrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, width, height, hints);
            /*3.创建像素数组,并根据BitMatrix(位矩阵)对象为数组元素赋颜色值  */
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (bitMatrix.get(x, y)) {
                        pixels[y * width + x] = colorBlack;
                        // 黑色色块像素设置
                    } else {
                        pixels[y * width + x] = colorWhite;
                        // 白色色块像素设置
                    }
                }
            }
            /* 4.创建Bitmap对象,根据像素数组设置Bitmap每个像素点的颜色值,之后返回Bitmap对象  */
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            /* 5.为二维码添加logo小图标 */
            if (logoBitmap != null) {
                return addLogo(bitmap, logoBitmap, logoPercent);
            }
            return bitmap;
        } catch (WriterException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 把 logo 画到二维码中心。
     *
     * @param srcBitmap   已生成的二维码
     * @param logoBitmap  logo
     * @param logoPercent 边长占比，超出 [0,1] 时按 0.2
     * @return 合成图；任一图为空时返回 null
     */
    private static Bitmap addLogo(Bitmap srcBitmap, Bitmap logoBitmap, float logoPercent) {
        /* 1.参数合法性判断  */
        if (srcBitmap == null || logoBitmap == null) {
            return null;
        }
        float percent = logoPercent;
        if (logoPercent < 0F || logoPercent > 1F) {
            percent = 0.2F;
        }
        /* 2. 获取原图片和Logo图片各自的宽、高值 */
        int srcWidth = srcBitmap.getWidth();
        int srcHeight = srcBitmap.getHeight();
        int logoWidth = logoBitmap.getWidth();
        int logoHeight = logoBitmap.getHeight();
        /* 3. 计算画布缩放的宽高比 */
        float scaleWidth = srcWidth * percent / logoWidth;
        float scaleHeight = srcHeight * percent / logoHeight;
        /* 4. 使用Canvas绘制,合成图片 */
        Bitmap bitmap = Bitmap.createBitmap(srcWidth, srcHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawBitmap(srcBitmap, 0f, 0f, null);
        canvas.scale(scaleWidth, scaleHeight, (srcWidth / 2f), (srcHeight / 2f));
        canvas.drawBitmap(logoBitmap, srcWidth * 1f / 2 - (float) logoWidth / 2, srcHeight * 1f / 2 - (float) logoHeight / 2, null);
        return bitmap;
    }

    /** 相册/文件识码默认最长边，避免大图 OOM */
    public static final int DEFAULT_DECODE_MAX_SIDE = 2048;

    /**
     * 按最长边采样解码 Uri，适合相册选图识码。
     */
    @Nullable
    public static Bitmap decodeUri(@NonNull Context context, @NonNull Uri uri) {
        return decodeUri(context, uri, DEFAULT_DECODE_MAX_SIDE);
    }

    /**
     * 按最长边采样解码 Uri。
     *
     * @param maxSide 最长边像素上限；&lt;=0 时不采样
     */
    @Nullable
    public static Bitmap decodeUri(@NonNull Context context, @NonNull Uri uri, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                BitmapFactory.decodeStream(in, null, bounds);
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                return BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (OutOfMemoryError oom) {
            Log.e(TAG, "decodeUri OOM: " + uri, oom);
            return null;
        } catch (Exception e) {
            Log.e(TAG, "decodeUri failed: " + uri, e);
            return null;
        }
    }

    /**
     * 按最长边采样解码本地文件。
     */
    @Nullable
    public static Bitmap decodeFile(@Nullable String path, int maxSide) {
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(path, opts);
        } catch (OutOfMemoryError oom) {
            Log.e(TAG, "decodeFile OOM: " + path, oom);
            return null;
        } catch (Exception e) {
            Log.e(TAG, "decodeFile failed: " + path, e);
            return null;
        }
    }

    static int calculateInSampleSize(int width, int height, int maxSide) {
        if (maxSide <= 0 || width <= 0 || height <= 0) {
            return 1;
        }
        int inSampleSize = 1;
        int longest = Math.max(width, height);
        while (longest / inSampleSize > maxSide) {
            inSampleSize <<= 1;
        }
        return Math.max(inSampleSize, 1);
    }

    /**
     * 获取解码结果（单码；多码请用 {@link #getAllRawResults(Bitmap)}）。
     *
     * @param bitmap 待识别位图
     * @return 首个结果，失败为 null
     */
    public static Result getRawResult(Bitmap bitmap) {
        List<Result> all = getAllRawResults(bitmap);
        return all.isEmpty() ? null : all.get(0);
    }

    /**
     * 识别图中全部条码 / 二维码。
     * <p>
     * 先用 {@link QRCodeMultiReader} 扫整图，再左右（及上下）分区补扫。
     * {@link com.google.zxing.multi.GenericMultipleBarcodeReader} 经常只返回第一个码，
     * 因此只在二维码路径没有结果时作回落。
     *
     * @param bitmap 待识别位图；HARDWARE 配置会先拷成软件位图
     * @return 去重后的结果，无码时为空列表
     */
    @NonNull
    public static List<Result> getAllRawResults(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled() || bitmap.getWidth() <= 0 || bitmap.getHeight() <= 0) {
            return Collections.emptyList();
        }
        Bitmap readable = bitmap;
        boolean recycleReadable = false;
        if (bitmap.getConfig() == Bitmap.Config.HARDWARE) {
            Bitmap copy = bitmap.copy(Bitmap.Config.ARGB_8888, false);
            if (copy != null) {
                readable = copy;
                recycleReadable = true;
            }
        }
        try {
            Hashtable<DecodeHintType, Object> hints = decodeHints();
            List<Result> found = new ArrayList<>();
            collectQrCodes(readable, 0, 0, hints, found);
            scanSplitRegions(readable, hints, found);
            if (found.isEmpty()) {
                collectGeneric(readable, hints, found);
            }
            return found;
        } catch (OutOfMemoryError oom) {
            Log.e(TAG, "getAllRawResults OOM", oom);
            return Collections.emptyList();
        } finally {
            if (recycleReadable && !readable.isRecycled()) {
                readable.recycle();
            }
        }
    }

    /**
     * 识码参数：一维码、二维码、Data Matrix，UTF-8，并开启 TRY_HARDER。
     */
    @NonNull
    private static Hashtable<DecodeHintType, Object> decodeHints() {
        Hashtable<DecodeHintType, Object> hints = new Hashtable<>(4);
        Vector<BarcodeFormat> decodeFormats = new Vector<>();
        decodeFormats.addAll(ONE_D_FORMATS);
        decodeFormats.addAll(QR_CODE_FORMATS);
        decodeFormats.addAll(DATA_MATRIX_FORMATS);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, decodeFormats);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF8");
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        return hints;
    }

    /**
     * 左右、上下各切一刀并带重叠再扫一遍。
     * <p>
     * 边长不足 200px 的方向不切，避免小图被裁得无法解码。重叠约 1/8 边长，防止码正好压在切线上。
     *
     * @param bitmap 原图
     * @param hints  {@link #decodeHints()}
     * @param found  已收集结果，方法内追加
     */
    private static void scanSplitRegions(Bitmap bitmap,
                                         Hashtable<DecodeHintType, Object> hints,
                                         List<Result> found) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width >= 200) {
            int mid = width / 2;
            int overlap = Math.max(32, width / 8);
            int leftWidth = Math.min(width, mid + overlap);
            scanCrop(bitmap, 0, 0, leftWidth, height, hints, found);
            int right = Math.max(0, mid - overlap);
            scanCrop(bitmap, right, 0, width - right, height, hints, found);
        }
        if (height >= 200 && height > width / 2) {
            int mid = height / 2;
            int overlap = Math.max(32, height / 8);
            int topHeight = Math.min(height, mid + overlap);
            scanCrop(bitmap, 0, 0, width, topHeight, hints, found);
            int bottom = Math.max(0, mid - overlap);
            scanCrop(bitmap, 0, bottom, width, height - bottom, hints, found);
        }
    }

    /**
     * 裁出一块再识码，定位点会平移回原图坐标。
     *
     * @param x      裁剪左上角 x
     * @param y      裁剪左上角 y
     * @param width  裁剪宽
     * @param height 裁剪高；宽或高小于 48px 时跳过
     */
    private static void scanCrop(Bitmap bitmap, int x, int y, int width, int height,
                                 Hashtable<DecodeHintType, Object> hints, List<Result> found) {
        if (width < 48 || height < 48) {
            return;
        }
        if (x == 0 && y == 0 && width == bitmap.getWidth() && height == bitmap.getHeight()) {
            collectQrCodes(bitmap, 0, 0, hints, found);
            return;
        }
        Bitmap crop = null;
        try {
            crop = Bitmap.createBitmap(bitmap, x, y, width, height);
            collectQrCodes(crop, x, y, hints, found);
        } catch (Exception e) {
            Log.d("QRCodeUtil", "分区识码失败: " + e);
        } finally {
            if (crop != null && crop != bitmap && !crop.isRecycled()) {
                crop.recycle();
            }
        }
    }

    /**
     * 用 {@link QRCodeMultiReader} 解当前图中的二维码。
     *
     * @param dx    结果点相对原图的水平偏移
     * @param dy    结果点相对原图的垂直偏移
     * @param found 追加去重后的结果
     */
    private static void collectQrCodes(Bitmap bitmap, int dx, int dy,
                                       Hashtable<DecodeHintType, Object> hints, List<Result> found) {
        try {
            Result[] results = new QRCodeMultiReader().decodeMultiple(
                    new BinaryBitmap(new HybridBinarizer(new BitmapLuminanceSource(bitmap))),
                    hints);
            if (results == null) {
                return;
            }
            for (Result result : results) {
                addUnique(found, translate(result, dx, dy));
            }
        } catch (NotFoundException ignored) {
            // 该区域没有码
        } catch (Exception e) {
            Log.d("QRCodeUtil", "QR 多码识别异常: " + e);
        }
    }

    /**
     * 二维码多码都没解出时的回落：先通用多码，失败再解单码。
     * 用于条形码等 {@link QRCodeMultiReader} 不覆盖的格式。
     */
    private static void collectGeneric(Bitmap bitmap,
                                       Hashtable<DecodeHintType, Object> hints,
                                       List<Result> found) {
        MultiFormatReader reader = new MultiFormatReader();
        reader.setHints(hints);
        try {
            Result[] results = new GenericMultipleBarcodeReader(reader).decodeMultiple(
                    new BinaryBitmap(new HybridBinarizer(new BitmapLuminanceSource(bitmap))),
                    hints);
            if (results == null) {
                return;
            }
            for (Result result : results) {
                addUnique(found, result);
            }
        } catch (NotFoundException ignored) {
            try {
                reader.reset();
                reader.setHints(hints);
                Result one = reader.decodeWithState(new BinaryBitmap(
                        new HybridBinarizer(new BitmapLuminanceSource(bitmap))));
                addUnique(found, one);
            } catch (Exception e) {
                Log.d("QRCodeUtil", "单码回落失败: " + e);
            }
        } catch (Exception e) {
            Log.d("QRCodeUtil", "通用多码识别异常: " + e);
        }
    }

    /**
     * 追加一条结果。相同文本且中心距离小于 64px 视为分区重叠扫到的重复项，丢弃。
     * 相同文本但距离更远则保留，对应图里两枚内容一样的码。
     */
    private static void addUnique(List<Result> found, Result candidate) {
        if (candidate == null || TextUtils.isEmpty(candidate.getText())) {
            return;
        }
        float cx = centerX(candidate);
        float cy = centerY(candidate);
        for (Result existing : found) {
            if (!candidate.getText().equals(existing.getText())) {
                continue;
            }
            float ex = centerX(existing);
            float ey = centerY(existing);
            float dx = cx - ex;
            float dy = cy - ey;
            // 同一内容且中心很近：分区重叠扫到的重复结果
            if (Float.isNaN(cx) || Float.isNaN(ex) || dx * dx + dy * dy < 64f * 64f) {
                return;
            }
        }
        found.add(candidate);
    }

    /**
     * 把识别点从裁剪图坐标平移回原图。偏移为 0 时返回原对象。
     *
     * @param dx 水平偏移
     * @param dy 垂直偏移
     */
    @Nullable
    private static Result translate(Result src, int dx, int dy) {
        if (src == null || (dx == 0 && dy == 0)) {
            return src;
        }
        ResultPoint[] points = src.getResultPoints();
        ResultPoint[] moved = null;
        if (points != null) {
            moved = new ResultPoint[points.length];
            for (int i = 0; i < points.length; i++) {
                ResultPoint point = points[i];
                moved[i] = point == null ? null : new ResultPoint(point.getX() + dx, point.getY() + dy);
            }
        }
        return new Result(src.getText(), src.getRawBytes(), moved, src.getBarcodeFormat());
    }

    /** @return 定位点中心 x；没有定位点时为 {@link Float#NaN} */
    private static float centerX(Result result) {
        return center(result, true);
    }

    /** @return 定位点中心 y；没有定位点时为 {@link Float#NaN} */
    private static float centerY(Result result) {
        return center(result, false);
    }

    /**
     * @param useX true 取各定位点 x 的平均值，false 取 y
     */
    private static float center(Result result, boolean useX) {
        ResultPoint[] points = result.getResultPoints();
        if (points == null || points.length == 0) {
            return Float.NaN;
        }
        float sum = 0f;
        int count = 0;
        for (ResultPoint point : points) {
            if (point == null) {
                continue;
            }
            sum += useX ? point.getX() : point.getY();
            count++;
        }
        return count == 0 ? Float.NaN : sum / count;
    }

}

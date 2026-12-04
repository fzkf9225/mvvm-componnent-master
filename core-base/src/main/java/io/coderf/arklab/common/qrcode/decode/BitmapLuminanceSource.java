package io.coderf.arklab.common.qrcode.decode;

import android.graphics.Bitmap;

import com.google.zxing.LuminanceSource;

/**
 * BitmapLuminanceSource 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/11/9 14:56
 */
public class BitmapLuminanceSource extends LuminanceSource {

    private final byte[] bitmapPixels;

    public BitmapLuminanceSource(Bitmap bitmap) {
        super(bitmap.getWidth(), bitmap.getHeight());

        // 首先，要取得该图片的像素数组内容
        int[] data = new int[bitmap.getWidth() * bitmap.getHeight()];
        this.bitmapPixels = new byte[bitmap.getWidth() * bitmap.getHeight()];
        bitmap.getPixels(data, 0, getWidth(), 0, 0, getWidth(), getHeight());

        // 标准亮度：(R + 2G + B) / 4。只取蓝色通道时，绿/青二维码会发灰甚至解不出来。
        for (int i = 0; i < data.length; i++) {
            int pixel = data[i];
            int alpha = (pixel >>> 24) & 0xff;
            if (alpha == 0) {
                this.bitmapPixels[i] = (byte) 0xFF;
                continue;
            }
            int r = (pixel >> 16) & 0xff;
            int g = (pixel >> 8) & 0xff;
            int b = pixel & 0xff;
            this.bitmapPixels[i] = (byte) ((r + (g << 1) + b) >> 2);
        }
    }

    @Override
    public byte[] getMatrix() {
        // 返回我们生成好的像素数据
        return bitmapPixels;
    }

    @Override
    public byte[] getRow(int y, byte[] row) {
        // 这里要得到指定行的像素数据
        System.arraycopy(bitmapPixels, y * getWidth(), row, 0, getWidth());
        return row;
    }
}

package io.coderf.arklab.core.utils.encode;

import android.os.Build;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Base64 工具：编解码转发 {@link java.util.Base64}（无换行标准字母表），
 * 并提供 Data URI（{@code data:*;base64,...}）的解析与生成。
 *
 * <p>纯编解码也可用官方 API；需要剥/加 Data URI 前缀时优先本类
 * {@link #smartDecode} / {@link #createDataUri}。</p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/2
 */
public final class Base64Util {

    private Base64Util() {
    }

    /**
     * 将字节数组编码为 Base64 字符串（无换行，标准 {@code +/}）。
     */
    public static String encode(byte[] data) {
        if (data == null || data.length == 0) {
            return "";
        }
        return Base64.getEncoder().encodeToString(data);
    }

    /**
     * 将 Base64 字符串解码为字节数组。
     * <p>会先清理空白；若入参可能带 {@code data:} 前缀，请用 {@link #smartDecode}。</p>
     */
    public static byte[] decode(String str) {
        if (str == null || str.isEmpty()) {
            return new byte[0];
        }
        String cleaned = cleanBase64String(str);
        if (cleaned.isEmpty()) {
            return new byte[0];
        }
        return Base64.getDecoder().decode(cleaned);
    }

    /**
     * 通用智能解码：自动处理 Data URI 前缀，或直接解码裸 Base64。
     *
     * @param input 可能包含 Data URI 前缀的字符串
     * @return 解码后的字节数组；空入参返回空数组
     */
    public static byte[] smartDecode(String input) {
        if (input == null || input.isEmpty()) {
            return new byte[0];
        }
        if (isDataUri(input)) {
            return extractAndDecodeDataUri(input);
        }
        return decode(input);
    }

    /**
     * 判断是否是 Data URI 格式（{@code data:... ,...}）。
     */
    public static boolean isDataUri(String input) {
        return input != null && input.startsWith("data:") && input.contains(",");
    }

    /**
     * 从 Data URI 中提取并解码数据。
     */
    public static byte[] extractAndDecodeDataUri(String dataUri) {
        if (!isDataUri(dataUri)) {
            return decode(dataUri);
        }

        int commaIndex = dataUri.indexOf(',');
        String payload = dataUri.substring(commaIndex + 1);
        boolean isBase64 = dataUri.substring(0, commaIndex).contains(";base64");

        if (isBase64) {
            return decode(payload);
        }
        return urlDecodeToBytes(payload);
    }

    /**
     * 提取 Data URI 的完整媒体类型（含参数，不含 {@code data:}）。
     */
    public static String extractMediaType(String dataUri) {
        if (!isDataUri(dataUri)) {
            return null;
        }
        int commaIndex = dataUri.indexOf(',');
        return dataUri.substring(5, commaIndex);
    }

    /**
     * 提取 Data URI 的 MIME 类型（不含参数）。
     */
    public static String extractMimeType(String dataUri) {
        String mediaType = extractMediaType(dataUri);
        if (mediaType == null) {
            return null;
        }
        int semicolonIndex = mediaType.indexOf(';');
        if (semicolonIndex != -1) {
            return mediaType.substring(0, semicolonIndex);
        }
        return mediaType;
    }

    /**
     * 检查 Data URI 是否声明为 base64 编码。
     */
    public static boolean isBase64Encoded(String dataUri) {
        if (!isDataUri(dataUri)) {
            return false;
        }
        int commaIndex = dataUri.indexOf(',');
        return dataUri.substring(0, commaIndex).contains(";base64");
    }

    /**
     * 创建 Data URI。
     *
     * @param data      原始数据
     * @param mediaType 媒体类型，如 {@code image/png}、{@code video/mp4}
     * @param base64    是否使用 base64 编码
     */
    public static String createDataUri(byte[] data, String mediaType, boolean base64) {
        String type = mediaType == null || mediaType.isEmpty() ? "application/octet-stream" : mediaType;
        if (base64) {
            return "data:" + type + ";base64," + encode(data == null ? new byte[0] : data);
        }
        String textData = new String(data == null ? new byte[0] : data, StandardCharsets.UTF_8);
        return "data:" + type + "," + urlEncode(textData);
    }

    /**
     * 清理 Base64 字符串中的空白字符。
     */
    public static String cleanBase64String(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("\n", "").replace("\r", "").replace(" ", "").replace("\t", "");
    }

    private static String urlEncode(String text) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return URLEncoder.encode(text, StandardCharsets.UTF_8);
            }
            return URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return text;
        }
    }

    private static byte[] urlDecodeToBytes(String encoded) {
        try {
            String decoded;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                decoded = URLDecoder.decode(encoded, StandardCharsets.UTF_8);
            } else {
                decoded = URLDecoder.decode(encoded, "UTF-8");
            }
            return decoded.getBytes(StandardCharsets.UTF_8);
        } catch (UnsupportedEncodingException e) {
            return encoded.getBytes(StandardCharsets.UTF_8);
        }
    }
}

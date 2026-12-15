package io.coderf.arklab.core.utils.encode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * MD5 摘要工具类。
 * <p>
 * 推荐使用 {@link #md5(String)} / {@link #md5(byte[])} 生成标准 32 位小写十六进制 MD5。
 * 其余历史方法因编码不规范或并非真正 MD5，已标记为过时，请勿再使用。
 * </p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/8/27 13:44
 */
public final class MD5Util {

    private static final String ALGORITHM = "MD5";

    private MD5Util() {
        // no instance
    }

    /**
     * 对字符串做 MD5 摘要，使用 UTF-8 编码，返回 32 位小写十六进制字符串。
     * <p>推荐方法。失败时返回空字符串（不抛异常，便于调用方兼容旧逻辑）。</p>
     *
     * @param input 原始字符串，可为 null（返回空串）
     * @return 32 位小写 MD5，异常或 null 输入时返回 ""
     */
    public static String md5(String input) {
        if (input == null) {
            return "";
        }
        return md5(input.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 对字节数组做 MD5 摘要，返回 32 位小写十六进制字符串。
     *
     * @param data 原始字节，可为 null（返回空串）
     * @return 32 位小写 MD5，异常或 null 输入时返回 ""
     */
    public static String md5(byte[] data) {
        if (data == null) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            byte[] md5Bytes = digest.digest(data);
            return toHex(md5Bytes);
        } catch (NoSuchAlgorithmException e) {
            // MD5 在标准 JRE/Android 中必定存在，此处仅作兜底
            e.printStackTrace();
            return "";
        }
    }

    /**
     * 字节数组转小写十六进制字符串。
     */
    private static String toHex(byte[] bytes) {
        StringBuilder hexValue = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            int val = b & 0xff;
            if (val < 16) {
                hexValue.append('0');
            }
            hexValue.append(Integer.toHexString(val));
        }
        return hexValue.toString();
    }
}

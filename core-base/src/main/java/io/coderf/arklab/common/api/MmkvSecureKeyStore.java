package io.coderf.arklab.common.api;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.tencent.mmkv.MMKV;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import io.coderf.arklab.common.utils.log.LogUtil;

/**
 * 用 Android Keystore 包装 MMKV AES cryptKey（16 字节）。
 * 包装密文落在明文 default MMKV；cryptKey 本身不落盘明文。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/10 14:00
 */
final class MmkvSecureKeyStore {

    private static final String TAG = "MmkvSecureKeyStore";
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "arklab_mmkv_aes_v1";
    private static final String WRAPPED_KEY = "__ark_mmkv_crypt_wrapped_v1";
    private static final String WRAPPED_IV = "__ark_mmkv_crypt_iv_v1";
    private static final int GCM_TAG_BITS = 128;
    private static final int CRYPT_KEY_LEN = 16;

    private MmkvSecureKeyStore() {
    }

    /**
     * 取得或创建 MMKV cryptKey（ISO-8859-1 的 16 字节串）。
     * Keystore 不可用时返回 null，由调用方降级。
     */
    @Nullable
    static String getOrCreateCryptKey(@NonNull MMKV plain) {
        try {
            ensureKeystoreKey();
            String wrapped = plain.decodeString(WRAPPED_KEY, null);
            String ivB64 = plain.decodeString(WRAPPED_IV, null);
            if (wrapped != null && ivB64 != null) {
                byte[] raw = unwrap(
                        Base64.decode(wrapped, Base64.NO_WRAP),
                        Base64.decode(ivB64, Base64.NO_WRAP));
                if (raw != null && raw.length == CRYPT_KEY_LEN) {
                    return new String(raw, StandardCharsets.ISO_8859_1);
                }
            }
            byte[] fresh = new byte[CRYPT_KEY_LEN];
            new SecureRandom().nextBytes(fresh);
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            byte[] cipherText = wrap(fresh, iv);
            if (cipherText == null) {
                return null;
            }
            plain.encode(WRAPPED_KEY, Base64.encodeToString(cipherText, Base64.NO_WRAP));
            plain.encode(WRAPPED_IV, Base64.encodeToString(iv, Base64.NO_WRAP));
            return new String(fresh, StandardCharsets.ISO_8859_1);
        } catch (Exception e) {
            LogUtil.logger(TAG, "getOrCreateCryptKey failed: " + e);
            return null;
        }
    }

    private static void ensureKeystoreKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEY_STORE);
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            return;
        }
        KeyGenerator kg = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
        kg.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        kg.generateKey();
    }

    @Nullable
    private static SecretKey loadSecretKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEY_STORE);
        ks.load(null);
        KeyStore.SecretKeyEntry entry =
                (KeyStore.SecretKeyEntry) ks.getEntry(KEY_ALIAS, null);
        return entry != null ? entry.getSecretKey() : null;
    }

    @Nullable
    private static byte[] wrap(@NonNull byte[] plainKey, @NonNull byte[] iv) {
        try {
            SecretKey key = loadSecretKey();
            if (key == null) {
                return null;
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            return cipher.doFinal(plainKey);
        } catch (Exception e) {
            LogUtil.logger(TAG, "wrap failed: " + e);
            return null;
        }
    }

    @Nullable
    private static byte[] unwrap(@NonNull byte[] cipherText, @NonNull byte[] iv) {
        try {
            SecretKey key = loadSecretKey();
            if (key == null) {
                return null;
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            return cipher.doFinal(cipherText);
        } catch (Exception e) {
            LogUtil.logger(TAG, "unwrap failed: " + e);
            return null;
        }
    }
}

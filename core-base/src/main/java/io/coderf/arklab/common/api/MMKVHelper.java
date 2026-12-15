package io.coderf.arklab.common.api;

import android.content.Context;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.tencent.mmkv.MMKV;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import io.coderf.arklab.common.utils.log.LogUtil;

/**
 * MMKV 双库工具：默认<strong>明文库</strong> + 敏感<strong>加密库</strong>（Keystore 包装 cryptKey）。
 *
 * <h3>怎么选 API（接入必读）</h3>
 * <table>
 *   <tr><th>场景</th><th>写入</th><th>读取</th><th>删除</th></tr>
 *   <tr>
 *     <td>普通配置（开关、首次启动、非敏感标记）</td>
 *     <td>{@link #put}</td>
 *     <td>{@link #getString} / {@link #getBoolean} / {@link #getParcelable} 等</td>
 *     <td>{@link #removeValueForKey} / {@link #removeValuesForKeys}</td>
 *   </tr>
 *   <tr>
 *     <td>敏感数据（token、密码、账号、UserInfo 等）</td>
 *     <td>{@link #putSecure}</td>
 *     <td>{@link #getSecureString} / {@link #getSecureParcelable}</td>
 *     <td>{@link #removeSecureValueForKey} / {@link #removeSecureValuesForKeys}</td>
 *   </tr>
 * </table>
 *
 * <h3>启动顺序</h3>
 * <ol>
 *   <li>{@code MMKV.initialize(app)}（通常在 {@link Config#init}）</li>
 *   <li>{@link #initSecureStorage}（{@link Config#init} 已调）</li>
 *   <li>业务侧一次性迁移：{@link #migrateSensitiveStringsOnce} /
 *       {@link #migrateSensitiveParcelableOnce} → {@link #markSecureMigrated}
 *       （Demo：{@code UserAccountHelper.migrateSecureStorageOnce()}）</li>
 * </ol>
 * 迁移完成后读路径<strong>不再</strong>回落明文；敏感读写请始终走 Secure 系列。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2023/4/26 14:43
 * @updated 2026/12/10 14:20
 */
public class MMKVHelper {

    private static final String TAG = "MMKVHelper";

    /** 敏感加密库的 mmap id（{@code mmkvWithID}） */
    public static final String SECURE_MMAP_ID = "ark_secure";

    /**
     * 敏感 key 一次性迁移完成标记。
     * 写在<strong>明文</strong> default 库，用于幂等；与业务敏感 value 无关。
     */
    public static final String SECURE_MIGRATED_FLAG = "ark_secure_migrated_v1";

    private static volatile MMKVHelper mmkvHelper;
    /** 明文 default 库 */
    private static MMKV mmkv;
    /** 敏感加密库 */
    private static MMKV secureMmkv;
    private static boolean secureReady;

    private MMKVHelper() {
    }

    /**
     * 单例。懒打开明文 {@link MMKV#defaultMMKV()}。
     * 敏感库须另经 {@link #initSecureStorage}；未 init 前调用 Secure API 会抛异常。
     */
    public static MMKVHelper getInstance() {
        if (mmkvHelper == null) {
            synchronized (MMKVHelper.class) {
                if (mmkvHelper == null) {
                    mmkvHelper = new MMKVHelper();
                }
            }
        }
        if (mmkv == null) {
            mmkv = MMKV.defaultMMKV();
        }
        return mmkvHelper;
    }

    // -------------------------------------------------------------------------
    // 初始化 / 一次性迁移（启动期）
    // -------------------------------------------------------------------------

    /**
     * 打开敏感加密库。须在 {@link MMKV#initialize(Context)} 之后调用。
     * <p>{@link Config#init} 已调用；业务一般不必再调。</p>
     * Keystore 失败时降级为同 id、无 cryptKey 的独立库（仍与 default 隔离），并打日志。
     *
     * @param context 任意 Context（内部只用 Application 级初始化结果）
     */
    public synchronized void initSecureStorage() {
        getInstance();
        if (secureReady && secureMmkv != null) {
            return;
        }
        String cryptKey = MmkvSecureKeyStore.getOrCreateCryptKey(mmkv);
        if (cryptKey != null) {
            secureMmkv = MMKV.mmkvWithID(SECURE_MMAP_ID, MMKV.MULTI_PROCESS_MODE, cryptKey);
        } else {
            LogUtil.logger(TAG, "Keystore cryptKey unavailable; secure mmap without cryptKey");
            secureMmkv = MMKV.mmkvWithID(SECURE_MMAP_ID, MMKV.MULTI_PROCESS_MODE);
        }
        secureReady = true;
    }

    /**
     * 明文库里是否已打上敏感迁移完成标记。
     *
     * @return {@code true} 表示本机已做过一次性迁移，勿再迁、勿再读明文敏感 key
     */
    public boolean isSecureMigrated() {
        getInstance();
        return mmkv.decodeBool(SECURE_MIGRATED_FLAG, false);
    }

    /**
     * 标记敏感迁移完成（写明文库 flag）。
     * 应在全部 {@link #migrateSensitiveStringsOnce} /
     * {@link #migrateSensitiveParcelableOnce} 成功之后由业务调用。
     */
    public void markSecureMigrated() {
        getInstance();
        mmkv.encode(SECURE_MIGRATED_FLAG, true);
    }

    /**
     * 【一次性迁移】把明文库中的 String 敏感 key 写入加密库，并删除明文。
     * 已 {@link #isSecureMigrated()} 则直接返回。须先 {@link #initSecureStorage}。
     * <p>迁完 Parcelable 等其它类型后，请调用 {@link #markSecureMigrated}。</p>
     *
     * @param keys 敏感 String key 列表（如 token、password）
     */
    public synchronized void migrateSensitiveStringsOnce(@NonNull String... keys) {
        ensureSecure();
        if (isSecureMigrated()) {
            return;
        }
        for (String key : keys) {
            if (key == null || !mmkv.containsKey(key)) {
                continue;
            }
            String value = mmkv.decodeString(key, null);
            if (value != null) {
                secureMmkv.encode(key, value);
            }
            mmkv.removeValueForKey(key);
        }
    }

    /**
     * 【一次性迁移】把明文库中的 Parcelable 敏感 key 写入加密库，并删除明文。
     * 须先 {@link #initSecureStorage}。与 {@link #migrateSensitiveStringsOnce} 一起用，
     * 全部迁完后 {@link #markSecureMigrated}。
     *
     * @param key 敏感 key
     * @param clx Parcelable 类型
     */
    public synchronized <T extends Parcelable> void migrateSensitiveParcelableOnce(
            @NonNull String key,
            @NonNull Class<T> clx) {
        ensureSecure();
        if (!mmkv.containsKey(key)) {
            return;
        }
        T value = mmkv.decodeParcelable(key, clx);
        if (value != null) {
            secureMmkv.encode(key, value);
        }
        mmkv.removeValueForKey(key);
    }

    @NonNull
    private MMKV ensureSecure() {
        if (!secureReady || secureMmkv == null) {
            throw new IllegalStateException(
                    "Secure MMKV not ready; call MMKVHelper.initSecureStorage after MMKV.initialize");
        }
        return secureMmkv;
    }

    // -------------------------------------------------------------------------
    // 明文库：put / get / remove（非敏感）
    // -------------------------------------------------------------------------

    /**
     * 【明文·写】写入 default 库。用于普通配置，勿存 token/密码等敏感字段。
     *
     * @param key    键
     * @param object String / 基本类型包装 / byte[] / Parcelable / List（List 转 JSON）
     */
    public void put(String key, Object object) {
        encode(mmkv, key, object);
    }

    /**
     * 【明文·写】列表（最多保留后 20 条），存在 default 库。
     */
    public <T> void setArray(String name, List<T> list) {
        int oldSize = mmkv.getInt(name + "size", 0);
        for (int i = 0; i < oldSize; i++) {
            mmkv.remove(name + i);
        }
        if (list == null || list.isEmpty()) {
            mmkv.putInt(name + "size", 0);
        } else {
            int from = Math.max(0, list.size() - 20);
            int newSize = list.size() - from;
            mmkv.putInt(name + "size", newSize);
            for (int i = 0; i < newSize; i++) {
                mmkv.putString(name + i, new Gson().toJson(list.get(from + i)));
            }
        }
        mmkv.sync();
    }

    /**
     * 【明文·读】与 {@link #setArray} 对应。
     */
    public <T> List<T> getArray(String name, Class<T> clx) {
        List<T> list = new ArrayList<>();
        int size = mmkv.getInt(name + "size", 0);
        for (int i = 0; i < size; i++) {
            if (mmkv.getString(name + i, null) != null) {
                try {
                    list.add(new Gson().fromJson(mmkv.getString(name + i, null), clx));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        return list;
    }

    /** 【明文·读】int，缺省 0 */
    public Integer getInt(String key) {
        return mmkv.decodeInt(key, 0);
    }

    /** 【明文·读】double，缺省 0 */
    public Double getDouble(String key) {
        return mmkv.decodeDouble(key, 0.00);
    }

    /** 【明文·读】long，缺省 0 */
    public Long getLong(String key) {
        return mmkv.decodeLong(key, 0L);
    }

    /** 【明文·读】boolean，缺省 false */
    public Boolean getBoolean(String key) {
        return mmkv.decodeBool(key, false);
    }

    /** 【明文·读】float，缺省 0 */
    public Float getFloat(String key) {
        return mmkv.decodeFloat(key, 0F);
    }

    /** 【明文·读】byte[] */
    public byte[] getBytes(String key) {
        return mmkv.decodeBytes(key);
    }

    /** 【明文·读】String，缺省 {@code ""} */
    public String getString(String key) {
        return mmkv.decodeString(key, "");
    }

    /** 【明文·读】StringSet，缺省 empty */
    public Set<String> getStringSet(String key) {
        return mmkv.decodeStringSet(key, Collections.emptySet());
    }

    /** 【明文·读】Parcelable */
    public <T extends Parcelable> Parcelable getParcelable(String key, Class<T> clx) {
        return mmkv.decodeParcelable(key, clx);
    }

    /** 【明文·读】int */
    public Integer getInt(String key, int defaultValue) {
        return mmkv.decodeInt(key, defaultValue);
    }

    /** 【明文·读】double */
    public Double getDouble(String key, double defaultValue) {
        return mmkv.decodeDouble(key, defaultValue);
    }

    /** 【明文·读】long */
    public Long getLong(String key, long defaultValue) {
        return mmkv.decodeLong(key, defaultValue);
    }

    /** 【明文·读】boolean */
    public Boolean getBoolean(String key, boolean defaultValue) {
        return mmkv.decodeBool(key, defaultValue);
    }

    /** 【明文·读】float */
    public Float getFloat(String key, float defaultValue) {
        return mmkv.decodeFloat(key, defaultValue);
    }

    /** 【明文·读】String */
    public String getString(String key, String defaultValue) {
        return mmkv.decodeString(key, defaultValue);
    }

    /** 【明文·读】StringSet */
    public Set<String> getStringSet(String key, Set<String> defaultValue) {
        return mmkv.decodeStringSet(key, defaultValue);
    }

    /** 【明文·读】是否存在 key */
    public boolean containsKey(String key) {
        return mmkv != null && key != null && mmkv.containsKey(key);
    }

    /** 【明文·读】全部 key（可能为 null） */
    @Nullable
    public String[] allKeys() {
        return mmkv == null ? null : mmkv.allKeys();
    }

    /** 【明文·删】单个 key */
    public void removeValueForKey(String key) {
        mmkv.removeValueForKey(key);
    }

    /** 【明文·删】多个 key */
    public void removeValuesForKeys(String[] strings) {
        mmkv.removeValuesForKeys(strings);
    }

    /**
     * 【明文·删】清空整个 default 库（含迁移 flag 等元数据，慎用）。
     * 不会清空加密库，加密库请用 {@link #clearSecureAll}。
     */
    public void clearAll() {
        mmkv.clearAll();
    }

    // -------------------------------------------------------------------------
    // 加密库：putSecure / getSecure* / removeSecure*（敏感数据）
    // -------------------------------------------------------------------------

    /**
     * 【加密·写】写入敏感库。用于 token、refreshToken、密码、账号、UserInfo 等。
     * 须已 {@link #initSecureStorage}。
     *
     * @param key    键（建议与历史明文 key 同名，便于迁移）
     * @param object 同 {@link #put} 支持的类型
     */
    public void putSecure(String key, Object object) {
        encode(ensureSecure(), key, object);
    }

    /**
     * 【加密·读】String。缺省可用 {@code null} 表示「未登录 / 未保存」。
     * 须已 {@link #initSecureStorage}。迁移完成后不要再从明文 {@link #getString} 读同一 key。
     */
    @Nullable
    public String getSecureString(String key, @Nullable String defaultValue) {
        return ensureSecure().decodeString(key, defaultValue);
    }

    /**
     * 【加密·读】Parcelable（如 UserInfo）。
     * 须已 {@link #initSecureStorage}。
     */
    @Nullable
    public <T extends Parcelable> T getSecureParcelable(String key, Class<T> clx) {
        return ensureSecure().decodeParcelable(key, clx);
    }

    /** 【加密·读】是否存在敏感 key */
    public boolean containsSecureKey(String key) {
        return key != null && ensureSecure().containsKey(key);
    }

    /** 【加密·读】敏感库全部 key（可能为 null） */
    @Nullable
    public String[] allSecureKeys() {
        return ensureSecure().allKeys();
    }

    /**
     * 【加密·删】单个敏感 key。
     */
    public void removeSecureValueForKey(String key) {
        ensureSecure().removeValueForKey(key);
    }

    /**
     * 【加密·删】多个敏感 key（如同时清 access / refresh token）。
     */
    public void removeSecureValuesForKeys(String[] strings) {
        ensureSecure().removeValuesForKeys(strings);
    }

    /**
     * 【加密·删】清空整个敏感库（不影响明文 default）。
     */
    public void clearSecureAll() {
        ensureSecure().clearAll();
    }

    /**
     * 【加密·读】boolean。
     */
    public boolean getSecureBoolean(String key, boolean defaultValue) {
        return ensureSecure().decodeBool(key, defaultValue);
    }

    /**
     * 【加密·读】double（JS number）。
     */
    public double getSecureDouble(String key, double defaultValue) {
        return ensureSecure().decodeDouble(key, defaultValue);
    }

    /**
     * 【加密·读】long。
     */
    public long getSecureLong(String key, long defaultValue) {
        return ensureSecure().decodeLong(key, defaultValue);
    }

    // -------------------------------------------------------------------------
    // 内部
    // -------------------------------------------------------------------------

    private static void encode(@NonNull MMKV store, String key, Object object) {
        if (object instanceof String) {
            store.encode(key, (String) object);
        } else if (object instanceof Integer) {
            store.encode(key, (Integer) object);
        } else if (object instanceof Boolean) {
            store.encode(key, (Boolean) object);
        } else if (object instanceof Float) {
            store.encode(key, (Float) object);
        } else if (object instanceof Long) {
            store.encode(key, (Long) object);
        } else if (object instanceof Double) {
            store.encode(key, (Double) object);
        } else if (object instanceof byte[]) {
            store.encode(key, (byte[]) object);
        } else if (object instanceof Parcelable) {
            store.encode(key, (Parcelable) object);
        } else if (object instanceof List) {
            store.encode(key, new Gson().toJson(object));
        } else {
            store.encode(key, object == null ? null : object.toString());
        }
    }
}

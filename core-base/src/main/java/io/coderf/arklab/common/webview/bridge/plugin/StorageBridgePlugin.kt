package io.coderf.arklab.common.webview.bridge.plugin

import io.coderf.arklab.common.api.MMKVHelper
import io.coderf.arklab.common.webview.bridge.BridgeCallbackContext
import io.coderf.arklab.common.webview.bridge.BridgeCodes
import io.coderf.arklab.common.webview.bridge.BridgePlugin
import org.json.JSONObject

/**
 * 内置插件 {@code Storage}：H5 经 Bridge 读写 MMKV（明文 / 可选 Secure）。
 *
 * <p>所有 key 强制落在前缀 {@value KEY_PREFIX} 下，避免覆盖 Native 业务键；
 * 不提供整库 clearAll，仅 [clear] 清理带前缀的 H5 键。</p>
 *
 * <ul>
 *   <li>{@code set} / {@code get} / {@code remove} / {@code contains} / {@code clear}</li>
 *   <li>类型：{@code string} / {@code number} / {@code boolean}（默认 string）</li>
 *   <li>{@code secure:true} 走加密库；勿用此通道存 App token（请用 User 插件）</li>
 * </ul>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/14 10:15
 */
class StorageBridgePlugin : BridgePlugin {

    override fun serviceName(): String = SERVICE

    override fun execute(
        action: String,
        args: JSONObject,
        callbackContext: BridgeCallbackContext,
    ): Boolean {
        return when (action) {
            "set" -> {
                doSet(args, callbackContext)
                true
            }
            "get" -> {
                doGet(args, callbackContext)
                true
            }
            "remove" -> {
                doRemove(args, callbackContext)
                true
            }
            "contains" -> {
                doContains(args, callbackContext)
                true
            }
            "clear" -> {
                doClear(args, callbackContext)
                true
            }
            else -> false
        }
    }

    private fun doSet(args: JSONObject, ctx: BridgeCallbackContext) {
        val key = resolveKey(args.optString("key", ""))
            ?: run {
                ctx.error(BridgeCodes.INVALID_ARGS, "invalid key")
                return
            }
        if (!args.has("value") || args.isNull("value")) {
            ctx.error(BridgeCodes.INVALID_ARGS, "value required")
            return
        }
        val type = normalizeType(args.optString("type", TYPE_STRING))
        val secure = args.optBoolean("secure", false)
        val value = args.get("value")
        try {
            val helper = MMKVHelper.getInstance()
            when (type) {
                TYPE_BOOLEAN -> {
                    val b = when (value) {
                        is Boolean -> value
                        else -> value.toString().equals("true", ignoreCase = true)
                    }
                    if (secure) helper.putSecure(key, b) else helper.put(key, b)
                }
                TYPE_NUMBER -> {
                    val n = when (value) {
                        is Number -> value.toDouble()
                        else -> value.toString().toDoubleOrNull()
                    }
                    if (n == null) {
                        ctx.error(BridgeCodes.INVALID_ARGS, "value is not a number")
                        return
                    }
                    if (secure) helper.putSecure(key, n) else helper.put(key, n)
                }
                else -> {
                    val s = if (value is String) value else value.toString()
                    if (secure) helper.putSecure(key, s) else helper.put(key, s)
                }
            }
            ctx.success(
                JSONObject()
                    .put("key", stripPrefix(key))
                    .put("secure", secure)
                    .put("type", type),
            )
        } catch (e: Exception) {
            ctx.error(BridgeCodes.INTERNAL_ERROR, e.message)
        }
    }

    private fun doGet(args: JSONObject, ctx: BridgeCallbackContext) {
        val key = resolveKey(args.optString("key", ""))
            ?: run {
                ctx.error(BridgeCodes.INVALID_ARGS, "invalid key")
                return
            }
        val type = normalizeType(args.optString("type", TYPE_STRING))
        val secure = args.optBoolean("secure", false)
        try {
            val helper = MMKVHelper.getInstance()
            val exists = if (secure) helper.containsSecureKey(key) else helper.containsKey(key)
            if (!exists) {
                val data = JSONObject()
                    .put("key", stripPrefix(key))
                    .put("exists", false)
                    .put("secure", secure)
                    .put("type", type)
                if (args.has("defaultValue") && !args.isNull("defaultValue")) {
                    data.put("value", args.get("defaultValue"))
                } else {
                    data.put("value", JSONObject.NULL)
                }
                ctx.success(data)
                return
            }
            val value: Any? = when {
                secure && type == TYPE_BOOLEAN -> helper.getSecureBoolean(key, false)
                secure && type == TYPE_NUMBER -> helper.getSecureDouble(key, 0.0)
                secure -> helper.getSecureString(key, null)
                type == TYPE_BOOLEAN -> helper.getBoolean(key, false)
                type == TYPE_NUMBER -> helper.getDouble(key, 0.0)
                else -> helper.getString(key, null)
            }
            ctx.success(
                JSONObject()
                    .put("key", stripPrefix(key))
                    .put("exists", true)
                    .put("secure", secure)
                    .put("type", type)
                    .put("value", value ?: JSONObject.NULL),
            )
        } catch (e: Exception) {
            ctx.error(BridgeCodes.INTERNAL_ERROR, e.message)
        }
    }

    private fun doRemove(args: JSONObject, ctx: BridgeCallbackContext) {
        val key = resolveKey(args.optString("key", ""))
            ?: run {
                ctx.error(BridgeCodes.INVALID_ARGS, "invalid key")
                return
            }
        val secure = args.optBoolean("secure", false)
        try {
            val helper = MMKVHelper.getInstance()
            if (secure) {
                helper.removeSecureValueForKey(key)
            } else {
                helper.removeValueForKey(key)
            }
            ctx.success(
                JSONObject()
                    .put("key", stripPrefix(key))
                    .put("removed", true)
                    .put("secure", secure),
            )
        } catch (e: Exception) {
            ctx.error(BridgeCodes.INTERNAL_ERROR, e.message)
        }
    }

    private fun doContains(args: JSONObject, ctx: BridgeCallbackContext) {
        val key = resolveKey(args.optString("key", ""))
            ?: run {
                ctx.error(BridgeCodes.INVALID_ARGS, "invalid key")
                return
            }
        val secure = args.optBoolean("secure", false)
        try {
            val helper = MMKVHelper.getInstance()
            val exists = if (secure) helper.containsSecureKey(key) else helper.containsKey(key)
            ctx.success(
                JSONObject()
                    .put("key", stripPrefix(key))
                    .put("exists", exists)
                    .put("secure", secure),
            )
        } catch (e: Exception) {
            ctx.error(BridgeCodes.INTERNAL_ERROR, e.message)
        }
    }

    /**
     * 仅删除带 [KEY_PREFIX] 的键；[args.secure] 决定明文或加密库，不会 clearAll 整库。
     */
    private fun doClear(args: JSONObject, ctx: BridgeCallbackContext) {
        val secure = args.optBoolean("secure", false)
        try {
            val helper = MMKVHelper.getInstance()
            val all = if (secure) helper.allSecureKeys() else helper.allKeys()
            val matched = ArrayList<String>()
            if (all != null) {
                for (k in all) {
                    if (k != null && k.startsWith(KEY_PREFIX)) {
                        matched.add(k)
                    }
                }
            }
            if (matched.isNotEmpty()) {
                val arr = matched.toTypedArray()
                if (secure) {
                    helper.removeSecureValuesForKeys(arr)
                } else {
                    helper.removeValuesForKeys(arr)
                }
            }
            ctx.success(
                JSONObject()
                    .put("cleared", matched.size)
                    .put("secure", secure)
                    .put("prefix", KEY_PREFIX),
            )
        } catch (e: Exception) {
            ctx.error(BridgeCodes.INTERNAL_ERROR, e.message)
        }
    }

    companion object {
        const val SERVICE: String = "Storage"

        /** H5 键统一前缀，隔离 Native 业务 key */
        const val KEY_PREFIX: String = "h5."

        private const val TYPE_STRING = "string"
        private const val TYPE_NUMBER = "number"
        private const val TYPE_BOOLEAN = "boolean"
        private const val MAX_KEY_LEN = 128

        private fun normalizeType(raw: String?): String {
            return when (raw?.trim()?.lowercase()) {
                TYPE_NUMBER, "double", "int", "long", "float" -> TYPE_NUMBER
                TYPE_BOOLEAN, "bool" -> TYPE_BOOLEAN
                else -> TYPE_STRING
            }
        }

        /**
         * @return 带前缀的完整 key；非法返回 null
         */
        @JvmStatic
        fun resolveKey(raw: String?): String? {
            if (raw.isNullOrBlank()) {
                return null
            }
            var k = raw.trim()
            if (k.length > MAX_KEY_LEN) {
                return null
            }
            if (k.contains('/') || k.contains('\\') || k.contains('\u0000')) {
                return null
            }
            if (!k.startsWith(KEY_PREFIX)) {
                k = KEY_PREFIX + k
            }
            if (k == KEY_PREFIX) {
                return null
            }
            return k
        }

        @JvmStatic
        fun stripPrefix(fullKey: String): String {
            return if (fullKey.startsWith(KEY_PREFIX)) {
                fullKey.substring(KEY_PREFIX.length)
            } else {
                fullKey
            }
        }
    }
}

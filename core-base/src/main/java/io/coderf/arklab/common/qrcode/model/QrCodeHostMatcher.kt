package io.coderf.arklab.common.qrcode.model

import android.net.Uri

/**
 * http(s) 主机名单匹配。
 *
 * 只比较主机，忽略大小写和端口。规则 `baidu.com` 命中 `www.baidu.com`，
 * 不命中 `notbaidu.com`。IPv4 / IPv6 只做完整相等。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 11:10
 * @updated 2026/12/4 14:14
 */
internal object QrCodeHostMatcher {

    /**
     * @param url   待打开的 http(s) 链接
     * @param rules 主机规则，可写成纯主机或带 scheme 的 URL
     * @return 有一条规则命中时为 true；链接没有主机或规则为空时为 false
     */
    fun matches(url: String, rules: Set<String>): Boolean {
        val host = hostOf(url) ?: return false
        if (rules.isEmpty()) {
            return false
        }
        return rules.any { rule ->
            val normalized = normalizeRule(rule) ?: return@any false
            hostMatches(host, normalized)
        }
    }

    /** @return 小写主机；无法解析时为 null */
    fun hostOf(url: String): String? {
        val host = Uri.parse(url).host ?: return null
        return normalizeHost(host)
    }

    private fun normalizeRule(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return null
        }
        val host = if (trimmed.contains("://")) {
            Uri.parse(trimmed).host ?: return null
        } else {
            trimmed.substringBefore("/").substringBefore("?").substringBefore("#")
        }
        return normalizeHost(stripPort(host))
    }

    private fun stripPort(host: String): String {
        if (host.startsWith("[")) {
            val end = host.indexOf(']')
            return if (end >= 0) host.substring(0, end + 1) else host
        }
        val colon = host.lastIndexOf(':')
        if (colon > 0 && host.indexOf(':') == colon) {
            return host.substring(0, colon)
        }
        return host
    }

    private fun normalizeHost(host: String): String? {
        val value = host.trim().trim('.').lowercase()
        return value.ifEmpty { null }
    }

    private fun hostMatches(host: String, rule: String): Boolean {
        if (host == rule) {
            return true
        }
        if (isIp(host) || isIp(rule)) {
            return false
        }
        return host.endsWith(".$rule")
    }

    private fun isIp(host: String): Boolean {
        if (host.contains(':')) {
            return true
        }
        val parts = host.split('.')
        if (parts.size != 4) {
            return false
        }
        return parts.all { part ->
            val number = part.toIntOrNull() ?: return false
            number in 0..255 && part == number.toString()
        }
    }
}

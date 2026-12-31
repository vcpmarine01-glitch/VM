package com.example.data.network

import android.net.Uri
import java.net.InetAddress
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object UrlSafety {
    private val blockedHostnames = setOf(
        "localhost",
        "localhost.localdomain",
        "metadata.google.internal",
        "metadata"
    )

    fun isSafeExternalUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return false
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host.isEmpty() || host in blockedHostnames || host.endsWith(".local")) return false

        // Reject literal private/loopback IPs without DNS lookup first
        if (isPrivateOrLoopbackLiteral(host)) return false

        return try {
            val addresses = InetAddress.getAllByName(host)
            addresses.isNotEmpty() && addresses.none { addr ->
                addr.isAnyLocalAddress ||
                    addr.isLoopbackAddress ||
                    addr.isLinkLocalAddress ||
                    addr.isSiteLocalAddress ||
                    addr.isMulticastAddress ||
                    isPrivateIpv4(addr.address)
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isPrivateOrLoopbackLiteral(host: String): Boolean {
        val clean = host.trim('[', ']')
        if (clean == "::1" || clean == "::" || clean == "0.0.0.0") return true
        val ipv4 = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$").matchEntire(clean)
        if (ipv4 != null) {
            val parts = ipv4.groupValues.drop(1).map { it.toIntOrNull() ?: return true }
            if (parts.any { it !in 0..255 }) return true
            val bytes = ByteArray(4) { i -> parts[i].toByte() }
            return isPrivateIpv4(bytes)
        }
        return false
    }

    private fun isPrivateIpv4(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val a = bytes[0].toInt() and 0xFF
        val b = bytes[1].toInt() and 0xFF
        return a == 0 ||
            a == 10 ||
            a == 127 ||
            (a == 169 && b == 254) ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168) ||
            (a == 100 && b in 64..127)
    }

    /** Unwraps Bing News apiclick.aspx?...&url=... links directly to real publisher URLs. */
    fun unwrapPublisherUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val isBing = trimmed.contains("bing.com/news/apiclick.aspx", ignoreCase = true)
        val isGoogle = trimmed.startsWith("https://www.google.com/url?", ignoreCase = true)
        if (!isBing && !isGoogle) return trimmed
        return try {
            val parsed = Uri.parse(trimmed)
            val target = parsed.getQueryParameter("url")
            if (!target.isNullOrBlank()) {
                URLDecoder.decode(target, StandardCharsets.UTF_8.name()).trim()
            } else {
                trimmed
            }
        } catch (_: Exception) {
            trimmed
        }
    }

    /** Normalizes URLs by stripping tracking parameters, scheme, www., and trailing slashes. */
    fun normalizeForDedup(rawUrl: String): String {
        val unwrapped = unwrapPublisherUrl(rawUrl)
        return try {
            val uri = URI(unwrapped)
            val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.") ?: unwrapped.lowercase(Locale.ROOT)
            val path = (uri.rawPath ?: "").trimEnd('/').lowercase(Locale.ROOT)
            "$host$path".take(900)
        } catch (_: Exception) {
            unwrapped.lowercase(Locale.ROOT)
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("?")
                .trimEnd('/')
                .take(900)
        }
    }

    fun isSafeDisplayUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        return try {
            val scheme = URI(rawUrl.trim()).scheme?.lowercase(Locale.ROOT)
            scheme == "https" || scheme == "http"
        } catch (_: Exception) {
            false
        }
    }
}

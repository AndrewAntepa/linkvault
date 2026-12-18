package com.linkvault.data.network

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Decides whether a resolved address may be contacted.
 * Production uses [BLOCK_INTERNAL]; tests can substitute a narrower filter.
 */
fun interface HostAddressFilter {
    fun isAllowed(host: String, address: InetAddress): Boolean

    companion object {
        /** Production policy: only public internet addresses are allowed. */
        val BLOCK_INTERNAL: HostAddressFilter = HostAddressFilter { _, address ->
            !UrlSecurity.isBlockedAddress(address)
        }
    }
}

/**
 * URL and IP checks that stop requests into localhost, private, link-local and
 * otherwise non-public networks (SSRF protection).
 */
object UrlSecurity {

    private val IPV4_LITERAL = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    private val BLOCKED_HOSTS = setOf(
        "localhost",
        "localhost.localdomain",
        "ip6-localhost",
        "ip6-loopback",
    )

    private val BLOCKED_HOST_SUFFIXES = listOf(
        ".localhost",
        ".local",
        ".localdomain",
        ".internal",
        ".home.arpa",
    )

    fun isAllowedScheme(scheme: String): Boolean =
        scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)

    /**
     * Rejects local and single-label hostnames. IP literals are not rejected
     * here because they are validated against [HostAddressFilter] separately.
     */
    fun isBlockedHostname(host: String): Boolean {
        val normalized = host.trim().lowercase().trimEnd('.')
        if (normalized.isEmpty()) return true
        if (normalized in BLOCKED_HOSTS) return true
        if (BLOCKED_HOST_SUFFIXES.any { normalized.endsWith(it) }) return true
        if (parseLiteralAddress(normalized) != null) return false
        // Single-label names such as "router" or "intranet" only resolve on local networks.
        return !normalized.contains('.')
    }

    /**
     * Parses an IPv4 or IPv6 literal without performing DNS resolution.
     * Returns `null` when [host] is a regular hostname or not a valid literal.
     */
    fun parseLiteralAddress(host: String): InetAddress? {
        val bare = host.trim().removePrefix("[").removeSuffix("]").substringBefore('%')
        if (IPV4_LITERAL.matches(bare)) {
            val parts = bare.split('.')
            val bytes = ByteArray(4)
            for (index in 0 until 4) {
                val value = parts[index].toIntOrNull() ?: return null
                if (value !in 0..255) return null
                bytes[index] = value.toByte()
            }
            return InetAddress.getByAddress(bytes)
        }
        if (bare.contains(':')) {
            return runCatching { InetAddress.getByName(bare) }
                .getOrNull()
                ?.takeIf { it is Inet6Address || it is Inet4Address }
        }
        return null
    }

    /** Returns `true` for loopback, private, link-local, CGNAT, multicast and reserved addresses. */
    fun isBlockedAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return true
        }
        val bytes = address.address
        return when (bytes.size) {
            4 -> isBlockedIpv4(bytes)
            16 -> isBlockedIpv6(bytes)
            else -> true
        }
    }

    private fun isBlockedIpv4(bytes: ByteArray): Boolean {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        return when {
            b0 == 0 -> true                                   // 0.0.0.0/8 "this network"
            b0 == 10 -> true                                  // 10.0.0.0/8 private
            b0 == 127 -> true                                 // 127.0.0.0/8 loopback
            b0 == 100 && b1 in 64..127 -> true                // 100.64.0.0/10 CGNAT
            b0 == 169 && b1 == 254 -> true                    // 169.254.0.0/16 link-local
            b0 == 172 && b1 in 16..31 -> true                 // 172.16.0.0/12 private
            b0 == 192 && b1 == 0 && b2 == 0 -> true           // 192.0.0.0/24 IETF protocol assignments
            b0 == 192 && b1 == 0 && b2 == 2 -> true           // 192.0.2.0/24 TEST-NET-1
            b0 == 192 && b1 == 168 -> true                    // 192.168.0.0/16 private
            b0 == 198 && (b1 == 18 || b1 == 19) -> true       // 198.18.0.0/15 benchmarking
            b0 == 198 && b1 == 51 && b2 == 100 -> true        // 198.51.100.0/24 TEST-NET-2
            b0 == 203 && b1 == 0 && b2 == 113 -> true         // 203.0.113.0/24 TEST-NET-3
            b0 >= 224 -> true                                 // multicast, reserved, broadcast
            else -> false
        }
    }

    private fun isBlockedIpv6(bytes: ByteArray): Boolean {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        return when {
            b0 and 0xFE == 0xFC -> true                       // fc00::/7 unique local
            isIpv4Mapped(bytes) -> isBlockedIpv4(bytes.copyOfRange(12, 16))
            bytes.copyOfRange(0, 12).all { it == 0.toByte() } -> isBlockedIpv4(bytes.copyOfRange(12, 16))
            b0 == 0x20 && b1 == 0x02 -> isBlockedIpv4(bytes.copyOfRange(2, 6)) // 6to4 2002::/16
            b0 == 0x00 && b1 == 0x64 && b2 == 0xFF && b3 == 0x9B ->
                isBlockedIpv4(bytes.copyOfRange(12, 16))      // NAT64 64:ff9b::/96
            else -> false
        }
    }

    private fun isIpv4Mapped(bytes: ByteArray): Boolean =
        (0 until 10).all { bytes[it] == 0.toByte() } &&
            bytes[10] == 0xFF.toByte() &&
            bytes[11] == 0xFF.toByte()
}

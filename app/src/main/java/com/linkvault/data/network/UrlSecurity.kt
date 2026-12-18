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
        // IPv4-mapped addresses (::ffff:0:0/96) are routed as plain IPv4, so
        // apply the IPv4 rules to the embedded address to prevent bypassing
        // the IPv4 filter through an IPv6 literal.
        if (isIpv4Mapped(bytes)) return isBlockedIpv4(bytes.copyOfRange(12, 16))

        // NAT64 well-known prefix (64:ff9b::/96) embeds an IPv4 address in the
        // last 32 bits. Validate the embedded address with the IPv4 rules.
        if (isNat64WellKnown(bytes)) return isBlockedIpv4(bytes.copyOfRange(12, 16))

        // Deprecated IPv4-translated prefix (::ffff:0:0:0/96) is special-purpose
        // and has no legitimate public use.
        if (isIpv4Translated(bytes)) return true

        return BLOCKED_IPV6_RANGES.any { it.contains(bytes) }
    }

    private fun isIpv4Mapped(bytes: ByteArray): Boolean =
        (0 until 10).all { bytes[it] == 0.toByte() } &&
            bytes[10] == 0xFF.toByte() &&
            bytes[11] == 0xFF.toByte()

    private fun isIpv4Translated(bytes: ByteArray): Boolean =
        (0 until 8).all { bytes[it] == 0.toByte() } &&
            bytes[8] == 0xFF.toByte() &&
            bytes[9] == 0xFF.toByte() &&
            bytes[10] == 0.toByte() &&
            bytes[11] == 0.toByte()

    private fun isNat64WellKnown(bytes: ByteArray): Boolean =
        bytes[0] == 0x00.toByte() &&
            bytes[1] == 0x64.toByte() &&
            bytes[2] == 0xFF.toByte() &&
            bytes[3] == 0x9B.toByte() &&
            (4 until 12).all { bytes[it] == 0.toByte() }

    private class Ipv6Range(network: ByteArray, private val prefixBits: Int) {
        private val network: ByteArray = network.copyOf()

        fun contains(address: ByteArray): Boolean {
            if (address.size != 16) return true
            val fullBytes = prefixBits / 8
            for (index in 0 until fullBytes) {
                if (address[index] != network[index]) return false
            }
            val remainingBits = prefixBits % 8
            if (remainingBits == 0) return true
            val mask = (0xFF shl (8 - remainingBits)) and 0xFF
            val actual = address[fullBytes].toInt() and mask
            val expected = network[fullBytes].toInt() and mask
            return actual == expected
        }
    }

    private fun hextets(vararg values: Int): ByteArray {
        val bytes = ByteArray(16)
        for (index in 0 until 8) {
            val value = values.getOrElse(index) { 0 }
            bytes[index * 2] = (value ushr 8).toByte()
            bytes[index * 2 + 1] = value.toByte()
        }
        return bytes
    }

    // Special-purpose, reserved and non-public IPv6 ranges from the IANA
    // IPv6 Special-Purpose Address Registry plus deprecated ranges.
    private val BLOCKED_IPV6_RANGES = listOf(
        // ::/96 - unspecified, loopback (::1) and deprecated IPv4-compatible.
        Ipv6Range(hextets(0, 0, 0, 0, 0, 0), 96),
        // 64:ff9b:1::/48 - local-use IPv4/IPv6 translation.
        Ipv6Range(hextets(0x0064, 0xFF9B, 0x0001), 48),
        // 100::/64 - discard-only address block.
        Ipv6Range(hextets(0x0100), 64),
        // 100:0:0:1::/64 - dummy IPv6 prefix.
        Ipv6Range(hextets(0x0100, 0x0000, 0x0000, 0x0001), 64),
        // 2001::/23 - IETF protocol assignments (Teredo, benchmarking,
        // AMT, AS112, ORCHIDv2, DETs, etc.).
        Ipv6Range(hextets(0x2001), 23),
        // 2001:db8::/32 - documentation.
        Ipv6Range(hextets(0x2001, 0x0DB8), 32),
        // 2002::/16 - 6to4 (deprecated; can embed arbitrary IPv4).
        Ipv6Range(hextets(0x2002), 16),
        // 3fff::/20 - documentation (RFC 9637).
        Ipv6Range(hextets(0x3FFF), 20),
        // 5f00::/16 - Segment Routing (SRv6) SIDs, not globally reachable.
        Ipv6Range(hextets(0x5F00), 16),
        // fc00::/7 - unique local addresses.
        Ipv6Range(hextets(0xFC00), 7),
        // fe80::/10 - link-local unicast.
        Ipv6Range(hextets(0xFE80), 10),
        // fec0::/10 - deprecated site-local.
        Ipv6Range(hextets(0xFEC0), 10),
        // ff00::/8 - multicast.
        Ipv6Range(hextets(0xFF00), 8),
    )
}

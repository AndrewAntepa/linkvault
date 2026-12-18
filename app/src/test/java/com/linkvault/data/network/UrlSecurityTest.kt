package com.linkvault.data.network

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlSecurityTest {

    @Test
    fun `allows only http and https schemes`() {
        assertTrue(UrlSecurity.isAllowedScheme("http"))
        assertTrue(UrlSecurity.isAllowedScheme("https"))
        assertTrue(UrlSecurity.isAllowedScheme("HTTPS"))
        assertFalse(UrlSecurity.isAllowedScheme("file"))
        assertFalse(UrlSecurity.isAllowedScheme("ftp"))
        assertFalse(UrlSecurity.isAllowedScheme("javascript"))
        assertFalse(UrlSecurity.isAllowedScheme("content"))
    }

    @Test
    fun `blocks local single-label and private hostnames`() {
        val blocked = listOf(
            "localhost",
            "LOCALHOST",
            "api.localhost",
            "printer.local",
            "service.internal",
            "router",
            "intranet",
            "foo.localdomain",
            "device.home.arpa",
        )
        blocked.forEach { host ->
            assertTrue("expected $host to be blocked", UrlSecurity.isBlockedHostname(host))
        }
    }

    @Test
    fun `allows public hostnames and public IP literals`() {
        val allowed = listOf("github.com", "api.github.com", "example.org", "8.8.8.8", "2001:4860:4860::8888")
        allowed.forEach { host ->
            assertFalse("expected $host to be allowed", UrlSecurity.isBlockedHostname(host))
        }
    }

    @Test
    fun `blocks loopback private link-local and reserved addresses`() {
        val blocked = listOf(
            "127.0.0.1",
            "127.255.255.254",
            "10.0.0.1",
            "172.16.0.1",
            "172.31.255.255",
            "192.168.1.10",
            "169.254.169.254",
            "100.64.0.1",
            "100.127.255.254",
            "0.0.0.0",
            "192.0.0.1",
            "192.0.2.1",
            "198.18.0.1",
            "198.51.100.1",
            "203.0.113.1",
            "224.0.0.1",
            "240.0.0.1",
            "255.255.255.255",
            "::1",
            "::",
            "fc00::1",
            "fd12:3456:789a::1",
            "fe80::1",
            "ff02::1",
            "::ffff:127.0.0.1",
            "::ffff:192.168.1.1",
            "2002:7f00:1::1",
            "64:ff9b::a00:1",
        )
        blocked.forEach { literal ->
            val address = UrlSecurity.parseLiteralAddress(literal)
            assertNotNull("expected $literal to parse", address)
            assertTrue("expected $literal to be blocked", UrlSecurity.isBlockedAddress(address!!))
        }
    }

    @Test
    fun `blocks documentation and other special-purpose IPv6 ranges`() {
        val blocked = listOf(
            "::",
            "::1",
            "::8.8.8.8",
            "0:0:0:0:0:0:0:1",
            "fe80::1",
            "fe80:0:0:0:0:0:0:1",
            "fe80::1%wlan0",
            "fc00::1",
            "fd00::1",
            "FDFF:FFFF:FFFF:FFFF:FFFF:FFFF:FFFF:FFFF",
            "ff02::1",
            "ff00::1",
            "fec0::1",
            "2001:db8::1",
            "2001:0DB8:0000:0000:0000:0000:0000:0001",
            "2001::1",
            "2001:1::1",
            "2001:2::1",
            "2001:10::1",
            "2001:20::1",
            "2002::1",
            "2002:c000:0201::1",
            "3fff::1",
            "3fff:0fff:ffff:ffff:ffff:ffff:ffff:ffff",
            "5f00::1",
            "100::1",
            "100:0:0:1::1",
            "64:ff9b:1::1",
            "::ffff:0:127.0.0.1",
            "::ffff:0:10.0.0.1",
        )
        blocked.forEach { literal ->
            val address = UrlSecurity.parseLiteralAddress(literal)
            assertNotNull("expected $literal to parse", address)
            assertTrue("expected $literal to be blocked", UrlSecurity.isBlockedAddress(address!!))
        }
    }

    @Test
    fun `blocks IPv4-mapped IPv6 addresses with private IPv4 in any notation`() {
        val blocked = listOf(
            "::ffff:127.0.0.1",
            "::ffff:10.0.0.1",
            "::ffff:172.16.0.1",
            "::ffff:192.168.1.1",
            "::ffff:169.254.169.254",
            "::FFFF:7F00:1",
            "0:0:0:0:0:ffff:a00:1",
            "0000:0000:0000:0000:0000:ffff:c0a8:0101",
        )
        blocked.forEach { literal ->
            val address = UrlSecurity.parseLiteralAddress(literal)
            assertNotNull("expected $literal to parse", address)
            assertTrue("expected $literal to be blocked", UrlSecurity.isBlockedAddress(address!!))
        }
    }

    @Test
    fun `allows public IPv4-mapped and NAT64 addresses`() {
        val allowed = listOf(
            "::ffff:8.8.8.8",
            "64:ff9b::8.8.8.8",
            "2620:4f:8000::1",
            "2620:4f:8000:ffff:ffff:ffff:ffff:ffff",
            "3fff:1000::1",
        )
        allowed.forEach { literal ->
            val address = UrlSecurity.parseLiteralAddress(literal)
            assertNotNull("expected $literal to parse", address)
            assertFalse("expected $literal to be allowed", UrlSecurity.isBlockedAddress(address!!))
        }
    }

    @Test
    fun `allows public IPv4 and IPv6 addresses`() {
        val allowed = listOf(
            "8.8.8.8",
            "1.1.1.1",
            "93.184.216.34",
            "2606:4700:4700::1111",
            "2001:4860:4860::8888",
            "2a00:1450:4001:81b::200e",
            "2c0f:fb50:4003::1",
        )
        allowed.forEach { literal ->
            val address = UrlSecurity.parseLiteralAddress(literal)
            assertNotNull("expected $literal to parse", address)
            assertFalse("expected $literal to be allowed", UrlSecurity.isBlockedAddress(address!!))
        }
    }

    @Test
    fun `recognizes private literal hosts in parsed URLs`() {
        val url = "http://169.254.169.254/latest/meta-data".toHttpUrl()
        val literal = UrlSecurity.parseLiteralAddress(url.host)

        assertEquals("169.254.169.254", literal?.hostAddress)
        assertTrue(UrlSecurity.isBlockedAddress(literal!!))
    }
}

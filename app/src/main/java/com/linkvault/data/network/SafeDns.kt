package com.linkvault.data.network

import java.net.InetAddress
import java.net.UnknownHostException
import okhttp3.Dns

/**
 * Resolves hostnames and rejects the request when any resolved address points
 * to localhost, a private, link-local or otherwise non-public network.
 * This runs for the initial request as well as for every redirect host.
 */
class SafeDns(
    private val delegate: Dns = Dns.SYSTEM,
    private val addressFilter: HostAddressFilter = HostAddressFilter.BLOCK_INTERNAL,
) : Dns {

    override fun lookup(hostname: String): List<InetAddress> {
        if (UrlSecurity.isBlockedHostname(hostname)) {
            throw UnknownHostException("Blocked host: $hostname")
        }
        val addresses = delegate.lookup(hostname)
        if (addresses.isEmpty()) {
            throw UnknownHostException("No addresses resolved for $hostname")
        }
        val blocked = addresses.firstOrNull { !addressFilter.isAllowed(hostname, it) }
        if (blocked != null) {
            throw UnknownHostException("Blocked address ${blocked.hostAddress} for $hostname")
        }
        return addresses
    }
}

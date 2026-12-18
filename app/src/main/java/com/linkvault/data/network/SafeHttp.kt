package com.linkvault.data.network

import okhttp3.Dns
import okhttp3.OkHttpClient

/** Builds OkHttp clients preconfigured with the SSRF and response-size guards. */
object SafeHttp {

    fun newClientBuilder(
        addressFilter: HostAddressFilter = HostAddressFilter.BLOCK_INTERNAL,
        dns: Dns = Dns.SYSTEM,
        maxResponseBytes: Long = SafeHttpInterceptor.DEFAULT_MAX_RESPONSE_BYTES,
        maxRedirects: Int = SafeHttpInterceptor.MAX_REDIRECTS,
    ): OkHttpClient.Builder = OkHttpClient.Builder()
        .dns(SafeDns(dns, addressFilter))
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(SafeHttpInterceptor(addressFilter, maxResponseBytes, maxRedirects))
}

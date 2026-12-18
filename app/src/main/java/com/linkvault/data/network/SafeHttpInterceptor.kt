package com.linkvault.data.network

import java.io.IOException
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.Source
import okio.buffer

/**
 * Application interceptor that:
 *  - accepts only http/https URLs;
 *  - rejects localhost / local names and private, link-local or reserved IP literals;
 *  - follows redirects manually and re-validates every redirect target before connecting;
 *  - strips Authorization/Cookie headers when a redirect changes origin;
 *  - caps the number of redirects and the number of response body bytes read.
 */
class SafeHttpInterceptor(
    private val addressFilter: HostAddressFilter = HostAddressFilter.BLOCK_INTERNAL,
    private val maxResponseBytes: Long = DEFAULT_MAX_RESPONSE_BYTES,
    private val maxRedirects: Int = MAX_REDIRECTS,
) : Interceptor {

    init {
        require(maxResponseBytes > 0) { "maxResponseBytes must be positive" }
        require(maxRedirects >= 0) { "maxRedirects must not be negative" }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        var redirects = 0
        while (true) {
            validateUrl(request.url)
            val response = chain.proceed(request)
            val location = redirectLocation(response)
            if (location == null) {
                return limitResponse(response)
            }
            if (redirects >= maxRedirects) {
                response.close()
                throw IOException("Too many redirects (max $maxRedirects) for ${request.url}")
            }
            val nextUrl = response.request.url.resolve(location)
                ?: run {
                    response.close()
                    throw IOException("Invalid redirect location: $location")
                }
            val nextRequest = buildRedirectRequest(request, response.code, nextUrl)
            response.close()
            request = nextRequest
            redirects++
        }
    }

    private fun validateUrl(url: HttpUrl) {
        if (!UrlSecurity.isAllowedScheme(url.scheme)) {
            throw IOException("Blocked URL scheme: ${url.scheme}")
        }
        val host = url.host
        if (UrlSecurity.isBlockedHostname(host)) {
            throw IOException("Blocked host: $host")
        }
        val literal = UrlSecurity.parseLiteralAddress(host)
        if (literal != null && !addressFilter.isAllowed(host, literal)) {
            throw IOException("Blocked address: ${literal.hostAddress}")
        }
    }

    private fun redirectLocation(response: Response): String? {
        if (response.code !in REDIRECT_CODES) return null
        return response.header("Location")?.takeIf { it.isNotBlank() }
    }

    private fun buildRedirectRequest(request: Request, statusCode: Int, target: HttpUrl): Request {
        val origin = request.url
        val sameOrigin = origin.scheme == target.scheme &&
            origin.host == target.host &&
            origin.port == target.port
        val switchToGet = statusCode == 303 ||
            ((statusCode == 301 || statusCode == 302) && request.method != "GET" && request.method != "HEAD")
        val builder = request.newBuilder().url(target)
        if (switchToGet) {
            builder.method("GET", null)
                .removeHeader("Content-Length")
                .removeHeader("Content-Type")
                .removeHeader("Transfer-Encoding")
        }
        if (!sameOrigin) {
            builder.removeHeader("Authorization")
            builder.removeHeader("Cookie")
        }
        return builder.build()
    }

    private fun limitResponse(response: Response): Response {
        val body = response.body ?: return response
        if (body.contentLength() > maxResponseBytes) {
            response.close()
            throw IOException("Response exceeds maximum size of $maxResponseBytes bytes")
        }
        return response.newBuilder()
            .body(SizeLimitedResponseBody(body, maxResponseBytes))
            .build()
    }

    companion object {
        const val DEFAULT_MAX_RESPONSE_BYTES = 1L * 1024 * 1024
        const val MAX_REDIRECTS = 10
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    }
}

internal class SizeLimitedResponseBody(
    private val delegate: ResponseBody,
    private val maxBytes: Long,
) : ResponseBody() {

    private var limitedSource: BufferedSource? = null

    override fun contentType(): MediaType? = delegate.contentType()

    override fun contentLength(): Long = delegate.contentLength()

    override fun source(): BufferedSource =
        limitedSource ?: SizeLimitedSource(delegate.source(), maxBytes).buffer().also { limitedSource = it }

    override fun close() = delegate.close()
}

private class SizeLimitedSource(
    delegate: Source,
    private val maxBytes: Long,
) : ForwardingSource(delegate) {

    private var bytesRead = 0L

    override fun read(sink: Buffer, byteCount: Long): Long {
        val remaining = maxBytes - bytesRead
        val toRead = if (remaining < byteCount) remaining + 1 else byteCount
        val read = super.read(sink, toRead)
        if (read == -1L) return -1L
        bytesRead += read
        if (bytesRead > maxBytes) {
            throw IOException("Response exceeds maximum size of $maxBytes bytes")
        }
        return read
    }
}

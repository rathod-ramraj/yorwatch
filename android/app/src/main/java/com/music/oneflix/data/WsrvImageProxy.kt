package com.music.ONEFLIX.data

import coil3.intercept.Interceptor
import coil3.network.httpHeaders
import coil3.request.ErrorResult
import coil3.request.ImageResult
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Routes public remote artwork through wsrv.nl, while retaining direct-load fallback. */
class WsrvImageProxy : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val sourceUrl = request.data as? String ?: return chain.proceed()
        if (request.httpHeaders["Authorization"] != null || request.httpHeaders["Cookie"] != null) {
            return chain.proceed()
        }

        val proxyUrl = proxyUrl(sourceUrl) ?: return chain.proceed()
        val proxied = chain.withRequest(request.newBuilder().data(proxyUrl).build()).proceed()
        return if (proxied is ErrorResult) chain.proceed() else proxied
    }

    companion object {
        private const val QUALITY = 90

        fun proxyUrl(sourceUrl: String): String? {
            val uri = runCatching { URI(sourceUrl) }.getOrNull() ?: return null
            val scheme = uri.scheme?.lowercase() ?: return null
            val host = uri.host?.lowercase() ?: return null
            if (scheme !in setOf("http", "https") || isWsrvHost(host) || isLocalHost(host)) return null
            if (hasSensitiveQuery(uri.rawQuery.orEmpty())) return null

            val encodedUrl = URLEncoder.encode(sourceUrl, StandardCharsets.UTF_8.name())
            return "https://wsrv.nl/?url=$encodedUrl&output=webp&q=$QUALITY"
        }

        private fun isWsrvHost(host: String): Boolean = host == "wsrv.nl" || host.endsWith(".wsrv.nl")

        private fun isLocalHost(host: String): Boolean {
            if (host == "localhost" || host.endsWith(".local") || ':' in host) return true
            val octets = host.split('.').mapNotNull(String::toIntOrNull)
            if (octets.size != 4 || octets.any { it !in 0..255 }) return false
            return octets[0] == 10 || octets[0] == 127 ||
                (octets[0] == 192 && octets[1] == 168) ||
                (octets[0] == 172 && octets[1] in 16..31) ||
                (octets[0] == 169 && octets[1] == 254)
        }

        private fun hasSensitiveQuery(query: String): Boolean =
            SENSITIVE_QUERY_PARAM.containsMatchIn(query)

        private val SENSITIVE_QUERY_PARAM = Regex(
            "(?:^|&)(?:token|access_token|auth|authorization|cookie|sig|signature|api[_-]?key|key|secret|expires|policy|x-amz-[^=]+|x-goog-[^=]+)=",
            RegexOption.IGNORE_CASE,
        )
    }
}

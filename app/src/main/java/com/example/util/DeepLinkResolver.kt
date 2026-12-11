package com.example.util

import android.content.Intent
import android.net.Uri

object DeepLinkResolver {
    const val BASE_URL = "https://cooking-baking.com"
    const val CUSTOM_SCHEME = "cookingbaking"

    val ALLOWED_HOSTS = setOf(
        "cooking-baking.com",
        "www.cooking-baking.com",
    )

    private val CAPTCHA_AND_AUTH_HOSTS = setOf(
        "google.com",
        "www.google.com",
        "accounts.google.com",
        "recaptcha.net",
        "www.recaptcha.net",
        "gstatic.com",
        "www.gstatic.com",
        "challenges.cloudflare.com",
        "hcaptcha.com",
        "newassets.hcaptcha.com",
    )

    fun resolveIntentUrl(intent: Intent?): String {
        if (intent == null) return BASE_URL
        return resolveUri(intent.data)
    }

    fun resolveUri(uri: Uri?): String {
        if (uri == null) return BASE_URL

        val scheme = uri.scheme?.lowercase() ?: return BASE_URL
        return when (scheme) {
            "https", "http" -> {
                val host = uri.host?.lowercase() ?: return BASE_URL
                if (host !in ALLOWED_HOSTS) return BASE_URL
                uri.buildUpon()
                    .scheme("https")
                    .build()
                    .toString()
            }
            CUSTOM_SCHEME -> {
                val hostPart = uri.host?.takeIf { it.isNotBlank() }
                val pathPart = uri.encodedPath?.trimStart('/').orEmpty()
                val combinedPath = listOfNotNull(hostPart, pathPart.takeIf { it.isNotEmpty() })
                    .joinToString("/")
                val builder = Uri.parse(BASE_URL).buildUpon()
                if (combinedPath.isNotEmpty()) {
                    builder.appendEncodedPath(combinedPath)
                }
                if (!uri.encodedQuery.isNullOrEmpty()) {
                    builder.encodedQuery(uri.encodedQuery)
                }
                if (!uri.encodedFragment.isNullOrEmpty()) {
                    builder.encodedFragment(uri.encodedFragment)
                }
                builder.build().toString()
            }
            else -> BASE_URL
        }
    }

    fun hasSupportedDeepLink(intent: Intent?): Boolean {
        val uri = intent?.data ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        return when (scheme) {
            "https", "http" -> uri.host?.lowercase() in ALLOWED_HOSTS
            CUSTOM_SCHEME -> true
            else -> false
        }
    }

    fun isInternalHost(uri: Uri?): Boolean {
        val host = uri?.host?.lowercase() ?: return false
        return host in ALLOWED_HOSTS
    }

    fun isCaptchaOrAuthHost(uri: Uri?): Boolean {
        val host = uri?.host?.lowercase() ?: return false
        return host in CAPTCHA_AND_AUTH_HOSTS ||
            CAPTCHA_AND_AUTH_HOSTS.any { host.endsWith(".$it") }
    }
}

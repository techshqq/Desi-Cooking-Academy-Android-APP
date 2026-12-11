package com.example.browser

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.trusted.TrustedWebActivityIntentBuilder
import androidx.core.content.ContextCompat
import com.example.R
import com.google.androidbrowserhelper.trusted.QualityEnforcer
import com.google.androidbrowserhelper.trusted.TwaLauncher
import com.google.androidbrowserhelper.trusted.TwaProviderPicker
import java.security.MessageDigest

data class TwaCapabilityStatus(
    val providerPackage: String?,
    val launchModeLabel: String,
) {
    val isTwaSupported: Boolean get() = providerPackage != null
}

class TwaBrowserHelper(private val context: Context) {

    private var twaLauncher: TwaLauncher? = null

    fun detectTwaCapability(): TwaCapabilityStatus {
        val action = TwaProviderPicker.pickProvider(context.packageManager)
        val pkg = action.provider ?: CustomTabsClient.getPackageName(context, null)
        val label = when {
            action.provider != null -> "Chrome / TWA Ready"
            pkg != null -> "Custom Tabs Available"
            else -> "In-App WebView Mode"
        }
        return TwaCapabilityStatus(providerPackage = pkg, launchModeLabel = label)
    }

    fun launchTwa(
        url: String,
        onLaunched: () -> Unit = {},
        onFallbackToWebView: (String) -> Unit,
    ) {
        val capability = detectTwaCapability()
        if (!capability.isTwaSupported) {
            onFallbackToWebView(url)
            return
        }

        val launcher = twaLauncher ?: TwaLauncher(context).also { twaLauncher = it }
        val toolbarColor = ContextCompat.getColor(context, R.color.terracotta)
        val navBarColor = ContextCompat.getColor(context, R.color.warm_cream)

        val colorParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(toolbarColor)
            .setNavigationBarColor(navBarColor)
            .setNavigationBarDividerColor(navBarColor)
            .build()

        val twaBuilder = TrustedWebActivityIntentBuilder(Uri.parse(url))
            .setDefaultColorSchemeParams(colorParams)
            .setAdditionalTrustedOrigins(
                listOf(
                    "https://cooking-baking.com",
                    "https://www.cooking-baking.com",
                )
            )

        val fallbackStrategy = TwaLauncher.FallbackStrategy { _, _, _, completionCallback ->
            completionCallback?.run()
            onFallbackToWebView(url)
        }

        runCatching {
            launcher.launch(
                twaBuilder,
                QualityEnforcer(),
                null,
                { onLaunched() },
                fallbackStrategy,
            )
        }.onFailure {
            onFallbackToWebView(url)
        }
    }

    fun openExternalUrl(url: String) {
        val uri = Uri.parse(url)
        val toolbarColor = ContextCompat.getColor(context, R.color.terracotta)
        val customTabsIntent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(
                CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(toolbarColor)
                    .build()
            )
            .setShowTitle(true)
            .build()

        runCatching {
            customTabsIntent.launchUrl(context, uri)
        }.onFailure {
            val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(viewIntent) }
        }
    }

    fun destroy() {
        twaLauncher?.destroy()
        twaLauncher = null
    }

    companion object {
        @Suppress("DEPRECATION")
        fun getSigningSha256Fingerprint(context: Context): String {
            return runCatching {
                val pm = context.packageManager
                val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val info = pm.getPackageInfo(
                        context.packageName,
                        PackageManager.GET_SIGNING_CERTIFICATES,
                    )
                    val signingInfo = info.signingInfo ?: return "Unavailable"
                    if (signingInfo.hasMultipleSigners()) {
                        signingInfo.apkContentsSigners
                    } else {
                        signingInfo.signingCertificateHistory
                    }
                } else {
                    pm.getPackageInfo(
                        context.packageName,
                        PackageManager.GET_SIGNATURES,
                    ).signatures
                }
                val cert = signatures?.firstOrNull()?.toByteArray() ?: return "Unavailable"
                val digest = MessageDigest.getInstance("SHA-256").digest(cert)
                digest.joinToString(":") { "%02X".format(it) }
            }.getOrDefault("Unavailable")
        }
    }
}

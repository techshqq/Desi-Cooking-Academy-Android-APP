package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.TwaBrowserHelper
import com.example.ui.CookingViewModel
import com.example.ui.components.FullScreenWebApp
import com.example.ui.theme.CookingAndBakingTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CookingViewModel by viewModels()
    private lateinit var twaHelper: TwaBrowserHelper

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.markNotificationPrompted()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        twaHelper = TwaBrowserHelper(this)
        viewModel.handleIncomingIntent(intent, isColdStart = true)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settingsLoaded) {
                if (!uiState.settingsLoaded) return@LaunchedEffect

                val needsPrompt =
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED &&
                        !uiState.hasPromptedNotification

                if (needsPrompt) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            CookingAndBakingTheme {
                FullScreenWebApp(
                    uiState = uiState,
                    onOpenExternalUrl = { url -> twaHelper.openExternalUrl(url) },
                    onProgressChanged = viewModel::onWebProgressChanged,
                    onPageStarted = viewModel::onWebPageStarted,
                    onPageUpdated = viewModel::onWebPageUpdated,
                    onPageFinished = viewModel::onWebPageFinished,
                    onWebError = viewModel::onWebError,
                    onRetry = viewModel::clearWebError,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingIntent(intent, isColdStart = false)
    }

    override fun onDestroy() {
        twaHelper.destroy()
        super.onDestroy()
    }
}

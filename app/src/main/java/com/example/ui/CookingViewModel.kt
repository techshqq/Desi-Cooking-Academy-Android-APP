package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.util.DeepLinkResolver
import com.example.util.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CookingUiState(
    val targetUrl: String = DeepLinkResolver.BASE_URL,
    val deepLinkNonce: Long = 0L,
    val currentBrowserUrl: String = DeepLinkResolver.BASE_URL,
    val loadProgress: Int = 0,
    val isPageLoading: Boolean = true,
    val hasFinishedFirstLoad: Boolean = false,
    val canGoBack: Boolean = false,
    val webErrorMessage: String? = null,
    val isOnline: Boolean = true,
    val hasPromptedNotification: Boolean = false,
    val settingsLoaded: Boolean = false,
)

class CookingViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = AppPreferences(application)
    private val networkMonitor = NetworkMonitor(application)

    private val _uiState = MutableStateFlow(CookingUiState())
    val uiState: StateFlow<CookingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                _uiState.update { state ->
                    state.copy(
                        hasPromptedNotification = settings.hasPromptedNotification,
                        settingsLoaded = true,
                    )
                }
            }
        }
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { state ->
                    state.copy(
                        isOnline = online,
                        webErrorMessage = if (online) state.webErrorMessage else state.webErrorMessage,
                    )
                }
            }
        }
    }

    fun handleIncomingIntent(intent: Intent?, isColdStart: Boolean) {
        val resolvedUrl = DeepLinkResolver.resolveIntentUrl(intent)
        val isDeepLink = DeepLinkResolver.hasSupportedDeepLink(intent)
        if (isDeepLink || isColdStart) {
            _uiState.update { state ->
                state.copy(
                    targetUrl = resolvedUrl,
                    deepLinkNonce = if (isDeepLink) state.deepLinkNonce + 1L else state.deepLinkNonce,
                    currentBrowserUrl = resolvedUrl,
                    webErrorMessage = null,
                )
            }
        }
    }

    fun markNotificationPrompted() {
        viewModelScope.launch {
            preferences.markNotificationPrompted()
        }
    }

    fun onWebProgressChanged(progress: Int) {
        _uiState.update {
            it.copy(
                loadProgress = progress,
                isPageLoading = progress in 1..99,
            )
        }
    }

    fun onWebPageStarted(url: String?) {
        _uiState.update { state ->
            state.copy(
                currentBrowserUrl = url?.takeIf { it.isNotBlank() } ?: state.currentBrowserUrl,
                isPageLoading = true,
                webErrorMessage = null,
            )
        }
    }

    fun onWebPageUpdated(url: String?, canGoBack: Boolean) {
        _uiState.update { state ->
            state.copy(
                currentBrowserUrl = url?.takeIf { it.isNotBlank() } ?: state.currentBrowserUrl,
                canGoBack = canGoBack,
            )
        }
    }

    fun onWebPageFinished(canGoBack: Boolean) {
        _uiState.update { state ->
            state.copy(
                isPageLoading = false,
                loadProgress = 100,
                hasFinishedFirstLoad = true,
                canGoBack = canGoBack,
            )
        }
    }

    fun onWebError(message: String) {
        _uiState.update { state ->
            state.copy(
                isPageLoading = false,
                hasFinishedFirstLoad = true,
                webErrorMessage = message,
            )
        }
    }

    fun clearWebError() {
        _uiState.update { it.copy(webErrorMessage = null) }
    }
}

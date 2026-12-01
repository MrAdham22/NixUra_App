package com.adhamelgendy.nixura.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adhamelgendy.nixura.domain.analytics.UsageStats
import com.adhamelgendy.nixura.domain.model.AppSettings
import com.adhamelgendy.nixura.domain.model.DigitStyle
import com.adhamelgendy.nixura.domain.review.OpenStoreListingUseCase
import com.adhamelgendy.nixura.domain.usecase.ClearAllDataUseCase
import com.adhamelgendy.nixura.domain.usecase.ObserveSettingsUseCase
import com.adhamelgendy.nixura.domain.usecase.UpdateSettingsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    /** False until the first read from storage, so the app does not flash the wrong theme. */
    val loaded: Boolean = false,
    val errorMessage: String? = null,
)

class SettingsViewModel(
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val clearAllData: ClearAllDataUseCase,
    private val usageStats: UsageStats,
    private val openStoreListing: OpenStoreListingUseCase,
) : ViewModel() {

    private val transient = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(observeSettings(), transient) { settings, error ->
        SettingsUiState(settings = settings, loaded = true, errorMessage = error)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun onDarkTheme(enabled: Boolean) = update { it.copy(darkTheme = enabled, followSystemTheme = false) }
    fun onFollowSystemTheme() = update { it.copy(followSystemTheme = true) }

    fun onNotifications(enabled: Boolean) = update { it.copy(notificationsEnabled = enabled) }

    fun onUsageStats(enabled: Boolean) {
        usageStats.setCollectionEnabled(enabled)
        update { it.copy(usageStatsEnabled = enabled) }
    }

    /** The real AI coach: the user's consent to send messages and habit data to online AI services. */
    fun onAiCoach(enabled: Boolean) = update { it.copy(aiCoachConsent = enabled) }

    fun onCheckInMinutes(minutes: Int) = update { it.copy(dailyCheckInMinutes = minutes) }

    fun onLanguage(code: String) = update { it.copy(languageCode = code) }

    fun onDigits(style: DigitStyle) = update { it.copy(digitStyle = style) }

    /** "Rate NixUra": opens the store page; after that the app stops showing the rating card by itself. */
    fun onRateApp() {
        viewModelScope.launch { runCatching { openStoreListing() } }
    }

    fun onGuideFinished() = update { it.copy(guideCompleted = true) }

    fun onReplayGuide() = update { it.copy(guideCompleted = false) }

    fun onEraseAllData() {
        viewModelScope.launch {
            clearAllData().onFailure { e -> transient.value = e.message ?: "Could not erase data" }
        }
    }

    fun onDismissError() {
        transient.value = null
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            updateSettings(transform).onFailure { e -> transient.value = e.message ?: "Could not save settings" }
        }
    }
}

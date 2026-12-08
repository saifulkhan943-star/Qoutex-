package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.OverlayRuntimeStatus
import com.example.data.PanelPreferencesRepository
import com.example.data.PanelRuntimeState
import com.example.data.PanelSettings
import com.example.service.FloatingPanelService
import com.example.util.LocaleHelper
import com.example.util.PackageValidationResult
import com.example.util.PackageValidator
import com.example.util.PermissionHelper
import com.example.util.PermissionSnapshot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PackageInputError {
    NONE,
    EMPTY,
    INVALID_FORMAT
}

data class DashboardUiState(
    val settings: PanelSettings = PanelSettings(),
    val runtime: OverlayRuntimeStatus = OverlayRuntimeStatus(),
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val packageInput: String = "",
    val packageInputDirty: Boolean = false,
    val packageError: PackageInputError = PackageInputError.NONE
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PanelPreferencesRepository(application.applicationContext)

    private val permissionsFlow = MutableStateFlow(PermissionHelper.snapshot(application))
    private val packageInputFlow = MutableStateFlow("")
    private val packageDirtyFlow = MutableStateFlow(false)
    private val packageErrorFlow = MutableStateFlow(PackageInputError.NONE)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.settingsFlow,
        PanelRuntimeState.status,
        permissionsFlow,
        packageInputFlow,
        packageDirtyFlow,
        packageErrorFlow
    ) { values ->
        val settings = values[0] as PanelSettings
        val runtime = values[1] as OverlayRuntimeStatus
        val permissions = values[2] as PermissionSnapshot
        val draftInput = values[3] as String
        val isDirty = values[4] as Boolean
        val pkgError = values[5] as PackageInputError

        val effectiveInput = if (isDirty) draftInput else settings.targetPackageName
        DashboardUiState(
            settings = settings,
            runtime = runtime,
            permissions = permissions,
            packageInput = effectiveInput,
            packageInputDirty = isDirty,
            packageError = pkgError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(
            permissions = PermissionHelper.snapshot(application)
        )
    )

    fun refreshPermissions() {
        permissionsFlow.value = PermissionHelper.snapshot(getApplication())
    }

    fun onPackageInputChanged(value: String) {
        packageDirtyFlow.value = true
        packageInputFlow.value = value
        packageErrorFlow.value = PackageInputError.NONE
    }

    fun savePackageName(): Boolean {
        val candidate = if (packageDirtyFlow.value) {
            packageInputFlow.value
        } else {
            uiState.value.settings.targetPackageName
        }

        return when (val result = PackageValidator.validate(candidate)) {
            PackageValidationResult.Empty -> {
                packageErrorFlow.value = PackageInputError.EMPTY
                false
            }
            PackageValidationResult.InvalidFormat -> {
                packageErrorFlow.value = PackageInputError.INVALID_FORMAT
                false
            }
            is PackageValidationResult.Valid -> {
                viewModelScope.launch {
                    repository.setTargetPackageName(result.normalizedPackage)
                    packageDirtyFlow.value = false
                    packageInputFlow.value = result.normalizedPackage
                    packageErrorFlow.value = PackageInputError.NONE
                    emitLocalizedSnackbar(R.string.snackbar_package_saved)
                }
                true
            }
        }
    }

    fun clearPackageName() {
        viewModelScope.launch {
            repository.setTargetPackageName("")
            packageDirtyFlow.value = false
            packageInputFlow.value = ""
            packageErrorFlow.value = PackageInputError.NONE
        }
    }

    fun setAutoRepeatTimer(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoRepeatTimer(enabled)
        }
    }

    fun setPreviewEverywhere(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPreviewEverywhere(enabled)
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.settings.languageCode == "bn") "en" else "bn"
        viewModelScope.launch {
            repository.setLanguageCode(next)
        }
    }

    fun startFloatingPanel() {
        refreshPermissions()
        val state = uiState.value
        val context = getApplication<Application>()

        if (!state.permissions.hasOverlay) {
            emitLocalizedSnackbar(R.string.snackbar_missing_overlay)
            return
        }

        if (!state.settings.previewEverywhere && !state.permissions.hasUsageAccess) {
            emitLocalizedSnackbar(R.string.snackbar_missing_usage)
            return
        }

        val currentInput = state.packageInput.trim()
        if (!state.settings.previewEverywhere) {
            when (val validation = PackageValidator.validate(currentInput)) {
                PackageValidationResult.Empty -> {
                    packageErrorFlow.value = PackageInputError.EMPTY
                    emitLocalizedSnackbar(R.string.snackbar_missing_package)
                    return
                }
                PackageValidationResult.InvalidFormat -> {
                    packageErrorFlow.value = PackageInputError.INVALID_FORMAT
                    emitLocalizedSnackbar(R.string.snackbar_missing_package)
                    return
                }
                is PackageValidationResult.Valid -> {
                    if (validation.normalizedPackage != state.settings.targetPackageName || state.packageInputDirty) {
                        viewModelScope.launch {
                            repository.setTargetPackageName(validation.normalizedPackage)
                            packageDirtyFlow.value = false
                            packageInputFlow.value = validation.normalizedPackage
                        }
                    }
                }
            }
        } else if (currentInput.isNotEmpty()) {
            val validation = PackageValidator.validate(currentInput)
            if (validation is PackageValidationResult.Valid &&
                validation.normalizedPackage != state.settings.targetPackageName
            ) {
                viewModelScope.launch {
                    repository.setTargetPackageName(validation.normalizedPackage)
                    packageDirtyFlow.value = false
                    packageInputFlow.value = validation.normalizedPackage
                }
            }
        }

        FloatingPanelService.start(context)
        emitLocalizedSnackbar(R.string.snackbar_service_started)
    }

    fun stopFloatingPanel() {
        FloatingPanelService.stop(getApplication())
        emitLocalizedSnackbar(R.string.snackbar_service_stopped)
    }

    fun resetTimer() {
        FloatingPanelService.resetTimer(getApplication())
    }

    private fun emitLocalizedSnackbar(stringRes: Int) {
        val localized = LocaleHelper.localizedContext(
            getApplication(),
            uiState.value.settings.languageCode
        )
        _snackbarEvents.tryEmit(localized.getString(stringRes))
    }
}

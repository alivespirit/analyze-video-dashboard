package com.spoglyadayko.dashboard.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spoglyadayko.dashboard.data.api.CameraStatus
import com.spoglyadayko.dashboard.data.api.DashboardApi
import com.spoglyadayko.dashboard.data.api.TodayVideosResponse
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class TodayUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val data: TodayVideosResponse? = null,
    // Current camera reachability (independent of the selected day); null = unknown / not monitored.
    val camera: CameraStatus? = null,
)

class TodayViewModel(private val api: DashboardApi) : ViewModel() {

    private val _uiState = MutableStateFlow(TodayUiState())
    val uiState: StateFlow<TodayUiState> = _uiState
    private var currentDay: String? = null

    init {
        load(null)
    }

    fun load(day: String?) {
        currentDay = day
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            // Camera status is best-effort: an older master without /api/camera just shows no banner.
            val camera = async { runCatching { api.getCamera().camera }.getOrNull() }
            try {
                val data = api.getTodayVideos(day = day)
                _uiState.value = TodayUiState(loading = false, data = data, camera = camera.await())
            } catch (e: Exception) {
                _uiState.value = TodayUiState(loading = false, error = e.message ?: "Unknown error", camera = camera.await())
            }
        }
    }

    fun refresh() {
        load(currentDay)
    }
}

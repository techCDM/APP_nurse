package com.example.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.config.AppConfig
import com.example.data.ErrorRepository
import com.example.data.model.DataSummary
import com.example.data.model.ErrorGuideItem
import com.example.data.model.NoticeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * [파일 역할]
 * 홈 대시보드 화면(`HomeScreen`)이 보여줄 데이터 상태(공지, 자주 찾는 에러 TOP, 업데이트 현황)를
 * `ErrorRepository`에서 불러와 관리합니다.
 *
 * [수정할 때 건드려야 할 곳]
 * - 표시할 TOP 에러 개수 조정: `config/AppConfig.kt`의 `HOME_TOP_ERROR_LIMIT`
 * - 공지 내용 수정: `config/AppConfig.kt`의 `NOTICE_BANNER_*`
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val notice: NoticeInfo,
    val summary: DataSummary = DataSummary(0, 0, "-", "로딩 중"),
    val topErrors: List<ErrorGuideItem> = emptyList(),
    val statusMessage: String? = null
)

class HomeViewModel(
    private val repository: ErrorRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(notice = repository.getNoticeInfo())
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, statusMessage = null)
            val allErrors = repository.getAllErrors()
            val summary = repository.getSummary()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                notice = repository.getNoticeInfo(),
                summary = summary,
                topErrors = allErrors.take(AppConfig.HOME_TOP_ERROR_LIMIT)
            )
        }
    }

    fun syncData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, statusMessage = null)
            val result = repository.syncFromSource()
            val allErrors = repository.getAllErrors()
            result.onSuccess { summary ->
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    summary = summary,
                    topErrors = allErrors.take(AppConfig.HOME_TOP_ERROR_LIMIT),
                    statusMessage = "최신 자료 동기화 완료 (${summary.totalCount}건)"
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    statusMessage = "동기화 실패: ${err.localizedMessage ?: "네트워크를 확인해 주세요."}"
                )
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    class Factory(private val repository: ErrorRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}

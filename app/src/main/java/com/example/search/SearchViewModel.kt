package com.example.search

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.config.AppConfig
import com.example.data.ErrorRepository
import com.example.data.ai.GeminiErrorAssistant
import com.example.data.model.ErrorGuideItem
import com.example.data.model.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * [파일 역할]
 * 에러코드 Q&A 검색 화면(`SearchScreen`)의 핵심 규칙을 담당합니다.
 *
 * [검색 우선순위 — Gemini API 429 과호출 방지 핵심]
 * 1순위: 로컬 JSON/DB 캐시(`ErrorRepository`)를 먼저 조회합니다.
 * 2순위: 일치하는 로컬 자료가 **0건**이고 검색어가 입력되어 있을 때만 "AI 답변 요청" 버튼을 활성화합니다.
 * 또한 연속 터치를 막기 위해 `AppConfig.AI_REQUEST_COOLDOWN_MS` 대기 시간을 적용합니다.
 *
 * [수정할 때 건드려야 할 곳]
 * 기종 목록 추가: `config/AppConfig.kt`의 `SUPPORTED_MODELS`
 * 쿨다운 시간 조정: `config/AppConfig.kt`의 `AI_REQUEST_COOLDOWN_MS`
 */
private const val TAG = "SearchViewModel"

sealed interface AiAnswerUiState {
    data object Idle : AiAnswerUiState
    data object Loading : AiAnswerUiState
    data class Streaming(val text: String) : AiAnswerUiState
    data class Success(val text: String) : AiAnswerUiState
    data class Error(val message: String) : AiAnswerUiState
}

data class SearchUiState(
    val selectedModel: String = AppConfig.SUPPORTED_MODELS.first(),
    val query: String = "",
    val isSearchingLocal: Boolean = false,
    val localResults: List<ErrorGuideItem> = emptyList(),
    val hasSearched: Boolean = false,
    val aiState: AiAnswerUiState = AiAnswerUiState.Idle,
    val aiCooldownSeconds: Int = 0
) {
    /** 로컬 검색 결과가 없고 검색어가 비어있지 않을 때만 AI 요청 버튼을 활성화합니다. */
    val canRequestAi: Boolean
        get() = hasSearched &&
            query.isNotBlank() &&
            !isSearchingLocal &&
            localResults.isEmpty() &&
            aiState !is AiAnswerUiState.Loading &&
            aiState !is AiAnswerUiState.Streaming &&
            aiCooldownSeconds == 0
}

class SearchViewModel(
    private val repository: ErrorRepository,
    private val aiAssistant: GeminiErrorAssistant = GeminiErrorAssistant()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var aiJob: Job? = null
    private var cooldownJob: Job? = null

    init {
        executeLocalSearch(model = AppConfig.SUPPORTED_MODELS.first(), query = "")
    }

    fun selectModel(model: String) {
        if (_uiState.value.selectedModel == model) return
        _uiState.value = _uiState.value.copy(
            selectedModel = model,
            aiState = AiAnswerUiState.Idle
        )
        executeLocalSearch(model = model, query = _uiState.value.query)
    }

    fun updateQuery(newQuery: String) {
        _uiState.value = _uiState.value.copy(
            query = newQuery,
            aiState = AiAnswerUiState.Idle
        )
        executeLocalSearch(model = _uiState.value.selectedModel, query = newQuery)
    }

    fun clearQuery() {
        updateQuery("")
    }

    /**
     * 외부 화면에서 돌아왔을 때나 동기화 후 로컬 캐시를 다시 조회합니다.
     */
    fun refreshLocalResults() {
        executeLocalSearch(model = _uiState.value.selectedModel, query = _uiState.value.query)
    }

    private fun executeLocalSearch(model: String, query: String) {
        searchJob?.cancel()
        aiJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearchingLocal = true)
            val hits = repository.searchErrors(model = model, query = query)
            _uiState.value = _uiState.value.copy(
                isSearchingLocal = false,
                localResults = hits,
                hasSearched = true
            )
        }
    }

    /**
     * 로컬 검색 결과가 0건일 때만 실제로 Firebase AI Logic(Gemini)을 호출합니다.
     */
    fun requestAiAnswer(role: UserRole) {
        val snapshot = _uiState.value
        if (!snapshot.canRequestAi) {
            return
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiState = AiAnswerUiState.Loading)
            try {
                var finalText = ""
                aiAssistant.askErrorGuideStream(
                    modelName = snapshot.selectedModel,
                    query = snapshot.query.trim(),
                    role = role
                ).collect { accumulated ->
                    finalText = accumulated
                    _uiState.value = _uiState.value.copy(
                        aiState = AiAnswerUiState.Streaming(accumulated)
                    )
                }

                if (finalText.isNotBlank()) {
                    _uiState.value = _uiState.value.copy(
                        aiState = AiAnswerUiState.Success(finalText)
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        aiState = AiAnswerUiState.Error("AI가 빈 답변을 반환했습니다. 검색어를 다시 확인해 주세요.")
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _uiState.value = _uiState.value.copy(
                    aiState = AiAnswerUiState.Error("응답 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요.")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI request failed", e)
                _uiState.value = _uiState.value.copy(
                    aiState = AiAnswerUiState.Error(
                        e.localizedMessage ?: "AI 답변 요청에 실패했습니다. 네트워크 연결을 확인해 주세요."
                    )
                )
            } finally {
                startCooldown()
            }
        }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        val totalSeconds = (AppConfig.AI_REQUEST_COOLDOWN_MS / 1000L).toInt().coerceAtLeast(1)
        cooldownJob = viewModelScope.launch {
            for (remaining in totalSeconds downTo 1) {
                _uiState.value = _uiState.value.copy(aiCooldownSeconds = remaining)
                delay(1_000L)
            }
            _uiState.value = _uiState.value.copy(aiCooldownSeconds = 0)
        }
    }

    class Factory(private val repository: ErrorRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(repository) as T
        }
    }
}

package com.example.data.ai

import android.util.Log
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

/**
 * [파일 역할]
 * 로컬 JSON/DB 캐시에 일치하는 에러코드가 **없을 때만** Firebase AI Logic(Gemini)을 호출하여
 * 현장 조치 참고 가이드를 스트리밍으로 받아오는 전담 클래스입니다.
 * API 키가 필요 없으며(App Check 자동 보안), 기본 모델 지연/429 오류 시 경량 모델로 자동 전환합니다.
 *
 * [수정할 때 건드려야 할 곳]
 * AI 답변의 말투나 형식(예: 간호사용/엔지니어용 강조 항목)을 바꾸고 싶다면
 * `SYSTEM_PROMPT` 문구만 수정하세요.
 */
private const val TAG = "GeminiErrorAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private const val SYSTEM_PROMPT = """
당신은 병원 인공신장실의 혈액투석 장비(5008S, 6008, 4008 등) 트러블슈팅 보조 도우미입니다.
앱 내 로컬 매뉴얼에 아직 등록되지 않은 에러코드 또는 증상 문의에만 답변합니다.

답변 원칙:
1. 한국어로 간결하고 현장 친화적으로 작성하세요.
2. 반드시 다음 4개 소제목으로 구성하세요:
   - [가능한 주요 원인]
   - [즉시 확인 사항 (안전 우선)]
   - [단계별 점검 방법]
   - [엔지니어 에스컬레이션 기준]
3. 확실하지 않은 기종 고유 코드 번호나 제조사 내부 수치를 지어내지 말고, 모를 경우 솔직히 "공식 매뉴얼 확인 필요"라고 적으세요.
4. 환자 안전과 직결되는 경우(혈액누출, 공기유입, 과열 등) 즉시 치료 중단 및 의료진 보고를 최우선으로 안내하세요.
"""

class GeminiErrorAssistant {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(SYSTEM_PROMPT.trimIndent()) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen은 MINIMAL을 지원하지 않으므로 LOW를 사용해 빠르게 응답합니다.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    /**
     * 스트리밍으로 누적 답변 텍스트를 방출합니다.
     * 일시적 오류(429, 503, 타임아웃)가 나면 경량 fallback 모델로 자동 전환합니다.
     */
    fun askErrorGuideStream(
        modelName: String,
        query: String,
        role: UserRole
    ): Flow<String> = flow {
        val roleGuidance = when (role) {
            UserRole.NURSE -> "질문자 역할: 간호사 (임상 현장 1차 안전 확인 및 신속 대응 중심으로 안내)"
            UserRole.ENGINEER -> "질문자 역할: 의공기사/엔지니어 (센서·라인·수질·하드웨어 점검 포인트 중심으로 안내)"
        }
        val prompt = """
            $roleGuidance
            장비 기종 필터: $modelName
            검색어(에러코드 또는 증상): $query

            위 내용은 앱 로컬 매뉴얼에 미등록된 항목입니다.
            공식 매뉴얼 확인 전 참고할 수 있는 안전한 현장 가이드 초안을 작성해 주세요.
        """.trimIndent()

        val accumulated = StringBuilder()
        val succeeded = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
            true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Non-transient AI error", e)
                throw e
            }
            Log.w(TAG, "Primary model transient error; falling back", e)
            false
        }

        if (!succeeded) {
            accumulated.clear()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        }

        if (accumulated.isBlank()) {
            error("AI가 빈 응답을 반환했습니다. 검색어를 더 구체적으로 입력해 주세요.")
        }
    }
}

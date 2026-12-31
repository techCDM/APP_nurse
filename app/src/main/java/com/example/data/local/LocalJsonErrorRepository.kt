package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.config.AppConfig
import com.example.data.ErrorRepository
import com.example.data.model.DataSummary
import com.example.data.model.ErrorGuideItem
import com.example.data.model.NoticeInfo
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * [파일 역할]
 * `ErrorRepository` 인터페이스의 기본 구현체입니다.
 * 1) `AppConfig.REMOTE_ERROR_JSON_URL`이 비어 있으면 `assets/sample_errors.json`을 읽습니다.
 * 2) 나중에 원격 JSON 주소를 입력하면 자동으로 해당 주소를 먼저 받아오고, 실패 시 로컬 캐시로 버팁니다.
 * 3) 읽어온 데이터는 Room DB 캐시에 저장해 빠른 검색과 오프라인 조회를 지원합니다.
 *
 * [수정할 때 건드려야 할 곳]
 * 데이터 출처 URL을 바꾸고 싶다면 이 파일이 아니라 `config/AppConfig.kt`의 `REMOTE_ERROR_JSON_URL`만 수정하세요!
 */
private const val TAG = "LocalJsonErrorRepo"
private const val PREFS_CACHE_META = "error_cache_meta"
private const val KEY_LAST_JSON_HASH = "last_json_hash"

class LocalJsonErrorRepository(
    context: Context,
    private val dao: ErrorCacheDao = ErrorCacheDatabase.getInstance(context).errorDao()
) : ErrorRepository {

    private val appContext = context.applicationContext
    private val initMutex = Mutex()
    private val prefs = appContext.getSharedPreferences(PREFS_CACHE_META, Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listAdapter = moshi.adapter<List<ErrorGuideItem>>(
        Types.newParameterizedType(List::class.java, ErrorGuideItem::class.java)
    )

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var lastSourceLabel: String = "로컬 샘플 JSON + DB 캐시"

    /**
     * 최초 조회 시 로컬 DB가 비어 있거나 JSON 파일 내용이 변경되었으면 자동으로 다시 적재합니다.
     */
    private suspend fun ensureLoaded() {
        initMutex.withLock {
            val localJson = readLocalAssetJson()
            val localHash = localJson.hashCode()
            val savedHash = prefs.getInt(KEY_LAST_JSON_HASH, 0)
            val cachedCount = dao.count()

            if (cachedCount == 0 || (AppConfig.REMOTE_ERROR_JSON_URL.isBlank() && savedHash != localHash)) {
                val parsed = parseJson(localJson)
                if (parsed.isNotEmpty()) {
                    dao.replaceAll(parsed.map { it.toEntity() })
                    prefs.edit().putInt(KEY_LAST_JSON_HASH, localHash).apply()
                    lastSourceLabel = "로컬 샘플 JSON + DB 캐시"
                }
            }
        }
    }

    override suspend fun getAllErrors(): List<ErrorGuideItem> = withContext(Dispatchers.IO) {
        ensureLoaded()
        dao.getAll().map { it.toDomain() }
    }

    override suspend fun searchErrors(model: String, query: String): List<ErrorGuideItem> =
        withContext(Dispatchers.IO) {
            ensureLoaded()
            val allItems = dao.getAll().map { it.toDomain() }
            val normalizedModel = model.trim()
            val normalizedQuery = query.trim().lowercase()
            val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }

            allItems.filter { item ->
                val matchesModel = normalizedModel.isBlank() ||
                    normalizedModel == "전체" ||
                    item.model.equals(normalizedModel, ignoreCase = true)

                if (!matchesModel) return@filter false
                if (tokens.isEmpty()) return@filter true

                val searchableText = buildString {
                    append(item.model).append(' ')
                    append(item.errorCode).append(' ')
                    // "E-101"을 "101"로 검색해도 쉽게 찾도록 하이픈 제거 버전도 포함
                    append(item.errorCode.replace("-", "")).append(' ')
                    append(item.title).append(' ')
                    append(item.summary).append(' ')
                    append(item.steps.joinToString(" "))
                }.lowercase()

                tokens.all { token -> searchableText.contains(token) }
            }
        }

    override suspend fun getErrorById(id: String): ErrorGuideItem? = withContext(Dispatchers.IO) {
        ensureLoaded()
        dao.getById(id)?.toDomain()
    }

    override fun getNoticeInfo(): NoticeInfo = NoticeInfo(
        title = AppConfig.NOTICE_BANNER_TITLE,
        summary = AppConfig.NOTICE_BANNER_SUMMARY,
        url = AppConfig.NOTICE_BOARD_URL,
        updatedAt = AppConfig.NOTICE_UPDATED_AT
    )

    override suspend fun getSummary(): DataSummary = withContext(Dispatchers.IO) {
        val items = getAllErrors()
        buildSummary(items)
    }

    override suspend fun syncFromSource(): Result<DataSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val remoteUrl = AppConfig.REMOTE_ERROR_JSON_URL.trim()
            val jsonText: String
            val sourceName: String

            if (remoteUrl.isNotBlank() && AppConfig.isSafeExternalUrl(remoteUrl)) {
                jsonText = fetchRemoteJson(remoteUrl)
                sourceName = "외부 JSON 연동 + DB 캐시"
            } else {
                jsonText = readLocalAssetJson()
                sourceName = "로컬 샘플 JSON + DB 캐시"
            }

            val parsed = parseJson(jsonText)
            if (parsed.isEmpty()) {
                error("불러온 JSON에 유효한 에러코드 데이터가 없습니다.")
            }

            initMutex.withLock {
                dao.replaceAll(parsed.map { it.toEntity() })
                prefs.edit().putInt(KEY_LAST_JSON_HASH, jsonText.hashCode()).apply()
                lastSourceLabel = sourceName
            }

            buildSummary(parsed)
        }.onFailure { e ->
            Log.e(TAG, "Failed to sync error dataset from source", e)
        }
    }

    private fun readLocalAssetJson(): String {
        return appContext.assets.open(AppConfig.LOCAL_SAMPLE_JSON_ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
    }

    private fun fetchRemoteJson(url: String): String {
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("외부 JSON 응답 오류 (HTTP ${response.code})")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun parseJson(jsonText: String): List<ErrorGuideItem> {
        return try {
            listAdapter.fromJson(jsonText).orEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "JSON parsing failed", e)
            emptyList()
        }
    }

    private fun buildSummary(items: List<ErrorGuideItem>): DataSummary {
        val modelCount = items.map { it.model }.distinct().size
        val latestDate = items.maxOfOrNull { it.updatedAt } ?: "-"
        return DataSummary(
            totalCount = items.size,
            modelCount = modelCount,
            latestUpdatedAt = latestDate,
            sourceLabel = lastSourceLabel
        )
    }
}

package com.example.data

import com.example.data.model.DataSummary
import com.example.data.model.ErrorGuideItem
import com.example.data.model.NoticeInfo

/**
 * [파일 역할]
 * 화면(UI)이 데이터를 어디서 가져오는지 몰라도 동작하도록 분리해 둔 "데이터 연동 약속(인터페이스)"입니다.
 *
 * [수정할 때 건드려야 할 곳]
 * - 지금은 `LocalJsonErrorRepository`가 `assets/sample_errors.json`과 로컬 Room DB를 사용합니다.
 * - 나중에 사내 REST API나 Firebase Firestore로 바꾸고 싶을 때는 이 인터페이스를 구현한 새 클래스만 만들고
 *   `MainActivity.kt`에서 연결 대상만 한 줄 교체하면 모든 화면이 수정 없이 그대로 동작합니다.
 */
interface ErrorRepository {
    /** 로컬 DB 캐시에 저장된(또는 JSON에서 방금 불러온) 전체 에러 목록을 최신 수정일 순으로 반환합니다. */
    suspend fun getAllErrors(): List<ErrorGuideItem>

    /**
     * 기종 필터와 검색어로 로컬 DB 캐시를 우선 조회합니다.
     * @param model "전체", "5008S", "6008", "4008", "기타" 등
     * @param query 에러코드 숫자 또는 증상 키워드 (예: "101", "온도", "누출")
     */
    suspend fun searchErrors(model: String, query: String): List<ErrorGuideItem>

    /** 고유 ID로 단일 에러 가이드 상세 정보를 조회합니다. */
    suspend fun getErrorById(id: String): ErrorGuideItem?

    /** 홈 화면 상단에 표시할 공지사항 정보를 반환합니다. */
    fun getNoticeInfo(): NoticeInfo

    /** 홈 화면 요약 카드에 표시할 데이터 현황 통계를 반환합니다. */
    suspend fun getSummary(): DataSummary

    /**
     * 원본 JSON(로컬 assets 또는 `AppConfig.REMOTE_ERROR_JSON_URL`)에서 데이터를 다시 읽어와
     * 로컬 Room DB 캐시를 최신 상태로 갱신합니다.
     */
    suspend fun syncFromSource(): Result<DataSummary>
}

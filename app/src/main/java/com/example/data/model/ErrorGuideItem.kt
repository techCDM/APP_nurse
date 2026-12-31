package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * [파일 역할]
 * 앱에서 주고받는 핵심 데이터 모델(에러코드 항목, 공지사항, 요약 통계, 사용자 역할)을 정의합니다.
 *
 * [수정할 때 건드려야 할 곳]
 * `assets/sample_errors.json`에 새로운 필드(예: severity, category)를 추가할 때만
 * `ErrorGuideItem`과 Room DB(`ErrorCacheDatabase.kt`)에 같은 이름의 필드를 추가하세요.
 */

@JsonClass(generateAdapter = true)
data class ErrorGuideItem(
    val id: String,
    val model: String,
    val errorCode: String,
    val title: String,
    val summary: String,
    val steps: List<String>,
    val imageUrl: String = "",
    val videoUrl: String = "",
    val updatedAt: String
)

data class NoticeInfo(
    val title: String,
    val summary: String,
    val url: String,
    val updatedAt: String
)

data class DataSummary(
    val totalCount: Int,
    val modelCount: Int,
    val latestUpdatedAt: String,
    val sourceLabel: String
)

enum class UserRole(val label: String, val badgeText: String, val description: String) {
    NURSE(
        label = "간호사",
        badgeText = "RN",
        description = "알람 확인 · 응급 1차 조치 중심"
    ),
    ENGINEER(
        label = "엔지니어",
        badgeText = "BME",
        description = "점검 절차 · 부품/센서 원인 분석"
    )
}

data class UserSession(
    val role: UserRole,
    val displayName: String,
    val isFirebaseLinked: Boolean = false
)

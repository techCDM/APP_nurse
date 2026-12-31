package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * [파일 역할]
 * 앱 전체의 색상 팔레트를 정의합니다. (병원 현장에서 눈이 편안하고 대비가 뚜렷한 Clinical MedTech 컬러)
 *
 * [수정할 때 건드려야 할 곳]
 * 병원 브랜드 컬러를 바꾸고 싶다면 `ClinicalTeal`(메인 색상)과 `TealMist`(보조 연한 배경) 값을 조정하세요.
 */

// 라이트 모드 (주간 병동 · 밝은 조명 최적화)
val ClinicalTeal = Color(0xFF0B6E75)
val ClinicalTealLight = Color(0xFF148891)
val TealMist = Color(0xFFD4F0F2)
val OnTealMist = Color(0xFF04363A)

val SlateSteel = Color(0xFF2E5B75)
val SlateMist = Color(0xFFDCECF5)
val OnSlateMist = Color(0xFF0E2C3E)

val ClinicalAmber = Color(0xFFB85D0A)
val AmberMist = Color(0xFFFFEED9)
val OnAmberMist = Color(0xFF4D2300)

val AlertCrimson = Color(0xFFC62828)
val AlertCrimsonMist = Color(0xFFFDECEC)
val OnAlertCrimsonMist = Color(0xFF5A0B0B)

val LightBackground = Color(0xFFF3F7F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE6EEF2)
val LightOutline = Color(0xFFC6D4DC)
val LightOnSurface = Color(0xFF102027)
val LightOnSurfaceVariant = Color(0xFF475B66)

// 다크 모드 (야간 근무 · 눈부심 감소 최적화)
val DarkTealPrimary = Color(0xFF63D2DA)
val DarkOnTealPrimary = Color(0xFF00363A)
val DarkTealContainer = Color(0xFF0D4D52)
val DarkOnTealContainer = Color(0xFFC6F4F7)

val DarkSlateSecondary = Color(0xFF9AC5E0)
val DarkSlateContainer = Color(0xFF1E3E52)
val DarkOnSlateContainer = Color(0xFFD4E9F7)

val DarkAmberTertiary = Color(0xFFFFBE7A)
val DarkAmberContainer = Color(0xFF593008)
val DarkOnAmberContainer = Color(0xFFFFE2C2)

val DarkBackground = Color(0xFF0D1519)
val DarkSurface = Color(0xFF152026)
val DarkSurfaceVariant = Color(0xFF1E2D35)
val DarkOutline = Color(0xFF394E59)
val DarkOnSurface = Color(0xFFE4EEF2)
val DarkOnSurfaceVariant = Color(0xFFA8BCC7)

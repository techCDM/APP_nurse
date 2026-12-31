package com.example.config

/**
 * [파일 역할]
 * 앱에서 사용하는 모든 외부 주소(URL), 공지사항, 기본 연동 옵션을 한곳에 모아둔 설정 파일입니다.
 *
 * [수정할 때 건드려야 할 곳]
 * 1. 나중에 실제 서버나 Google Drive/GitHub RAW JSON 주소가 생기면 `REMOTE_ERROR_JSON_URL`만 바꾸세요.
 * 2. MS Forms 또는 Google Forms 주소가 준비되면 `REPORT_FORM_URL`에 붙여 넣으세요.
 * 3. 병원/부서 공지사항 웹 페이지가 있다면 `NOTICE_BOARD_URL`과 배너 문구를 수정하세요.
 *
 * 주의: 모든 외부 주소는 보안을 위해 반드시 "https://"로 시작하는 주소만 입력하세요.
 */
object AppConfig {

    // -------------------------------------------------------------------------
    // 1. 에러코드 데이터 연동 설정 (로컬 JSON ↔ 원격 JSON)
    // -------------------------------------------------------------------------

    /**
     * 앱에 기본 포함된 샘플 JSON 파일 이름입니다.
     * 위치: app/src/main/assets/sample_errors.json
     * 앱 코드를 고치지 않고도 이 JSON 파일만 수정하면 앱의 에러 목록이 바뀝니다.
     */
    const val LOCAL_SAMPLE_JSON_ASSET = "sample_errors.json"

    /**
     * [추후 연동용] 외부 서버나 GitHub / Firebase Hosting 등에 올려둔 에러코드 JSON 주소입니다.
     * 비어 있으면("") 앱 내부의 `assets/sample_errors.json`을 읽습니다.
     * 예시: "https://example.com/dialysis/errors.json"
     */
    const val REMOTE_ERROR_JSON_URL = ""

    /**
     * 지원 기종 필터칩 목록입니다.
     * 기종을 추가하거나 이름을 바꿀 때 이 리스트만 수정하면 검색 화면에 자동 반영됩니다.
     */
    val SUPPORTED_MODELS: List<String> = listOf(
        "전체",
        "5008S",
        "6008",
        "4008",
        "기타"
    )

    // -------------------------------------------------------------------------
    // 2. 미등록 자료 제보 및 문의 폼 (외부 MS Forms / Google Forms)
    // -------------------------------------------------------------------------

    /**
     * "미등록 자료 제보 및 문의하기" 화면에서 열릴 외부 설문 폼 주소입니다.
     * MS Forms 또는 Google Forms 공유 링크를 여기에 붙여 넣으세요.
     * 현재는 예시로 Google Forms 안내 페이지가 연결되어 있습니다.
     */
    const val REPORT_FORM_URL = "https://docs.google.com/forms/"

    /**
     * 제보 폼 안내 문구에 표시할 담당 부서/연락처 문구입니다.
     */
    const val SUPPORT_TEAM_LABEL = "의공학과 · 인공신장실 기술지원팀"

    // -------------------------------------------------------------------------
    // 3. 공지사항 배너 설정 (홈 화면 상단)
    // -------------------------------------------------------------------------

    /**
     * 홈 화면 공지 배너의 짧은 제목입니다.
     */
    const val NOTICE_BANNER_TITLE = "2026년 12월 매뉴얼 정기 점검 안내"

    /**
     * 홈 화면 공지 배너의 요약 내용입니다.
     */
    const val NOTICE_BANNER_SUMMARY = "5008S E-101 · 6008 E-312 조치 체크리스트가 현장 피드백에 맞춰 보강되었습니다."

    /**
     * 공지 배너의 [공지 상세] 버튼을 눌렀을 때 열리는 외부 웹 주소입니다.
     * Notion, 사내 포털, Google Docs 공개 링크 등으로 교체하세요.
     */
    const val NOTICE_BOARD_URL = "https://support.google.com/"

    /**
     * 공지 배너에 표시할 업데이트 기준일입니다.
     */
    const val NOTICE_UPDATED_AT = "2026-12-20"

    // -------------------------------------------------------------------------
    // 4. AI 답변 요청 제한 설정 (Gemini API 429 과호출 방지)
    // -------------------------------------------------------------------------

    /**
     * AI 답변을 요청한 뒤 같은 화면에서 다시 요청할 수 있을 때까지의 최소 대기 시간(밀리초)입니다.
     * 연속 터치로 인한 불필요한 API 호출을 막아줍니다. (기본 8초)
     */
    const val AI_REQUEST_COOLDOWN_MS = 8_000L

    /**
     * 홈 화면 [자주 찾는 에러 TOP] 영역에 표시할 최대 개수입니다.
     */
    const val HOME_TOP_ERROR_LIMIT = 4

    /**
     * URL이 안전한 https:// 또는 http:// 형식인지 확인합니다.
     * (잘못된 주소나 보안 위험 주소가 인앱 브라우저에서 열리는 것을 막습니다.)
     */
    fun isSafeExternalUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }
}

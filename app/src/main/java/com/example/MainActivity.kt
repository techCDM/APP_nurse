package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.auth.LocalRoleAuthRepository
import com.example.config.configureAppCheck
import com.example.data.local.LocalJsonErrorRepository
import com.example.ui.navigation.DialysisGuideApp
import com.example.ui.theme.DialysisGuideTheme

/**
 * [파일 역할]
 * 안드로이드 앱이 실행될 때 가장 먼저 시작되는 진입점입니다.
 * 1) Firebase App Check를 초기화합니다 (AI 답변 요청 403 오류 방지 필수).
 * 2) 데이터 저장소(`LocalJsonErrorRepository`)와 로그인 저장소(`LocalRoleAuthRepository`)를 연결합니다.
 * 3) Edge-to-Edge 전체화면과 Material 3 테마를 적용해 앱 화면을 띄웁니다.
 *
 * [수정할 때 건드려야 할 곳]
 * - 나중에 원격 API/Firestore 저장소 구현체를 새로 만들었을 때,
 *   아래 `errorRepository` 또는 `authRepository` 한 줄만 교체하면 앱 전체에 반영됩니다.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: 화면 렌더링이나 ViewModel 생성 전에 반드시 App Check를 먼저 초기화합니다.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val authRepository = LocalRoleAuthRepository(applicationContext)
        val errorRepository = LocalJsonErrorRepository(applicationContext)

        setContent {
            DialysisGuideTheme {
                DialysisGuideApp(
                    authRepository = authRepository,
                    errorRepository = errorRepository
                )
            }
        }
    }
}

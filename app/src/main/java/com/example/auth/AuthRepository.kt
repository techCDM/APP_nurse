package com.example.auth

import android.content.Context
import com.example.data.model.UserRole
import com.example.data.model.UserSession

/**
 * [파일 역할]
 * 로그인 및 사용자 역할(간호사 / 엔지니어) 관리 인터페이스와 임시 로컬 구현체를 담고 있습니다.
 *
 * [수정할 때 건드려야 할 곳]
 * - 현재는 비밀번호 없는 간편 로컬 역할 로그인(`LocalRoleAuthRepository`)으로 동작합니다.
 * - 추후 Firebase Auth(Google 로그인 등)를 붙일 때는 `AuthRepository` 인터페이스를 구현한
 *   새 클래스만 만들어 교체하면 나머지 화면 코드는 손댈 필요가 없습니다.
 */
interface AuthRepository {
    /** 저장된 마지막 로그인 세션을 불러옵니다. 없으면 null을 반환합니다. */
    fun getSavedSession(): UserSession?

    /** 선택한 역할과 표시 이름으로 세션을 저장합니다. */
    fun signInWithRole(role: UserRole, displayName: String): UserSession

    /** 역할 재선택(로그아웃)을 위해 로컬 세션을 비웁니다. */
    fun signOut()
}

private const val PREFS_AUTH = "local_auth_prefs"
private const val KEY_ROLE = "selected_role"
private const val KEY_DISPLAY_NAME = "display_name"

class LocalRoleAuthRepository(context: Context) : AuthRepository {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_AUTH, Context.MODE_PRIVATE)

    override fun getSavedSession(): UserSession? {
        val roleName = prefs.getString(KEY_ROLE, null) ?: return null
        val role = UserRole.entries.firstOrNull { it.name == roleName } ?: return null
        val name = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty()
        return UserSession(
            role = role,
            displayName = name,
            isFirebaseLinked = false
        )
    }

    override fun signInWithRole(role: UserRole, displayName: String): UserSession {
        val cleanName = displayName.trim()
        prefs.edit()
            .putString(KEY_ROLE, role.name)
            .putString(KEY_DISPLAY_NAME, cleanName)
            .apply()
        return UserSession(
            role = role,
            displayName = cleanName,
            isFirebaseLinked = false
        )
    }

    override fun signOut() {
        prefs.edit().clear().apply()
    }
}

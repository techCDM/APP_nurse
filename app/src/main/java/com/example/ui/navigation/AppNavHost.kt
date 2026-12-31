package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.AuthRepository
import com.example.auth.LoginScreen
import com.example.data.ErrorRepository
import com.example.data.model.ErrorGuideItem
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.guide.GuideDetailScreen
import com.example.home.HomeScreen
import com.example.home.HomeViewModel
import com.example.report.ReportScreen
import com.example.search.SearchScreen
import com.example.search.SearchViewModel

/**
 * [파일 역할]
 * 앱의 5개 화면(로그인, 홈, 검색, 가이드 상세, 제보/문의)을 서로 연결하는 내비게이션 허브입니다.
 * 스마트폰에서는 하단 탭 바(`NavigationBar`), 태블릿처럼 넓은 화면에서는 좌측 바(`NavigationRail`)로
 * 자동 전환됩니다.
 *
 * [수정할 때 건드려야 할 곳]
 * 새로운 화면 탭을 추가하려면 `AppRoute` 상수와 `MainTab` 리스트에 한 줄 추가하세요.
 */
object AppRoute {
    const val ROUTE_LOGIN = "login"
    const val ROUTE_HOME = "home"
    const val ROUTE_SEARCH = "search"
    const val ROUTE_REPORT = "report"
    const val ROUTE_GUIDE_DETAIL = "guide_detail/{errorId}"

    fun guideDetail(errorId: String): String = "guide_detail/$errorId"
}

private data class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    MainTab(
        route = AppRoute.ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    MainTab(
        route = AppRoute.ROUTE_SEARCH,
        labelRes = R.string.nav_search,
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
        testTag = "nav_tab_search"
    ),
    MainTab(
        route = AppRoute.ROUTE_REPORT,
        labelRes = R.string.nav_report,
        selectedIcon = Icons.Filled.Feedback,
        unselectedIcon = Icons.Outlined.Feedback,
        testTag = "nav_tab_report"
    )
)

@Composable
fun DialysisGuideApp(
    authRepository: AuthRepository,
    errorRepository: ErrorRepository
) {
    var session by remember { mutableStateOf<UserSession?>(authRepository.getSavedSession()) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showMainNavigation = session != null && currentRoute in MAIN_TABS.map { it.route }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(errorRepository)
    )
    val searchViewModel: SearchViewModel = viewModel(
        factory = SearchViewModel.Factory(errorRepository)
    )

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()

    val navigateToTab: (String) -> Unit = { targetRoute ->
        navController.navigate(targetRoute) {
            popUpTo(AppRoute.ROUTE_HOME) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showMainNavigation && !useNavRail) {
                    NavigationBar {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainNavigation && useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = if (session != null) AppRoute.ROUTE_HOME else AppRoute.ROUTE_LOGIN,
                    modifier = Modifier.weight(1f)
                ) {
                    // 1. 로그인 (역할 선택)
                    composable(AppRoute.ROUTE_LOGIN) {
                        LoginScreen(
                            initialRole = session?.role ?: UserRole.NURSE,
                            initialName = session?.displayName.orEmpty(),
                            onLoginSuccess = { role, name ->
                                val saved = authRepository.signInWithRole(role, name)
                                session = saved
                                navController.navigate(AppRoute.ROUTE_HOME) {
                                    popUpTo(AppRoute.ROUTE_LOGIN) { inclusive = true }
                                }
                            }
                        )
                    }

                    // 2. 홈 대시보드
                    composable(AppRoute.ROUTE_HOME) {
                        val activeSession = session ?: UserSession(UserRole.NURSE, "")
                        HomeScreen(
                            session = activeSession,
                            uiState = homeState,
                            onSyncClick = {
                                homeViewModel.syncData()
                                searchViewModel.refreshLocalResults()
                            },
                            onQuickSearchClick = { navigateToTab(AppRoute.ROUTE_SEARCH) },
                            onErrorItemClick = { item ->
                                navController.navigate(AppRoute.guideDetail(item.id))
                            },
                            onSwitchRoleClick = {
                                navController.navigate(AppRoute.ROUTE_LOGIN)
                            }
                        )
                    }

                    // 3. 에러코드 Q&A 검색
                    composable(AppRoute.ROUTE_SEARCH) {
                        val activeRole = session?.role ?: UserRole.NURSE
                        SearchScreen(
                            role = activeRole,
                            uiState = searchState,
                            onModelSelect = searchViewModel::selectModel,
                            onQueryChange = searchViewModel::updateQuery,
                            onClearQuery = searchViewModel::clearQuery,
                            onErrorItemClick = { item ->
                                navController.navigate(AppRoute.guideDetail(item.id))
                            },
                            onRequestAi = searchViewModel::requestAiAnswer,
                            onReportClick = { navigateToTab(AppRoute.ROUTE_REPORT) }
                        )
                    }

                    // 4. 사진·영상 가이드 상세
                    composable(
                        route = AppRoute.ROUTE_GUIDE_DETAIL,
                        arguments = listOf(
                            navArgument("errorId") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val errorId = entry.arguments?.getString("errorId").orEmpty()
                        var detailItem by remember(errorId) { mutableStateOf<ErrorGuideItem?>(null) }
                        var isLoading by remember(errorId) { mutableStateOf(true) }

                        LaunchedEffect(errorId) {
                            isLoading = true
                            detailItem = errorRepository.getErrorById(errorId)
                            isLoading = false
                        }

                        GuideDetailScreen(
                            item = detailItem,
                            isLoading = isLoading,
                            onBackClick = { navController.popBackStack() },
                            onReportClick = { navigateToTab(AppRoute.ROUTE_REPORT) }
                        )
                    }

                    // 5. 미등록 자료 제보 및 문의
                    composable(AppRoute.ROUTE_REPORT) {
                        ReportScreen()
                    }
                }
            }
        }
    }
}

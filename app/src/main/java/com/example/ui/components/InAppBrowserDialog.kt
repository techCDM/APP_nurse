package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.config.AppConfig

/**
 * [파일 역할]
 * MS Forms / Google Forms, 공지사항 페이지, 참고 영상 링크를 앱 안에서 안전하게 열어주는
 * 공용 인앱 브라우저(WebView) 다이얼로그와 외부 브라우저(Custom Tabs 힌트 포함) 실행 도우미입니다.
 *
 * [수정할 때 건드려야 할 곳]
 * 열릴 주소 자체는 이 파일이 아니라 `config/AppConfig.kt` 또는 `assets/sample_errors.json`에서 바꾸세요.
 */

/**
 * 외부 브라우저(또는 지원 시 Chrome Custom Tabs 스타일)로 안전하게 URL을 엽니다.
 */
fun openInExternalBrowser(context: Context, rawUrl: String): Boolean {
    if (!AppConfig.isSafeExternalUrl(rawUrl)) return false
    return try {
        val uri = Uri.parse(rawUrl.trim())
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            // Custom Tabs를 지원하는 브라우저에서 더 깔끔하게 열리도록 Bundle 힌트를 추가합니다.
            val extras = android.os.Bundle().apply {
                putBinder("android.support.customtabs.extra.SESSION", null)
            }
            putExtras(extras)
            putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", 0xFF0B6E75.toInt())
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppBrowserDialog(
    title: String,
    url: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val safeUrl = url.trim()
    val isValidUrl = AppConfig.isSafeExternalUrl(safeUrl)

    var isLoading by remember(safeUrl) { mutableStateOf(true) }
    var hasError by remember(safeUrl) { mutableStateOf(!isValidUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // 상단 헤더 바
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("inapp_browser_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "닫기"
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = safeUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            hasError = false
                            isLoading = true
                            webViewRef?.reload()
                        },
                        modifier = Modifier.testTag("inapp_browser_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "새로고침"
                        )
                    }
                    IconButton(
                        onClick = { openInExternalBrowser(context, safeUrl) },
                        modifier = Modifier.testTag("inapp_browser_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "외부 브라우저로 열기"
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                if (isLoading && !hasError) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (hasError) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (!isValidUrl) {
                                    "유효한 https:// 주소가 아닙니다.\nAppConfig.kt의 주소를 확인해 주세요."
                                } else {
                                    "페이지를 불러오지 못했습니다.\n네트워크 상태를 확인하거나 외부 브라우저로 열어주세요."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(top = 12.dp, bottom = 20.dp)
                            )
                            if (isValidUrl) {
                                Button(
                                    onClick = { openInExternalBrowser(context, safeUrl) },
                                    modifier = Modifier.testTag("inapp_browser_error_external_button")
                                ) {
                                    Text("외부 브라우저로 열기")
                                }
                            }
                        }
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageStarted(
                                            view: WebView?,
                                            pageUrl: String?,
                                            favicon: Bitmap?
                                        ) {
                                            isLoading = true
                                            hasError = false
                                        }

                                        override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                            isLoading = false
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                isLoading = false
                                                hasError = true
                                            }
                                        }

                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val target = request?.url?.toString().orEmpty()
                                            return if (AppConfig.isSafeExternalUrl(target)) {
                                                false
                                            } else {
                                                true
                                            }
                                        }
                                    }
                                    loadUrl(safeUrl)
                                    webViewRef = this
                                }
                            },
                            update = { view -> webViewRef = view }
                        )
                    }
                }
            }
        }
    }
}

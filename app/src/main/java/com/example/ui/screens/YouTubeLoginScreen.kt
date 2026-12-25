package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.YouTubeAuthStore

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeLoginScreen(
    isRelogin: Boolean = false,
    onLoginSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var hasFinished by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Redirect back to music.youtube.com after login; use AccountChooser when re-logging in
    val loginUrl = remember(isRelogin) {
        if (isRelogin) {
            "https://accounts.google.com/AccountChooser?service=youtube&continue=https://music.youtube.com/"
        } else {
            "https://accounts.google.com/ServiceLogin?service=youtube&continue=https://music.youtube.com/"
        }
    }

    BackHandler(onBack = onBack)

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("YouTube Sign In") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("youtube_login_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("youtube_login_webview"),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false

                            val cookieManager = CookieManager.getInstance()
                            cookieManager.setAcceptCookie(true)
                            cookieManager.setAcceptThirdPartyCookies(this, true)

                            fun tryCaptureCookies(view: WebView?, url: String?) {
                                if (hasFinished || url.isNullOrBlank()) return
                                val host = runCatching { Uri.parse(url).host?.lowercase() }
                                    .getOrNull()
                                    ?: return

                                // Ignore auth/consent intermediary hosts like accounts.youtube.com
                                val isYouTubeAppHost = host == "music.youtube.com" ||
                                    host == "www.youtube.com" ||
                                    host == "m.youtube.com" ||
                                    host == "youtube.com"
                                if (!isYouTubeAppHost) return

                                val mergedCookies = YouTubeAuthStore.mergeCookies(
                                    cookieManager.getCookie("https://youtube.com"),
                                    cookieManager.getCookie("https://www.youtube.com"),
                                    cookieManager.getCookie("https://music.youtube.com")
                                )
                                if (mergedCookies.isBlank()) return

                                // Require SAPISID / __Secure-*PAPISID so SAPISIDHASH succeeds
                                if (YouTubeAuthStore.hasValidSapisid(mergedCookies)) {
                                    hasFinished = true
                                    cookieManager.flush()
                                    YouTubeAuthStore.saveCookies(context, mergedCookies)
                                    view?.post { onLoginSuccess() } ?: post { onLoginSuccess() }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase()
                                    // Keep only http/https redirects inside the WebView; block unsafe schemes
                                    return scheme != "https" && scheme != "http"
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    super.onPageStarted(view, url, favicon)
                                    isLoading = true
                                }

                                override fun doUpdateVisitedHistory(
                                    view: WebView?,
                                    url: String?,
                                    isReload: Boolean
                                ) {
                                    super.doUpdateVisitedHistory(view, url, isReload)
                                    tryCaptureCookies(view, url)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isLoading = false
                                    tryCaptureCookies(view, url)
                                }
                            }
                            loadUrl(loginUrl)
                        }
                    }
                )
            }
        }
    }
}

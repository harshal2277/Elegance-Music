package com.elegance.music.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Message
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.elegance.innertube.YouTube
import com.elegance.music.data.preferences.UserSession
import com.elegance.music.ui.components.MonochromeArtwork
import com.elegance.music.ui.components.MonochromePillButton
import com.elegance.music.ui.theme.LocalMonochrome
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ALLOWED_GOOGLE_HOSTS =
    Regex("""(^|\.)(google|youtube|gstatic|googleusercontent|googleapis|googlevideo)\.[a-z.]+$|^g\.co$""", RegexOption.IGNORE_CASE)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginScreen(
    session: UserSession,
    onAuthenticated: (UserSession) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    val mono = LocalMonochrome.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showWebView by remember { mutableStateOf(!session.isLoggedIn) }
    var isVerifying by remember { mutableStateOf(false) }

    var capturedVisitorData by remember { mutableStateOf(session.visitorData) }
    var capturedDataSyncId by remember { mutableStateOf(session.dataSyncId) }
    var completedAuth by remember { mutableStateOf(false) }

    fun finishLogin(cookie: String) {
        if (completedAuth) return
        completedAuth = true
        isVerifying = true
        scope.launch {
            delay(400L)
            YouTube.cookie = cookie
            YouTube.visitorData = capturedVisitorData.takeIf { it.isNotBlank() }
            YouTube.dataSyncId = capturedDataSyncId.takeIf { it.isNotBlank() }

            val info = YouTube.accountInfo().getOrNull()
            onAuthenticated(
                UserSession(
                    cookie = cookie,
                    visitorData = capturedVisitorData,
                    dataSyncId = capturedDataSyncId,
                    accountName = info?.name ?: "YouTube Account",
                    accountEmail = info?.email.orEmpty(),
                    accountHandle = info?.channelHandle.orEmpty(),
                    avatarUrl = info?.thumbnailUrl.orEmpty(),
                ),
            )
            isVerifying = false
            showWebView = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = mono.inkPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = "YouTube Account",
                style = MaterialTheme.typography.titleLarge,
                color = mono.inkPrimary,
            )
        }

        if (!showWebView && session.isLoggedIn) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = mono.surfaceElevated,
                    border = BorderStroke(0.6.dp, mono.hairline),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MonochromeArtwork(session.avatarUrl, session.accountName, size = 64.dp, cornerRadius = 32.dp)
                        Text(
                            text = session.accountName.ifBlank { "YouTube Music" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = mono.inkPrimary,
                        )
                        if (session.accountEmail.isNotBlank()) {
                            Text(
                                text = session.accountEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.inkSecondary,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonochromePillButton("Switch Account", filled = false) {
                                completedAuth = false
                                showWebView = true
                            }
                            MonochromePillButton("Sign Out", filled = true, onClick = onSignOut)
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient =
                                object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView,
                                        request: WebResourceRequest,
                                    ): Boolean {
                                        val url = request.url ?: return false
                                        val host = url.host?.lowercase().orEmpty()
                                        val scheme = url.scheme?.lowercase().orEmpty()
                                        if (scheme != "http" && scheme != "https") {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url)) }
                                            return true
                                        }
                                        if (ALLOWED_GOOGLE_HOSTS.containsMatchIn(host)) return false
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url)) }
                                        return true
                                    }

                                    override fun onPageFinished(view: WebView, url: String?) {
                                        if (url?.contains("youtube.com") == true) {
                                            evaluateJavascript(
                                                "(function(){return (window.yt&&window.yt.config_)?window.yt.config_.VISITOR_DATA:'';})();",
                                            ) { raw ->
                                                val v = raw?.removeSurrounding("\"")
                                                if (!v.isNullOrBlank() && v != "null") capturedVisitorData = v
                                            }
                                            evaluateJavascript(
                                                "(function(){return (window.yt&&window.yt.config_)?window.yt.config_.DATASYNC_ID:'';})();",
                                            ) { raw ->
                                                val d = raw?.removeSurrounding("\"")
                                                if (!d.isNullOrBlank() && d != "null") capturedDataSyncId = d.substringBefore("||")
                                            }
                                        }

                                        val cm = CookieManager.getInstance()
                                        val musicCookie = cm.getCookie("https://music.youtube.com")
                                        val currentCookie = if (!url.isNullOrEmpty()) cm.getCookie(url) else null
                                        val effective = musicCookie ?: currentCookie
                                        val hasAuth =
                                            effective?.contains("SAPISID") == true ||
                                                effective?.contains("__Secure-3PSID") == true ||
                                                effective?.contains("LOGIN_INFO") == true

                                        if ((url?.startsWith("https://music.youtube.com") == true || (url?.contains("youtube.com") == true && hasAuth)) &&
                                            !completedAuth &&
                                            effective != null
                                        ) {
                                            finishLogin(effective)
                                        }
                                    }
                                }

                            webChromeClient =
                                object : WebChromeClient() {
                                    override fun onCreateWindow(
                                        view: WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: Message?,
                                    ): Boolean {
                                        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                        transport.webView = view
                                        resultMsg.sendToTarget()
                                        return true
                                    }
                                }

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                javaScriptCanOpenWindowsAutomatically = true
                                setSupportMultipleWindows(true)
                                allowFileAccess = false
                                allowContentAccess = false
                                val defaultUa = userAgentString ?: WebSettings.getDefaultUserAgent(ctx)
                                userAgentString = defaultUa.replace("; wv", "").replace(Regex("Version/\\d+\\.\\d+\\s*"), "")
                            }

                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onVisitorData(v: String?) {
                                        if (!v.isNullOrBlank()) capturedVisitorData = v
                                    }
                                },
                                "EleganceAuth",
                            )

                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)
                            cm.removeAllCookies(null)
                            cm.flush()
                            loadUrl("https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com")
                        }
                    },
                )

                if (isVerifying) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = mono.background.copy(alpha = 0.85f),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(color = mono.inkPrimary, strokeWidth = 2.dp)
                            Spacer(Modifier.height(12.dp))
                            Text("Verifying YouTube session…", color = mono.inkPrimary)
                        }
                    }
                }
            }
        }
    }
}

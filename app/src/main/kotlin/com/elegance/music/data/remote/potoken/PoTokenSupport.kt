package com.elegance.music.data.remote.potoken

import android.content.Context
import android.util.Base64
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.annotation.MainThread
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Collections
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okhttp3.Headers.Companion.toHeaders
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber

class PoTokenException(message: String) : Exception(message)

class BadWebViewException(message: String) : Exception(message)

data class PoTokenBundle(
    val playerRequestPoToken: String,
    val streamingDataPoToken: String,
)

private object BotGuardJsUtil {
    fun parseChallengeData(rawChallengeData: String): String {
        val scrambled = Json.parseToJsonElement(rawChallengeData).jsonArray
        val challengeData =
            if (scrambled.size > 1 && scrambled[1].jsonPrimitive.isString) {
                val descrambled = descramble(scrambled[1].jsonPrimitive.content)
                Json.parseToJsonElement(descrambled).jsonArray
            } else {
                scrambled[0].jsonArray
            }

        val messageId = challengeData[0].jsonPrimitive.content
        val interpreterHash = challengeData[3].jsonPrimitive.content
        val program = challengeData[4].jsonPrimitive.content
        val globalName = challengeData[5].jsonPrimitive.content
        val clientExperimentsStateBlob = challengeData[7].jsonPrimitive.content

        val safeScript = challengeData[1].takeIf { it !is JsonNull }?.jsonArray?.find { it.jsonPrimitive.isString }
        val trustedUrl = challengeData[2].takeIf { it !is JsonNull }?.jsonArray?.find { it.jsonPrimitive.isString }

        return Json.encodeToString(
            JsonObject.serializer(),
            JsonObject(
                mapOf(
                    "messageId" to JsonPrimitive(messageId),
                    "interpreterJavascript" to
                        JsonObject(
                            mapOf(
                                "privateDoNotAccessOrElseSafeScriptWrappedValue" to (safeScript ?: JsonNull),
                                "privateDoNotAccessOrElseTrustedResourceUrlWrappedValue" to (trustedUrl ?: JsonNull),
                            ),
                        ),
                    "interpreterHash" to JsonPrimitive(interpreterHash),
                    "program" to JsonPrimitive(program),
                    "globalName" to JsonPrimitive(globalName),
                    "clientExperimentsStateBlob" to JsonPrimitive(clientExperimentsStateBlob),
                ),
            ),
        )
    }

    fun parseIntegrityTokenData(raw: String): Pair<String, Long> {
        val arr = Json.parseToJsonElement(raw).jsonArray
        return base64ToU8(arr[0].jsonPrimitive.content) to arr[1].jsonPrimitive.long
    }

    fun stringToU8(identifier: String): String = newUint8Array(identifier.toByteArray())

    fun u8ToBase64(poTokenU8: String): String {
        val bytes = poTokenU8.split(",").map { it.trim().toUByte().toByte() }.toByteArray()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
            .replace("+", "-")
            .replace("/", "_")
    }

    private fun descramble(scrambled: String): String =
        decodeYtBase64(scrambled).map { (it + 97).toByte() }.toByteArray().decodeToString()

    private fun base64ToU8(base64: String): String = newUint8Array(decodeYtBase64(base64))

    private fun newUint8Array(contents: ByteArray): String =
        "new Uint8Array([" + contents.joinToString(",") { it.toUByte().toString() } + "])"

    private fun decodeYtBase64(base64: String): ByteArray {
        val normalized = base64.replace('-', '+').replace('_', '/').replace('.', '=')
        return Base64.decode(normalized, Base64.DEFAULT)
    }
}

class PoTokenWebView private constructor(
    context: Context,
    private val continuation: Continuation<PoTokenWebView>,
) {
    private val webView = WebView(context)
    private val scope = MainScope()
    private val pending = Collections.synchronizedMap(mutableMapOf<String, Continuation<String>>())
    private val exceptionHandler = CoroutineExceptionHandler { _, t ->
        close()
        runCatching { continuation.resumeWithException(t) }
    }
    private lateinit var expirationInstant: Instant

    init {
        webView.settings.apply {
            @Suppress("SetJavaScriptEnabled")
            javaScriptEnabled = true
            userAgentString = USER_AGENT
            blockNetworkLoads = true
        }
        webView.addJavascriptInterface(this, JS_INTERFACE)
        webView.webChromeClient =
            object : WebChromeClient() {
                override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                    val msg = m.message()
                    if (msg.contains("Uncaught")) {
                        val ex = BadWebViewException("\"$msg\" (${m.sourceId()}:${m.lineNumber()})")
                        close()
                        runCatching { continuation.resumeWithException(ex) }
                        synchronized(pending) {
                            pending.values.toList().also { pending.clear() }
                        }.forEach { it.resumeWithException(ex) }
                    }
                    return super.onConsoleMessage(m)
                }
            }
    }

    private fun loadAndInit() {
        scope.launch(exceptionHandler) {
            val html =
                withContext(Dispatchers.IO) {
                    webView.context.assets.open("po_token.html").bufferedReader().use { it.readText() }
                }
            val data = html.replaceFirst("</script>", "\n$JS_INTERFACE.downloadAndRunBotguard()</script>")
            webView.loadDataWithBaseURL("https://www.youtube.com", data, "text/html", "utf-8", null)
        }
    }

    @JavascriptInterface
    fun downloadAndRunBotguard() {
        postBotguard("https://www.youtube.com/api/jnn/v1/Create", "[ \"$REQUEST_KEY\" ]") { body ->
            val challenge = BotGuardJsUtil.parseChallengeData(body)
            webView.evaluateJavascript(
                """try {
                    data = $challenge;
                    runBotGuard(data).then(function(result) {
                        this.webPoSignalOutput = result.webPoSignalOutput;
                        $JS_INTERFACE.onRunBotguardResult(result.botguardResponse);
                    }, function(err) {
                        $JS_INTERFACE.onJsError(String(err));
                    });
                } catch(err) {
                    $JS_INTERFACE.onJsError(String(err));
                }""",
                null,
            )
        }
    }

    @JavascriptInterface
    fun onJsError(error: String) {
        close()
        runCatching { continuation.resumeWithException(PoTokenException(error)) }
    }

    @JavascriptInterface
    fun onRunBotguardResult(botguardResponse: String) {
        postBotguard("https://www.youtube.com/api/jnn/v1/GenerateIT", "[ \"$REQUEST_KEY\", \"$botguardResponse\" ]") { body ->
            val (integrityToken, expiresInSec) = BotGuardJsUtil.parseIntegrityTokenData(body)
            expirationInstant = Instant.now().plusSeconds(expiresInSec).minus(10, ChronoUnit.MINUTES)
            webView.evaluateJavascript(
                """try {
                    this.integrityToken = $integrityToken;
                    createPoTokenMinter(webPoSignalOutput, integrityToken).then(function() {
                        $JS_INTERFACE.onMinterCreated();
                    }).catch(function(err) {
                        $JS_INTERFACE.onJsError(String(err));
                    });
                } catch(err) {
                    $JS_INTERFACE.onJsError(String(err));
                }""",
                null,
            )
        }
    }

    @JavascriptInterface
    fun onMinterCreated() {
        runCatching { continuation.resume(this) }
    }

    suspend fun generatePoToken(identifier: String): String =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                pending[identifier] = cont
                webView.evaluateJavascript(
                    """try {
                        var id = "$identifier";
                        var u8Id = ${BotGuardJsUtil.stringToU8(identifier)};
                        obtainPoToken(u8Id).then(function(bytes) {
                            $JS_INTERFACE.onObtainResult(id, bytes.join(","));
                        }).catch(function(err) {
                            $JS_INTERFACE.onObtainError(id, String(err));
                        });
                    } catch(err) {
                        $JS_INTERFACE.onObtainError("$identifier", String(err));
                    }""",
                    null,
                )
            }
        }

    @JavascriptInterface
    fun onObtainResult(identifier: String, poTokenU8: String) {
        val cont = pending.remove(identifier) ?: return
        runCatching { BotGuardJsUtil.u8ToBase64(poTokenU8) }
            .onSuccess { cont.resume(it) }
            .onFailure { cont.resumeWithException(it) }
    }

    @JavascriptInterface
    fun onObtainError(identifier: String, error: String) {
        pending.remove(identifier)?.resumeWithException(PoTokenException(error))
    }

    val isExpired: Boolean
        get() = !::expirationInstant.isInitialized || Instant.now().isAfter(expirationInstant)

    private fun postBotguard(url: String, payload: String, onSuccess: (String) -> Unit) {
        scope.launch(exceptionHandler) {
            val req =
                okhttp3.Request.Builder()
                    .post(payload.toRequestBody())
                    .headers(
                        mapOf(
                            "User-Agent" to USER_AGENT,
                            "Accept" to "application/json",
                            "Content-Type" to "application/json+protobuf",
                            "x-goog-api-key" to GOOGLE_API_KEY,
                            "x-user-agent" to "grpc-web-javascript/0.1",
                        ).toHeaders(),
                    )
                    .url(url)
                    .build()
            val body =
                withContext(Dispatchers.IO) {
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.code != 200) throw PoTokenException("BotGuard HTTP ${resp.code}")
                        resp.body?.string().orEmpty()
                    }
                }
            onSuccess(body)
        }
    }

    @MainThread
    fun close() {
        scope.cancel()
        runCatching {
            webView.clearHistory()
            webView.clearCache(true)
            webView.loadUrl("about:blank")
            webView.onPause()
            webView.removeAllViews()
            webView.destroy()
        }
    }

    companion object {
        private const val GOOGLE_API_KEY = "AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw"
        private const val REQUEST_KEY = "O43z0dpjhgX20SCx4KAo"
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.3"
        private const val JS_INTERFACE = "PoTokenWebView"
        private val httpClient = OkHttpClient.Builder().build()

        suspend fun create(context: Context): PoTokenWebView =
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { cont ->
                    PoTokenWebView(context, cont).loadAndInit()
                }
            }
    }
}

class PoTokenGenerator(private val appContext: Context) {
    private val webViewSupported by lazy { runCatching { CookieManager.getInstance() }.isSuccess }
    private var badWebView = false
    private val lock = Mutex()
    private var sessionId: String? = null
    private var streamingPot: String? = null
    private var webView: PoTokenWebView? = null

    fun getWebClientPoToken(sessionBinding: String): PoTokenBundle? {
        if (!webViewSupported || badWebView) return null
        return try {
            runBlocking {
                withTimeout(8_000L) {
                    val pot =
                        lock.withLock {
                            if (webView == null || webView!!.isExpired || sessionId != sessionBinding) {
                                withContext(Dispatchers.Main) { webView?.close() }
                                sessionId = sessionBinding
                                webView = PoTokenWebView.create(appContext)
                                streamingPot = webView!!.generatePoToken(sessionBinding)
                            }
                            streamingPot!!
                        }
                    PoTokenBundle(playerRequestPoToken = pot, streamingDataPoToken = pot)
                }
            }
        } catch (_: TimeoutCancellationException) {
            runBlocking {
                lock.withLock {
                    withContext(Dispatchers.Main) { webView?.close() }
                    webView = null
                    streamingPot = null
                    sessionId = null
                }
            }
            null
        } catch (e: BadWebViewException) {
            Timber.w(e, "WebView broken for PoToken")
            badWebView = true
            null
        } catch (e: Exception) {
            Timber.w(e, "PoToken generation failed")
            null
        }
    }
}

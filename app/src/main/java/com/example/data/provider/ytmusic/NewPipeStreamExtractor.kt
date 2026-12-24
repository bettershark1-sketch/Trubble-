package com.example.data.provider.ytmusic

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request as NpRequest
import org.schabi.newpipe.extractor.downloader.Response as NpResponse
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

/**
 * TeamNewPipe v0.26.5 stream extractor fallback & cipher resolver.
 * Automatically handles YouTube player JS signature deciphering and `n`-parameter throttle unlocking.
 */
internal object NewPipeStreamExtractor {

    private const val TAG = "YtStreamDebug"
    internal const val DEFAULT_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

    @Volatile
    private var initialized: Boolean = false

    @Volatile
    var lastInitError: String? = null
        private set

    fun isInitialized(): Boolean = initialized

    private val EXPIRE_RE = Regex("[?&]expire=(\\d+)")
    private val CLEN_RE = Regex("[?&]clen=(\\d+)")

    private val lastHttpStatusLocal = ThreadLocal<Int?>()
    private val lastHttpDetailLocal = ThreadLocal<String?>()
    private val activeCookieHeaderRef = AtomicReference<String>("")

    data class NewPipeAttemptResult(
        val stream: ResolvedAudioStream?,
        val httpStatus: Int?,
        val httpDetail: String?,
        val audioStreamCount: Int,
        val progressiveAudioCount: Int,
        val hlsAvailable: Boolean,
        val errorMessage: String?,
        val stackTrace: String?,
    )

    fun setSessionCookies(cookies: String) {
        activeCookieHeaderRef.set(cookies)
    }

    /**
     * Thread-safe one-time initialization. Only sets [initialized] = true AFTER NewPipe.init()
     * completes successfully so concurrent callers wait and transient init failures can retry.
     */
    @Synchronized
    fun ensureInit(httpClient: OkHttpClient) {
        if (initialized) return
        try {
            val locale = Locale.getDefault()
            val lang = locale.language.ifBlank { "en" }
            val country = locale.country.ifBlank { "US" }
            NewPipe.init(
                OkHttpNewPipeDownloader(httpClient),
                Localization(lang, country),
                ContentCountry(country),
            )
            initialized = true
            lastInitError = null
            Log.d(TAG, "[NewPipe] Initialized successfully (lang=$lang, country=$country)")
        } catch (t: Throwable) {
            lastInitError = "${t.javaClass.simpleName}: ${t.message}"
            Log.e(TAG, "[NewPipe] NewPipe.init() FAILED: ${t.message}", t)
            throw t
        }
    }

    fun resolveAudioStreamDetailed(
        httpClient: OkHttpClient,
        videoId: String,
        maxBitrateBps: Int?,
    ): NewPipeAttemptResult {
        lastHttpStatusLocal.set(null)
        lastHttpDetailLocal.set(null)
        val url = "https://www.youtube.com/watch?v=$videoId"
        return try {
            ensureInit(httpClient)
            Log.d(TAG, "[NewPipe][$videoId] Calling StreamInfo.getInfo($url)")
            val info = StreamInfo.getInfo(ServiceList.YouTube, url)
            val durationMs = info.duration.takeIf { it > 0 }?.times(1000L)
            val allAudio = info.audioStreams.orEmpty()
            val audioStreams = allAudio.filter { s ->
                val c = s.content.orEmpty()
                c.startsWith("https://") &&
                    !c.contains("youtube.com/watch", ignoreCase = true) &&
                    !c.contains("c=IOS") &&
                    s.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP &&
                    !isDrcStream(s)
            }
            val hls = info.hlsUrl?.takeIf {
                it.startsWith("https://") && !it.contains("youtube.com/watch", ignoreCase = true)
            }
            Log.d(
                TAG,
                "[NewPipe][$videoId] Extracted totalAudio=${allAudio.size}, " +
                    "playableProgressive=${audioStreams.size}, hasHls=${hls != null}, " +
                    "lastHttp=${lastHttpStatusLocal.get()}",
            )

            val picked = pickBestStream(audioStreams, maxBitrateBps)
            if (picked != null) {
                val streamUrl = picked.content
                val expireSec = EXPIRE_RE.find(streamUrl)?.groupValues?.getOrNull(1)?.toLongOrNull()
                val clen = CLEN_RE.find(streamUrl)?.groupValues?.getOrNull(1)?.toLongOrNull()
                    ?: picked.itagItem?.contentLength?.takeIf { it > 0 }
                val bps = streamBitrateBps(picked)
                val clientUa = inferClientUserAgent(streamUrl)
                val host = runCatching { android.net.Uri.parse(streamUrl).host }.getOrNull().orEmpty()
                Log.d(
                    TAG,
                    "[NewPipe][$videoId] Picked audio-only itag=${picked.itag}, " +
                        "mime=${picked.format?.mimeType}, bps=$bps, host=$host, ua=${clientUa.take(40)}",
                )
                val resolved = ResolvedAudioStream(
                    videoId = videoId,
                    url = streamUrl,
                    mimeType = picked.format?.mimeType ?: "audio/webm",
                    codec = picked.codec,
                    itag = picked.itag.takeIf { it > 0 },
                    bitrateBps = bps,
                    sampleRateHz = picked.itagItem?.sampleRate?.takeIf { it > 0 },
                    durationMs = picked.itagItem?.approxDurationMs?.takeIf { it > 0 } ?: durationMs,
                    contentLength = clen,
                    clientName = "NEWPIPE",
                    userAgent = clientUa,
                    requestHeaders = mapOf(
                        "User-Agent" to clientUa,
                        "Origin" to "https://www.youtube.com",
                        "Referer" to url,
                    ),
                    expiresAtMs = expireSec?.times(1000L) ?: (System.currentTimeMillis() + 30 * 60_000L),
                    isHls = false,
                )
                return NewPipeAttemptResult(
                    stream = resolved,
                    httpStatus = lastHttpStatusLocal.get() ?: 200,
                    httpDetail = lastHttpDetailLocal.get(),
                    audioStreamCount = allAudio.size,
                    progressiveAudioCount = audioStreams.size,
                    hlsAvailable = hls != null,
                    errorMessage = null,
                    stackTrace = null,
                )
            }

            if (hls != null) {
                Log.d(TAG, "[NewPipe][$videoId] No progressive audio; using HLS manifest")
                val resolved = ResolvedAudioStream(
                    videoId = videoId,
                    url = hls,
                    mimeType = "application/x-mpegURL",
                    codec = "hls",
                    itag = null,
                    bitrateBps = 0,
                    sampleRateHz = null,
                    durationMs = durationMs,
                    contentLength = null,
                    clientName = "NEWPIPE_HLS",
                    userAgent = DEFAULT_UA,
                    requestHeaders = mapOf(
                        "User-Agent" to DEFAULT_UA,
                        "Origin" to "https://www.youtube.com",
                        "Referer" to url,
                    ),
                    expiresAtMs = System.currentTimeMillis() + 20 * 60_000L,
                    isHls = true,
                )
                return NewPipeAttemptResult(
                    stream = resolved,
                    httpStatus = lastHttpStatusLocal.get() ?: 200,
                    httpDetail = lastHttpDetailLocal.get(),
                    audioStreamCount = allAudio.size,
                    progressiveAudioCount = 0,
                    hlsAvailable = true,
                    errorMessage = null,
                    stackTrace = null,
                )
            }

            val noAudioMsg = "No playable audio-only or HLS stream extracted " +
                "(totalAudio=${allAudio.size}, progressive=${audioStreams.size}, hasHls=false)"
            Log.e(TAG, "[NewPipe][$videoId] $noAudioMsg")
            NewPipeAttemptResult(
                stream = null,
                httpStatus = lastHttpStatusLocal.get(),
                httpDetail = lastHttpDetailLocal.get(),
                audioStreamCount = allAudio.size,
                progressiveAudioCount = audioStreams.size,
                hlsAvailable = false,
                errorMessage = noAudioMsg,
                stackTrace = null,
            )
        } catch (t: Throwable) {
            val trace = Log.getStackTraceString(t)
            val errMsg = "${t.javaClass.simpleName}: ${t.message}"
            val isBotBlock = errMsg.contains("SignInConfirmNotBot", ignoreCase = true) ||
                errMsg.contains("LOGIN_REQUIRED", ignoreCase = true) ||
                errMsg.contains("not a bot", ignoreCase = true)
            if (isBotBlock) {
                com.example.util.AppLogger.w(
                    TAG,
                    "[NewPipe][$videoId] IP/Session blocked by YouTube bot check (lastHttp=${lastHttpStatusLocal.get()})"
                )
            } else {
                com.example.util.AppLogger.w(
                    TAG,
                    "[NewPipe][$videoId] Failed (lastHttp=${lastHttpStatusLocal.get()}, detail=${lastHttpDetailLocal.get()}): $errMsg"
                )
            }
            NewPipeAttemptResult(
                stream = null,
                httpStatus = lastHttpStatusLocal.get(),
                httpDetail = lastHttpDetailLocal.get(),
                audioStreamCount = 0,
                progressiveAudioCount = 0,
                hlsAvailable = false,
                errorMessage = errMsg,
                stackTrace = trace,
            )
        } finally {
            lastHttpStatusLocal.remove()
            lastHttpDetailLocal.remove()
        }
    }

    fun resolveAudioStream(
        httpClient: OkHttpClient,
        videoId: String,
        maxBitrateBps: Int?,
    ): ResolvedAudioStream? = resolveAudioStreamDetailed(httpClient, videoId, maxBitrateBps).stream

    private fun streamBitrateBps(s: AudioStream): Int {
        val raw = maxOf(s.averageBitrate, s.bitrate)
        return when {
            raw in 1..9_999 -> raw * 1_000
            raw >= 10_000 -> raw
            else -> 0
        }
    }

    private fun isDrcStream(s: AudioStream): Boolean {
        val trackId = s.audioTrackId.orEmpty()
        val url = s.content.orEmpty()
        return trackId.contains("drc", ignoreCase = true) || url.contains("drc=1") || url.contains("xtags=drc")
    }

    private fun pickBestStream(streams: List<AudioStream>, maxBitrateBps: Int?): AudioStream? {
        if (streams.isEmpty()) return null
        val scored = streams.sortedWith(
            compareByDescending<AudioStream> { it.audioTrackType == AudioTrackType.ORIGINAL || it.audioTrackType == null }
                .thenByDescending { s ->
                    val bps = streamBitrateBps(s)
                    val opusBonus = if (s.codec?.contains("opus", ignoreCase = true) == true ||
                        s.format?.mimeType?.contains("webm", ignoreCase = true) == true
                    ) 18_000 else 0
                    if (maxBitrateBps == null) bps else bps + opusBonus
                },
        )
        if (maxBitrateBps != null) {
            scored.firstOrNull { streamBitrateBps(it) <= maxBitrateBps }?.let { return it }
            return scored.last()
        }
        return scored.first()
    }

    private fun inferClientUserAgent(streamUrl: String): String = when {
        streamUrl.contains("c=ANDROID_VR") ->
            "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1) gzip"
        streamUrl.contains("c=ANDROID_TESTSUITE") ->
            "com.google.android.youtube/1.9 (Linux; U; Android 12) gzip"
        streamUrl.contains("c=ANDROID") ->
            "com.google.android.youtube/21.26.364 (Linux; U; Android 11) gzip"
        streamUrl.contains("c=IOS") ->
            "com.google.ios.youtube/20.03.02 (iPhone16,2; U; CPU iOS 18_2 like Mac OS X;)"
        streamUrl.contains("c=TVHTML5") ->
            "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.0) AppleWebKit/537.36 (KHTML, like Gecko) SamsungBrowser/4.0 Chrome/76.0.3809.146 TV Safari/537.36"
        else -> DEFAULT_UA
    }

    private class OkHttpNewPipeDownloader(private val client: OkHttpClient) : Downloader() {
        override fun execute(request: NpRequest): NpResponse {
            val method = request.httpMethod()
            val bodyBytes = request.dataToSend()
            val reqBody = when {
                bodyBytes != null -> bodyBytes.toRequestBody(null)
                method.equals("POST", ignoreCase = true) -> ByteArray(0).toRequestBody(null)
                else -> null
            }
            val builder = Request.Builder().url(request.url()).method(method, reqBody)
            var hasUa = false
            var hasCookie = false
            var hasAcceptLang = false
            for ((k, values) in request.headers()) {
                when {
                    k.equals("User-Agent", ignoreCase = true) -> hasUa = true
                    k.equals("Cookie", ignoreCase = true) -> hasCookie = true
                    k.equals("Accept-Language", ignoreCase = true) -> hasAcceptLang = true
                }
                for (v in values) builder.addHeader(k, v)
            }
            if (!hasUa) builder.header("User-Agent", DEFAULT_UA)
            if (!hasAcceptLang) builder.header("Accept-Language", "en-US,en;q=0.9")
            val sessionCookie = activeCookieHeaderRef.get()
            if (!hasCookie && sessionCookie.isNotBlank()) {
                builder.header("Cookie", sessionCookie)
                hasCookie = true
            }
            val builtReq = builder.build()
            val hostPath = "${builtReq.url.host}${builtReq.url.encodedPath}"
            return client.newCall(builtReq).execute().use { resp ->
                lastHttpStatusLocal.set(resp.code)
                if (!resp.isSuccessful) {
                    val errSnippet = resp.peekBody(512).string().replace("\n", " ").take(200)
                    lastHttpDetailLocal.set("HTTP ${resp.code} on $hostPath: $errSnippet")
                    Log.e(
                        TAG,
                        "[NewPipeDownloader] $method $hostPath -> HTTP ${resp.code} ${resp.message} " +
                            "(cookie=$hasCookie, body=$errSnippet)",
                    )
                } else {
                    Log.d(
                        TAG,
                        "[NewPipeDownloader] $method $hostPath -> HTTP ${resp.code} " +
                            "(ua=${builtReq.header("User-Agent")?.take(32)}, cookie=$hasCookie)",
                    )
                }
                if (resp.code == 429) {
                    throw ReCaptchaException("reCaptcha Challenge requested (HTTP 429 on $hostPath)", request.url())
                }
                val body = resp.body?.string()
                val headers = LinkedHashMap<String, List<String>>()
                for (name in resp.headers.names()) headers[name] = resp.headers.values(name)
                NpResponse(resp.code, resp.message, headers, body, resp.request.url.toString())
            }
        }
    }
}

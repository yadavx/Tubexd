package com.example.engine

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.TimeUnit

class NewPipeDownloader(
    private val appContext: Context? = null
) : Downloader() {

    private val client = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBuilder = okhttp3.Request.Builder()
            .url(url)
            .method(httpMethod, dataToSend?.toRequestBody(null))
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            )

        headers.forEach { (key, values) ->
            values.forEach { value ->
                requestBuilder.addHeader(key, value)
            }
        }

        val savedCookie = appContext?.let { YouTubeAuthStore.getCookies(it) }
        if (!savedCookie.isNullOrBlank() && YouTubeAuthStore.isYouTubeHttpsUrl(url)) {
            requestBuilder.header("Cookie", savedCookie)
            if (url.startsWith("https://music.youtube.com", ignoreCase = true)) {
                val origin = InnerTubeAuth.YT_MUSIC_ORIGIN
                InnerTubeAuth.buildSapisidHash(savedCookie, origin)?.let { authHeader ->
                    requestBuilder.header("Authorization", authHeader)
                }
                requestBuilder.header("Origin", origin)
                requestBuilder.header("X-Origin", origin)
            }
        }

        client.newCall(requestBuilder.build()).execute().use { okResponse ->
            if (okResponse.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", url)
            }

            val responseBody = okResponse.body?.string()
            val responseHeaders = mutableMapOf<String, List<String>>()
            okResponse.headers.names().forEach { name ->
                responseHeaders[name] = okResponse.headers.values(name)
            }

            return Response(
                okResponse.code,
                okResponse.message,
                responseHeaders,
                responseBody,
                okResponse.request.url.toString()
            )
        }
    }
}

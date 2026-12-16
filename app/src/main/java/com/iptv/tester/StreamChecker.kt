package com.iptv.tester

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object StreamChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun check(url: String): Boolean = withContext(Dispatchers.IO) {
        try {
            // Try HEAD first
            val headRequest = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
                .build()

            client.newCall(headRequest).execute().use { response ->
                if (response.isSuccessful || response.code in listOf(405, 403, 401)) {
                    return@withContext true
                }
            }
        } catch (_: Exception) {
            // fall through to GET
        }

        try {
            val getRequest = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
                .header("Range", "bytes=0-1023")
                .build()

            client.newCall(getRequest).execute().use { response ->
                return@withContext response.isSuccessful || response.code == 206
            }
        } catch (_: Exception) {
            false
        }
    }
}

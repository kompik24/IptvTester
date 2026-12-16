package com.iptv.tester

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class MainViewModel : ViewModel() {

    val channels = mutableStateListOf<Channel>()
    val searchQuery = mutableStateOf("")
    val isLoading = mutableStateOf(false)
    val isCheckingAll = mutableStateOf(false)
    val errorMessage = mutableStateOf<String?>(null)
    val playingChannel = mutableStateOf<Channel?>(null)
    val logMessages = mutableStateListOf<String>()

    private var checkAllJob: Job? = null

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val filteredChannels: List<Channel>
        get() {
            val q = searchQuery.value.trim().lowercase()
            if (q.isEmpty()) return channels
            return channels.filter {
                it.name.lowercase().contains(q) || it.group.lowercase().contains(q)
            }
        }

    val okCount: Int get() = channels.count { it.status == Channel.Status.OK }
    val failCount: Int get() = channels.count { it.status == Channel.Status.FAIL }
    val totalCount: Int get() = channels.size

    fun loadFromUrl(url: String) {
        if (url.isBlank()) {
            errorMessage.value = "Введите URL плейлиста"
            return
        }
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            try {
                val request = Request.Builder()
                    .url(url.trim())
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
                    .build()
                val body = httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("HTTP ${response.code}")
                    response.body?.string() ?: throw Exception("Пустой ответ")
                }
                val parsed = M3uParser.parse(body)
                channels.clear()
                channels.addAll(parsed)
                log("Загружено каналов: ${parsed.size}")
            } catch (e: Exception) {
                errorMessage.value = "Ошибка загрузки: ${e.message}"
                log("Ошибка: ${e.message}")
            } finally {
                isLoading.value = false
            }
        }
    }

    fun loadFromText(text: String) {
        try {
            val parsed = M3uParser.parse(text)
            channels.clear()
            channels.addAll(parsed)
            errorMessage.value = null
            log("Загружено из файла: ${parsed.size} каналов")
        } catch (e: Exception) {
            errorMessage.value = "Ошибка парсинга: ${e.message}"
        }
    }

    fun checkOne(channel: Channel) {
        viewModelScope.launch {
            val index = channels.indexOfFirst { it.id == channel.id }
            if (index < 0) return@launch
            channels[index] = channels[index].copy(status = Channel.Status.WAIT)
            val ok = StreamChecker.check(channel.url)
            val newStatus = if (ok) Channel.Status.OK else Channel.Status.FAIL
            val idx = channels.indexOfFirst { it.id == channel.id }
            if (idx >= 0) {
                channels[idx] = channels[idx].copy(status = newStatus)
            }
        }
    }

    fun checkAll() {
        if (isCheckingAll.value) return
        checkAllJob?.cancel()
        checkAllJob = viewModelScope.launch {
            isCheckingAll.value = true
            log("Начинаю проверку всех каналов...")
            for (ch in channels.toList()) {
                if (!isCheckingAll.value) break
                val index = channels.indexOfFirst { it.id == ch.id }
                if (index < 0) continue
                channels[index] = channels[index].copy(status = Channel.Status.WAIT)
                val ok = StreamChecker.check(ch.url)
                val idx = channels.indexOfFirst { it.id == ch.id }
                if (idx >= 0) {
                    channels[idx] = channels[idx].copy(
                        status = if (ok) Channel.Status.OK else Channel.Status.FAIL
                    )
                }
                delay(100) // small pause
            }
            isCheckingAll.value = false
            log("Проверка завершена. OK: $okCount, FAIL: $failCount")
        }
    }

    fun stopCheckAll() {
        isCheckingAll.value = false
        checkAllJob?.cancel()
        log("Проверка остановлена")
    }

    fun play(channel: Channel) {
        playingChannel.value = channel
        log("Воспроизведение: ${channel.name}")
    }

    fun stopPlayer() {
        playingChannel.value = null
    }

    fun exportWorking(): String? {
        val working = channels.filter { it.status == Channel.Status.OK }
        if (working.isEmpty()) {
            errorMessage.value = "Нет рабочих каналов для экспорта"
            return null
        }
        log("Экспорт ${working.size} рабочих каналов")
        return M3uParser.toM3u(working)
    }

    private fun log(msg: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        logMessages.add(0, "[$time] $msg")
        if (logMessages.size > 50) {
            logMessages.removeAt(logMessages.lastIndex)
        }
    }
}

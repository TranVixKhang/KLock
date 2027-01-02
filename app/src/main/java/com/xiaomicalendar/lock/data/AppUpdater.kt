package com.xiaomicalendar.lock.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionName: String,
    val tagName: String,
    val changelog: String,
    val apkDownloadUrl: String,
    val releaseHtmlUrl: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val latestTag: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdater {
    const val LATEST_RELEASE_API = "https://api.github.com/repos/TranVixKhang/KLock/releases/latest"
    const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    private const val MAX_REDIRECTS = 5
    private const val UPDATE_DIR = "updates"
    private const val UPDATE_APK_NAME = "klock-update.apk"
    private val TRUSTED_REPO_APK_REGEX = Regex(
        """https://(?:github\.com|raw\.githubusercontent\.com)/TranVixKhang/KLock/[^\s)\]"'<>]+\.apk(?:\?[^\s)\]"'<>]+)?""",
        RegexOption.IGNORE_CASE
    )

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remote = parseVersionParts(remoteVersion) ?: return false
        val current = parseVersionParts(currentVersion) ?: return false
        val maxLen = maxOf(remote.size, current.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int>? {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        if (trimmed.isEmpty()) return null
        val core = trimmed.substringBefore('-').substringBefore('+')
        if (core.isEmpty()) return null
        val parts = core.split('.')
        val numbers = mutableListOf<Int>()
        for (part in parts) {
            if (part.isEmpty() || !part.all { it.isDigit() }) return null
            numbers.add(part.toIntOrNull() ?: return null)
        }
        return numbers.ifEmpty { null }
    }

    fun parseLatestReleaseJson(json: String): AppReleaseInfo? {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{")) return null
        val root = try {
            MinimalJsonParser(trimmed).parseValue() as? Map<*, *>
        } catch (_: Exception) {
            null
        } ?: return null

        val tagName = (root["tag_name"] as? String)?.trim().orEmpty()
        if (tagName.isEmpty()) return null
        val versionName = tagName.removePrefix("v").removePrefix("V").trim()
        if (versionName.isEmpty()) return null

        val releaseHtmlUrl = (root["html_url"] as? String)?.trim().orEmpty()
        val changelog = (root["body"] as? String)?.trim().orEmpty()

        val assets = root["assets"] as? List<*> ?: emptyList<Any>()
        var apkDownloadUrl = ""
        for (item in assets) {
            val asset = item as? Map<*, *> ?: continue
            val name = (asset["name"] as? String)?.trim().orEmpty()
            val url = (asset["browser_download_url"] as? String)?.trim().orEmpty()
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                apkDownloadUrl = url
                break
            }
        }
        if (apkDownloadUrl.isEmpty() && changelog.isNotEmpty()) {
            apkDownloadUrl = TRUSTED_REPO_APK_REGEX.find(changelog)?.value.orEmpty()
        }

        return AppReleaseInfo(
            versionName = versionName,
            tagName = tagName,
            changelog = changelog,
            apkDownloadUrl = apkDownloadUrl,
            releaseHtmlUrl = releaseHtmlUrl
        )
    }

    @Suppress("DEPRECATION")
    fun getCurrentVersionName(context: Context): String {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pkgInfo.versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 10000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "KLock-Android")
                }
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@withContext UpdateCheckResult.Error("Chưa có bản phát hành trên GitHub.")
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("Máy chủ GitHub trả về lỗi HTTP $code.")
                }
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val release = parseLatestReleaseJson(body)
                    ?: return@withContext UpdateCheckResult.Error("Dữ liệu phiên bản không hợp lệ.")
                if (isNewerVersion(release.versionName, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.UpToDate(release.tagName)
                }
            } catch (_: Exception) {
                UpdateCheckResult.Error("Không thể kiểm tra cập nhật — kiểm tra kết nối mạng.")
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        if (!downloadUrl.startsWith("https://")) return@withContext null
        val updatesDir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
        val partFile = File(updatesDir, "$UPDATE_APK_NAME.part")
        val targetFile = File(updatesDir, UPDATE_APK_NAME)
        partFile.delete()

        var conn: HttpURLConnection? = null
        try {
            var currentUrl = downloadUrl
            var redirects = 0
            while (true) {
                if (!currentUrl.startsWith("https://")) return@withContext null
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 20000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "KLock-Android")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location") ?: return@withContext null
                    conn.disconnect()
                    conn = null
                    redirects++
                    if (redirects > MAX_REDIRECTS) return@withContext null
                    currentUrl = location
                    continue
                }
                if (code !in 200..299) return@withContext null
                break
            }

            val totalBytes = conn.contentLengthLong
            var downloaded = 0L
            var lastPercent = -1
            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
            if (partFile.length() <= 0L) {
                partFile.delete()
                return@withContext null
            }
            targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            onProgress(100)
            targetFile
        } catch (_: Exception) {
            partFile.delete()
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    /**
     * Minimal pure-Kotlin RFC 8259 JSON parser so unit tests run directly on JVM without org.json.
     */
    private class MinimalJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') {
                    throw IllegalArgumentException("Expected string key at $pos")
                }
                val key = parseString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' at $pos")
                }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Bad unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape \\$esc")
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (!src.startsWith(literal, pos)) throw IllegalArgumentException("Invalid literal at $pos")
            pos += literal.length
            return value
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLongOrNull() ?: token.toDouble()
        }

        private fun skipWhitespace() {
            while (pos < src.length && (src[pos] == ' ' || src[pos] == '\n' || src[pos] == '\r' || src[pos] == '\t')) {
                pos++
            }
        }
    }
}

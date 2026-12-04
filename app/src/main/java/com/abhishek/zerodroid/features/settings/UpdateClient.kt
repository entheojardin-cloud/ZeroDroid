package com.abhishek.zerodroid.features.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.abhishek.zerodroid.BuildConfig
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

internal object UpdateClient {
    private const val API = "https://api.github.com/repos/entheojardin-cloud/ZeroDroid/releases/latest"
    private const val BASE = "https://github.com/entheojardin-cloud/ZeroDroid/releases/download/"
    private const val LIMIT = 150L * 1024 * 1024
    data class Release(val version: String, val code: Int, val sha256: String, val apkUrl: String, val notes: String)

    private fun connection(url: String): HttpsURLConnection {
        require(url.startsWith("https://"))
        return (URL(url).openConnection() as HttpsURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("User-Agent", "ZeroDroid-Update")
            instanceFollowRedirects = true
        }
    }

    private fun json(url: String): JSONObject {
        val c = connection(url)
        try {
            require(c.responseCode == 200) { "Update server unavailable (" + c.responseCode + ")" }
            val bytes = c.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(output.size() + n <= 512 * 1024) { "Update metadata too large" }
                    output.write(buffer, 0, n)
                }
                output.toByteArray()
            }
            return JSONObject(String(bytes, Charsets.UTF_8))
        } finally { c.disconnect() }
    }

    fun check(): Release? {
        val release = json(API)
        val tag = release.getString("tag_name")
        require(Regex("v2\\.0\\.0-alpha[0-9]+").matches(tag)) { "Unsupported release channel" }
        val assets = release.getJSONArray("assets")
        fun asset(name: String): String {
            for (i in 0 until assets.length()) {
                val item = assets.getJSONObject(i)
                if (item.getString("name") == name) {
                    val url = item.getString("browser_download_url")
                    require(url == BASE + tag + "/" + name)
                    return url
                }
            }
            error("Release is missing " + name)
        }
        val meta = json(asset("update.json"))
        val version = meta.getString("versionName")
        val code = meta.getInt("versionCode")
        val digest = meta.getString("sha256").lowercase()
        require(tag == "v" + version && meta.getString("applicationId") == BuildConfig.APPLICATION_ID)
        require(Regex("[a-f0-9]{64}").matches(digest))
        if (code <= BuildConfig.VERSION_CODE) return null
        return Release(version, code, digest, asset("ZeroDroid-update.apk"), release.optString("body").take(4000))
    }

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        return signatures.orEmpty().map { hex(MessageDigest.getInstance("SHA-256").digest(it.toByteArray())) }.toSet()
    }

    @Suppress("DEPRECATION")
    fun download(context: Context, release: Release, onProgress: (Int) -> Unit = {}): File {
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(directory, "update.apk")
        file.delete()
        val digest = MessageDigest.getInstance("SHA-256")
        val c = connection(release.apkUrl)
        try {
            require(c.responseCode == 200) { "APK download failed" }
            val length = c.contentLengthLong
            var reported = -1
            c.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(65536)
                    var total = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        total += n
                        require(total <= LIMIT) { "APK exceeds download limit" }
                        digest.update(buffer, 0, n)
                        output.write(buffer, 0, n)
                        if (length > 0) {
                            val percent = (total * 100 / length).toInt().coerceIn(0, 100)
                            if (percent != reported) { reported = percent; onProgress(percent) }
                        }
                    }
                }
            }
            require(hex(digest.digest()) == release.sha256) { "APK checksum mismatch" }
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
            val archive = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: error("Invalid APK")
            val installed = pm.getPackageInfo(context.packageName, flags)
            val code = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()
            require(archive.packageName == context.packageName && code == release.code.toLong() && code > BuildConfig.VERSION_CODE) { "APK identity or version mismatch" }
            val expected = signers(installed)
            require(expected.isNotEmpty() && expected == signers(archive)) { "Signing key mismatch. Do not uninstall before backing up data." }
            return file
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally { c.disconnect() }
    }

    fun install(context: Context, file: File) {
        require(context.packageManager.canRequestPackageInstalls()) { "Allow installs from ZeroDroid in Android settings first." }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }
}

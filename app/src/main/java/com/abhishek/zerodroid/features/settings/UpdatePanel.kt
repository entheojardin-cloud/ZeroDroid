package com.abhishek.zerodroid.features.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.BuildConfig
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdSwitchRow
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun UpdatePanel() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("update_preferences", 0) }
    var auto by remember { mutableStateOf(prefs.getBoolean("auto_check", false)) }
    var status by remember { mutableStateOf("Check the official ZeroDroid 2.0 release channel.") }
    var busy by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<UpdateClient.Release?>(null) }
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Int?>(null) }
    var verified by remember { mutableStateOf<java.io.File?>(null) }
    fun check() {
        if (busy) return
        busy = true
        release = null
        verified = null
        status = "Checking for updates…"
        scope.launch {
            try {
                release = withContext(Dispatchers.IO) { UpdateClient.check() }
                status = if (release == null) "You have the latest published version." else "Update available."
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { status = e.message ?: "Update check failed." }
            finally { busy = false }
        }
    }
    LaunchedEffect(auto) { if (auto) check() }
    ZdCard(verticalSpacing = 8.dp) {
        Text("Installed: " + BuildConfig.VERSION_NAME, style = ZdType.Label, color = ZdColors.Text)
        ZdSwitchRow(label = "Automatic checks", description = "Check when you open Settings; no background downloads.", checked = auto, onCheckedChange = { auto = it; prefs.edit().putBoolean("auto_check", it).apply() })
        Text(status, style = ZdType.Caption, color = ZdColors.Text2)
        Button(onClick = { check() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Check for updates") }
        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            progress?.let { Text("Download: $it%", style = ZdType.Caption, color = ZdColors.Text) }
        }
        release?.let { next ->
            Text(next.version, style = ZdType.Label, color = ZdColors.Accent)
            if (next.notes.isNotBlank()) Text(next.notes, style = ZdType.Caption, color = ZdColors.Text2)
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                if (!context.packageManager.canRequestPackageInstalls()) {
                    status = "Allow installs from this app, then return and tap Download and install."
                    runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))) }
                        .onFailure { status = "Open Android settings to allow installs from ZeroDroid." }
                } else {
                    busy = true
                    progress = null
                    status = "Downloading and verifying update…"
                    scope.launch {
                        try {
                            val file = withContext(Dispatchers.IO) {
                                UpdateClient.download(context, next) { percent ->
                                    scope.launch { progress = percent }
                                }
                            }
                            verified = file
                            UpdateClient.install(context, file)
                            status = "Verified APK. Confirm installation in Android."
                        } catch (e: CancellationException) { throw e }
                        catch (e: Exception) { status = e.message ?: "Update failed." }
                        finally { busy = false; progress = null }
                    }
                }
            }) { Text("Download and install") }
            verified?.let { file ->
                Button(enabled = !busy && file.exists(), modifier = Modifier.fillMaxWidth(), onClick = {
                    runCatching { UpdateClient.install(context, file) }
                        .onSuccess { status = "Confirm installation in Android." }
                        .onFailure { status = it.message ?: "Could not open Android installer." }
                }) { Text("Retry Android installer") }
            }
            ZdButton("Open official release in browser", enabled = !busy, onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/entheojardin-cloud/ZeroDroid/releases/tag/v" + next.version))) }
                    .onFailure { status = it.message ?: "Could not open browser." }
            })
        }
        Text("No silent installs. Android also verifies the signing identity before replacing the app.", style = ZdType.Caption, color = ZdColors.Text3)
    }
}

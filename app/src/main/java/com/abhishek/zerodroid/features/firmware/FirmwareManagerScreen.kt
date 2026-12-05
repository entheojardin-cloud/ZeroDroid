package com.abhishek.zerodroid.features.firmware

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FirmwareManagerScreen() {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val scope = rememberCoroutineScope()
    var inventory by remember { mutableStateOf(FirmwareInventory.load(context)) }
    var selected by remember { mutableStateOf<FirmwareInspection?>(null) }
    var expected by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("No file inspected.") }
    var busy by remember { mutableStateOf(false) }
    var restorePreview by remember { mutableStateOf<List<FirmwareInspection>?>(null) }
    fun record(result: FirmwareInspection) {
        inventory = FirmwareInventory.add(inventory, result)
        FirmwareInventory.save(context, inventory)
        selected = result
        expected = ""
        status = "Inspection finished. Compatibility remains unverified."
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            status = "Reading local file…"
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        } ?: "Selected binary"
                        resolver.openInputStream(uri)?.use { inspectFirmware(name, it) }
                            ?: error("Cannot open file")
                    }
                    record(result)
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    status = "Cannot inspect file. Check readability and the 64 MiB size limit."
                } finally {
                    busy = false
                }
            }
        }
    }
    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && !busy) {
            val snapshot = inventory.toList()
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        resolver.openOutputStream(uri, "wt")?.use { stream ->
                            stream.write(FirmwareInventoryBackup.encode(snapshot).toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open backup destination")
                    }
                    status = "Inventory backup exported: ${snapshot.size} records."
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    status = "Backup export failed."
                } finally {
                    busy = false
                }
            }
        }
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            scope.launch {
                try {
                    restorePreview = withContext(Dispatchers.IO) {
                        resolver.openInputStream(uri)?.use { FirmwareInventoryBackup.read(it) }
                            ?: error("Cannot open backup")
                    }
                    status = "Backup parsed. Review before restoring."
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    status = "Backup rejected: invalid, unreadable or too large. Inventory unchanged."
                } finally {
                    busy = false
                }
            }
        }
    }
    restorePreview?.let { imported ->
        val merged = FirmwareInventoryBackup.merge(inventory, imported)
        val added = merged.size - inventory.size
        AlertDialog(
            onDismissRequest = { restorePreview = null },
            title = { Text("Restore inventory metadata?") },
            text = { Text("${imported.size} records in backup; ${added} new records fit. Existing records are preserved. Imported hashes are untrusted metadata until independently verified.") },
            confirmButton = {
                TextButton(onClick = {
                    inventory = merged
                    FirmwareInventory.save(context, inventory)
                    restorePreview = null
                    status = "Restore finished: ${added} new records added."
                }) { Text("Merge records") }
            },
            dismissButton = { TextButton(onClick = { restorePreview = null }) { Text("Cancel") } }
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ZdCard {
            Text("Firmware Manager", style = ZdType.Title, color = ZdColors.Text)
            Text("Offline file inspection. Files are read, never executed, installed or written to a board.", color = ZdColors.Text2)
            Text("Maximum file size: 64 MiB. No broad storage permission required.", color = ZdColors.Text2)
            if (!busy) {
                ZdButton("Select local firmware file", onClick = { picker.launch(arrayOf("*/*")) })
                ZdButton("Inspect synthetic sample", onClick = {
                    busy = true
                    scope.launch {
                        try {
                            record(withContext(Dispatchers.IO) {
                                byteArrayOf(0xE9.toByte(), 0, 0, 0).inputStream().use {
                                    inspectFirmware("DEMO — synthetic bytes (not firmware)", it)
                                }
                            })
                        } finally {
                            busy = false
                        }
                    }
                })
            }
            Text(status, color = ZdColors.Text2)
        }
        selected?.let { item ->
            ZdCard {
                Text(item.name, style = ZdType.Heading, color = ZdColors.Text)
                Text("Size: ${item.bytes} bytes", color = ZdColors.Text2)
                Text(item.formatHint, color = ZdColors.Text2)
                Text("SHA-256: ${item.sha256}", color = ZdColors.Text)
                OutlinedTextField(value = expected, onValueChange = { expected = it.take(128) },
                    label = { Text("Trusted SHA-256 (optional)") }, singleLine = true)
                Text(item.compareHash(expected), color = ZdColors.Text2)
                Text("A matching hash is not a signature or a compatibility guarantee.", color = ZdColors.Text2)
                ZdButton("Share metadata report", onClick = {
                    val report = "ZeroDroid offline firmware inspection\nName: ${item.name}\nBytes: ${item.bytes}\nSHA-256: ${item.sha256}\n${item.formatHint}\n${item.compareHash(expected)}\nCompatibility not verified."
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, report)
                    }, "Share firmware metadata"))
                })
            }
        }
        ZdCard {
            Text("Saved inventory (${inventory.size})", style = ZdType.Heading, color = ZdColors.Text)
            Text("Saved on this device: metadata only, no firmware binaries or file access permissions.", color = ZdColors.Text2)
            inventory.forEach { item ->
                ZdButton(item.name, onClick = { selected = item; expected = "" })
            }
            if (inventory.isNotEmpty() && !busy) {
                ZdButton("Remove selected record", onClick = {
                    selected?.let { item ->
                        inventory = inventory.filterNot { it.name == item.name && it.sha256 == item.sha256 }
                        FirmwareInventory.save(context, inventory)
                        selected = null
                        expected = ""
                        status = "Record removed."
                    }
                })
                ZdButton("Clear inventory", onClick = {
                    inventory = emptyList()
                    FirmwareInventory.save(context, inventory)
                    selected = null
                    expected = ""
                    status = "Inventory cleared."
                })
            }
        }
        ZdCard {
            Text("Inventory backup and restore", style = ZdType.Heading, color = ZdColors.Text)
            Text("Portable JSON metadata only. No firmware images, hardware dumps, credentials or USB access are included.", color = ZdColors.Text2)
            if (!busy) {
                ZdButton("Export inventory backup", onClick = { backupPicker.launch("zerodroid-firmware-inventory.json") })
                ZdButton("Import inventory backup", onClick = { restorePicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) })
            }
        }
        ZdCard {
            Text("Hardware compatibility checklist", style = ZdType.Heading, color = ZdColors.Text)
            Text("ESP32-S3 development boards: exact model and flash configuration must be confirmed.", color = ZdColors.Text2)
            Text("T-Embed CC1101: firmware support not verified.", color = ZdColors.Text2)
            Text("T-Embed CC1101 Plus: hardware revision and manufacturer image must be verified independently.", color = ZdColors.Text2)
            Text("Before a future update: match board revision, confirm vendor source and image authenticity, and preserve a verified recovery copy.", color = ZdColors.Text2)
        }
        ZdCard {
            Text("Board readiness", style = ZdType.Heading, color = ZdColors.Text)
            Text("T-Embed CC1101 Plus: unverified. Confirm exact board revision and use manufacturer-approved firmware.", color = ZdColors.Text2)
            Text("Inventory backup is available. Physical firmware backup and recovery are not implemented. No flash operation is attempted.", color = ZdColors.Text2)
        }
    }
}

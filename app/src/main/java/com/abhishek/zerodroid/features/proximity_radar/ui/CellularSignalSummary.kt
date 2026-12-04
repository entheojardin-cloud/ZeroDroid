package com.abhishek.zerodroid.features.proximity_radar.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.abhishek.zerodroid.core.permission.PermissionUtils
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

private data class CellSummary(val count: Int, val registered: Int, val strongestRegistered: Int?)

@SuppressLint("MissingPermission")
private fun readSummary(context: Context): CellSummary {
    val manager = requireNotNull(context.getSystemService(TelephonyManager::class.java))
    val cells = manager.allCellInfo.orEmpty()
    val registered = cells.filter { it.isRegistered }
    // Only aggregate, no cell identifiers or subscriber data.
    val powers = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        registered.map { it.cellSignalStrength.dbm }.filter { it in -160..-20 }
    } else emptyList()
    return CellSummary(cells.size, registered.size, powers.maxOrNull())
}

@Composable
internal fun CellularSignalSummary() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val permissions = PermissionUtils.cellTowerPermissions()
    var summary by remember { mutableStateOf<CellSummary?>(null) }
    var status by remember { mutableStateOf("Not requested") }
    var loading by remember { mutableStateOf(false) }
    fun refresh() {
        loading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { readSummary(context) } }
            summary = result.getOrNull()
            status = if (result.isSuccess) "Android snapshot; may be cached" else "Unavailable"
            loading = false
        }
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) refresh()
        else status = "Permission not granted"
    }
    ZdCard {
        Text("Cellular snapshot", style = ZdType.Label, color = ZdColors.Accent)
        Text(status, style = ZdType.Caption, color = ZdColors.Text2)
        summary?.let {
            ZdStat("Reported cells", it.count.toString())
            ZdStat("Registered cells", it.registered.toString())
            ZdStat("Strongest registered power", it.strongestRegistered?.let { dbm -> "$dbm dBm" } ?: "Unavailable")
        }
        ZdButton("Refresh cellular summary", enabled = !loading, onClick = {
            if (permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) refresh()
            else request.launch(permissions.toTypedArray())
        })
        Text("Cellular power is separate from WiFi/BLE RSSI. This is not a location or direction measurement.", style = ZdType.Caption, color = ZdColors.Text2)
    }
}

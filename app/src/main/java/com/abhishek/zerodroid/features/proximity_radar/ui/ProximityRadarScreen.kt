package com.abhishek.zerodroid.features.proximity_radar.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.core.ui.zd.ZdChip
import com.abhishek.zerodroid.features.proximity_radar.domain.ProximityCalculator
import com.abhishek.zerodroid.features.proximity_radar.domain.RadarDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.abhishek.zerodroid.core.lifecycle.HardwareLifecycleEffect
import com.abhishek.zerodroid.core.permission.PermissionGate
import com.abhishek.zerodroid.core.permission.PermissionUtils
import com.abhishek.zerodroid.features.proximity_radar.domain.DeviceCategory
import com.abhishek.zerodroid.features.proximity_radar.domain.RadarState
import com.abhishek.zerodroid.features.proximity_radar.viewmodel.ProximityRadarViewModel
import com.abhishek.zerodroid.ui.theme.BackgroundDark
import com.abhishek.zerodroid.ui.theme.SurfaceDark
import com.abhishek.zerodroid.ui.theme.TerminalAmber
import com.abhishek.zerodroid.ui.theme.TerminalCyan
import com.abhishek.zerodroid.ui.theme.TerminalGreen
import com.abhishek.zerodroid.ui.theme.TerminalGreenDim
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdFootnote
import com.abhishek.zerodroid.core.ui.zd.ZdIcons
import com.abhishek.zerodroid.core.ui.zd.ZdListCard
import com.abhishek.zerodroid.core.ui.zd.ZdListRow
import com.abhishek.zerodroid.core.ui.zd.ZdSectionLabel
import com.abhishek.zerodroid.core.ui.zd.ZdSignal
import com.abhishek.zerodroid.core.ui.zd.ZdStatePanel
import com.abhishek.zerodroid.core.ui.zd.ZdTag
import com.abhishek.zerodroid.core.ui.zd.ZdToolScanBar
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.style.TextAlign
import java.util.Locale

// ---------------------------------------------------------------------------
// Entry point
// ---------------------------------------------------------------------------

@Composable
fun ProximityRadarScreen(
    viewModel: ProximityRadarViewModel = hiltViewModel()
) {
    val combinedPermissions = PermissionUtils.wifiPermissions()

    PermissionGate(
        permissions = combinedPermissions,
        rationale = "Android requires location permission to display WiFi scan results."
    ) {
        ProximityRadarContent(viewModel = viewModel)
    }
}

// ---------------------------------------------------------------------------
// Main content
// ---------------------------------------------------------------------------

@Composable
private fun ProximityRadarContent(viewModel: ProximityRadarViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf("All") }
    val blePermissions = PermissionUtils.blePermissions()
    var bleAllowed by rememberSaveable { mutableStateOf(blePermissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) }
    val requestBle = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        bleAllowed = blePermissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (bleAllowed && state.isScanning) viewModel.startScan()
    }
    val visible = state.devices.filter { filter == "All" || (filter == "WiFi" && it.category == DeviceCategory.WIFI_AP) || (filter == "BLE" && it.category != DeviceCategory.WIFI_AP) }
    val display = state.copy(devices = visible, nearestDevice = visible.maxByOrNull { it.rssi })

    HardwareLifecycleEffect(
        isActive = state.isScanning,
        onPause = viewModel::stopScan,
        onResume = viewModel::startScan
    )

    Column(Modifier.fillMaxSize()) {
        ZdToolScanBar(
            running = state.isScanning,
            onStart = viewModel::startScan,
            onStop = viewModel::stopScan,
            runningNote = if (state.demo) "Demo data" else "WiFi + optional BLE · ${state.devices.size} signals",
            idleNote = if (state.demo) "Demo data — not a real scan" else if (state.devices.isEmpty()) "Start a scan to see reported signals" else "Results retained, not live"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.error?.let { item { ZdFootnote(it, icon = ZdIcons.Warning) } }
            item {
                ZdCard {
                    ZdStat("WiFi source", state.wifiStatus)
                    ZdStat("BLE source", if (bleAllowed) state.bleStatus else "Permission not granted")
                    if (!bleAllowed) ZdButton("Enable optional Bluetooth scan", onClick = { requestBle.launch(blePermissions.toTypedArray()) })
                    if (state.demo) Text("DEMO DATA — not measured", style = ZdType.Label, color = ZdColors.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "WiFi", "BLE").forEach { label -> ZdChip(label, selected = filter == label, onClick = { filter = label }) }
                    }
                }
            }
            item { RadarView(state = display, onSelect = { selectedId = it.id }) }
            item { CellularSignalSummary() }
            visible.firstOrNull { it.id == selectedId }?.let { device ->
                item { SignalDetails(device, state.demo) }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZdTag("BLE ${state.bleCount}", color = ZdColors.Info, background = ZdColors.InfoBg, border = ZdColors.InfoBorder)
                    ZdTag("WiFi ${state.wifiCount}", color = ZdColors.Accent, background = ZdColors.AccentBg, border = ZdColors.AccentBorder)
                    Text("RSSI scale", style = ZdType.Path, color = ZdColors.Text3, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                }
            }
            if (visible.isEmpty()) {
                item {
                    ZdStatePanel(
                        kicker = if (state.isScanning) "Scanning" else "Ready",
                        icon = ZdIcons.Sweep,
                        iconTint = ZdColors.Accent,
                        iconBackground = ZdColors.AccentBg,
                        title = "Which signals are reported?",
                        body = "Displays reported WiFi and Bluetooth signal strength. The centre means stronger RSSI, not physical proximity.",
                        primaryAction = if (state.isScanning) null else "Start scan" to viewModel::startScan,
                        primaryIcon = ZdIcons.Play,
                        fullScreen = false
                    )
                }
            } else {
                item { ZdSectionLabel("Reported signals", trailingText = "${visible.size}") }
                item {
                    ZdListCard(visible.sortedByDescending { it.rssi }) { device ->
                        ZdListRow(
                            title = device.name,
                            subtitle = "${device.category.label()} · ${device.rssi} dBm",
                            onClick = { selectedId = device.id },
                            leading = { ZdSignal(device.rssi) },
                            trailing = if (device.id == state.nearestDevice?.id) {
                                { ZdTag("STRONGEST", color = ZdColors.Accent, background = ZdColors.AccentBg, border = ZdColors.AccentBorder) }
                            } else null
                        )
                    }
                }
            }
            item { ZdFootnote("Angles are arbitrary visual positions. RSSI is not distance or direction. WiFi results may be cached; BLE scans are time limited.") }
        }
    }
}

private fun DeviceCategory.label(): String = when (this) {
    DeviceCategory.WIFI_AP -> "WiFi"
    DeviceCategory.BLE_DEVICE -> "BLE"
    DeviceCategory.BLE_BEACON -> "Beacon"
    DeviceCategory.UNKNOWN -> "Unknown"
}

private fun formatMeters(m: Float): String = if (m < 10f) String.format(Locale.US, "%.1f m", m) else "${m.toInt()} m"

// ---------------------------------------------------------------------------
// Radar Canvas view
// ---------------------------------------------------------------------------

@Composable
private fun RadarView(state: RadarState, onSelect: (RadarDevice) -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "radarSweep")

    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

    // Pulsing scale for the nearest device dot
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val textMeasurer = rememberTextMeasurer()

    ZdCard(contentPadding = PaddingValues(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(BackgroundDark, shape = RoundedCornerShape(8.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .pointerInput(state.devices) {
                        detectTapGestures { tap ->
                            val radius = min(size.width, size.height) / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val closest = state.devices.minByOrNull { device -> (dotPosition(device, center, radius) - tap).getDistance() }
                            if (closest != null && (dotPosition(closest, center, radius) - tap).getDistance() <= 24.dp.toPx()) onSelect(closest)
                        }
                    }
            ) {
                val canvasCenter = center
                val radius = min(size.width, size.height) / 2f

                // -- Background circle -------------------------------------------
                drawCircle(
                    color = SurfaceDark,
                    radius = radius,
                    center = canvasCenter
                )

                // -- Concentric range rings --------------------------------------
                val ringFractions = listOf(0.33f, 0.66f, 1f)
                ringFractions.forEach { fraction ->
                    drawCircle(
                        color = TerminalGreen.copy(alpha = 0.15f),
                        radius = radius * fraction,
                        center = canvasCenter,
                        style = Stroke(width = 1f)
                    )
                }

                // -- Range ring distance labels ----------------------------------
                ringFractions.forEach { fraction ->
                    val distanceLabel = "${(-35 - 70 * fraction).toInt()} dBm"
                    val labelStyle = TextStyle(
                        color = TerminalGreenDim.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    val measured = textMeasurer.measure(distanceLabel, labelStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            canvasCenter.x + 4f,
                            canvasCenter.y - radius * fraction - measured.size.height
                        )
                    )
                }

                // -- Crosshair lines ---------------------------------------------
                val crosshairColor = TerminalGreen.copy(alpha = 0.1f)
                drawLine(
                    color = crosshairColor,
                    start = Offset(canvasCenter.x - radius, canvasCenter.y),
                    end = Offset(canvasCenter.x + radius, canvasCenter.y),
                    strokeWidth = 1f
                )
                drawLine(
                    color = crosshairColor,
                    start = Offset(canvasCenter.x, canvasCenter.y - radius),
                    end = Offset(canvasCenter.x, canvasCenter.y + radius),
                    strokeWidth = 1f
                )

                // -- Sweep line with fading trail --------------------------------
                if (state.isScanning) {
                    // Trail arc
                    rotate(degrees = sweepAngle - 30f, pivot = canvasCenter) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.7f to Color.Transparent,
                                    1f to TerminalGreen.copy(alpha = 0.3f)
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 30f,
                            useCenter = true,
                            topLeft = Offset(canvasCenter.x - radius, canvasCenter.y - radius),
                            size = Size(radius * 2, radius * 2)
                        )
                    }

                    // Sweep line
                    val sweepRad = Math.toRadians(sweepAngle.toDouble())
                    drawLine(
                        color = TerminalGreen.copy(alpha = 0.8f),
                        start = canvasCenter,
                        end = Offset(
                            canvasCenter.x + radius * cos(sweepRad).toFloat(),
                            canvasCenter.y + radius * sin(sweepRad).toFloat()
                        ),
                        strokeWidth = 2f
                    )
                }

                // -- Device dots -------------------------------------------------
                state.devices.forEach { device ->
                    val position = dotPosition(device, canvasCenter, radius)
                    val dotX = position.x
                    val dotY = position.y
                    val isNearest = device.id == state.nearestDevice?.id

                    val dotColor = when {
                        device.category == DeviceCategory.WIFI_AP -> TerminalCyan
                        else -> TerminalGreen
                    }

                    when (device.category) {
                        DeviceCategory.WIFI_AP -> {
                            // WiFi APs: small cyan squares
                            val halfSide = if (isNearest) 6f * pulseScale else 5f
                            drawRect(
                                color = dotColor,
                                topLeft = Offset(dotX - halfSide, dotY - halfSide),
                                size = Size(halfSide * 2, halfSide * 2)
                            )
                            if (isNearest) {
                                drawRect(
                                    color = dotColor.copy(alpha = 0.3f),
                                    topLeft = Offset(dotX - halfSide - 3f, dotY - halfSide - 3f),
                                    size = Size((halfSide + 3f) * 2, (halfSide + 3f) * 2),
                                    style = Stroke(width = 1.5f)
                                )
                            }
                        }
                        else -> {
                            // BLE devices / Beacons: small green circles
                            val dotRadius = if (isNearest) 6f * pulseScale else 4f
                            drawCircle(
                                color = dotColor,
                                radius = dotRadius,
                                center = Offset(dotX, dotY)
                            )
                            if (isNearest) {
                                drawCircle(
                                    color = dotColor.copy(alpha = 0.3f),
                                    radius = dotRadius + 4f,
                                    center = Offset(dotX, dotY),
                                    style = Stroke(width = 1.5f)
                                )
                            }
                        }
                    }
                }

                // -- Center "YOU" label ------------------------------------------
                val youStyle = TextStyle(
                    color = TerminalGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                val youMeasured = textMeasurer.measure("RSSI", youStyle)
                drawText(
                    textLayoutResult = youMeasured,
                    topLeft = Offset(
                        canvasCenter.x - youMeasured.size.width / 2f,
                        canvasCenter.y - youMeasured.size.height / 2f
                    )
                )

                // Center dot
                drawCircle(
                    color = TerminalGreen,
                    radius = 3f,
                    center = canvasCenter
                )
            }
        }
    }
}


private fun dotPosition(device: RadarDevice, center: Offset, radius: Float): Offset {
    val r = radius * ProximityCalculator.strengthRadius(device.rssi)
    val angle = Math.toRadians(device.angle.toDouble())
    return center + Offset(r * cos(angle).toFloat(), r * sin(angle).toFloat())
}

@Composable
private fun SignalDetails(device: RadarDevice, demo: Boolean) {
    ZdCard {
        Text(if (demo) "Demo signal details" else "Selected signal", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("Type", device.category.label())
        ZdStat("Name", device.name)
        ZdStat("Received signal", "${device.rssi} dBm")
        device.frequencyMhz?.let { ZdStat("Frequency", "$it MHz") }
        device.channel?.takeIf { it > 0 }?.let { ZdStat("WiFi channel", it.toString()) }
        Text("Signal strength varies with transmission power, obstacles and interference. Device type and position are not verified.", style = ZdType.Caption, color = ZdColors.Text2)
    }
}

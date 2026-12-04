package com.abhishek.zerodroid.features.proximity_radar.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abhishek.zerodroid.features.ble.domain.BleScanner
import com.abhishek.zerodroid.features.proximity_radar.domain.DeviceCategory
import com.abhishek.zerodroid.features.proximity_radar.domain.ProximityCalculator
import com.abhishek.zerodroid.features.proximity_radar.domain.RadarDevice
import com.abhishek.zerodroid.features.proximity_radar.domain.RadarState
import com.abhishek.zerodroid.features.wifi.domain.WifiScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.abhishek.zerodroid.core.debug.DemoDataBus
import com.abhishek.zerodroid.core.debug.DemoData
import com.abhishek.zerodroid.core.debug.observeDemoRequests

@HiltViewModel
class ProximityRadarViewModel @Inject constructor(
    private val bleScanner: BleScanner,
    private val wifiScanner: WifiScanner,
    private val demoBus: DemoDataBus
) : ViewModel() {

    private val _state = MutableStateFlow(RadarState())
    val state: StateFlow<RadarState> = _state.asStateFlow()

    private var bleScanJob: Job? = null
    private var wifiScanJob: Job? = null

    private val bleDevices = mutableMapOf<String, RadarDevice>()
    private val wifiDevices = mutableMapOf<String, RadarDevice>()

    fun toggleScan() {
        if (_state.value.isScanning) {
            stopScan()
        } else {
            startScan()
        }
    }

    fun startScan() {
        bleScanJob?.cancel()
        wifiScanJob?.cancel()
        bleDevices.clear()
        wifiDevices.clear()

        _state.value = RadarState(isScanning = true, bleStatus = "Scanning (30s)", wifiStatus = "Requesting scan results")

        bleScanJob = viewModelScope.launch {
            bleScanner.scan()
                .catch { e ->
                    _state.value = _state.value.copy(
                        bleStatus = "Unavailable or scan failed"
                    )
                }
                .collect { devices ->
                    devices.filter { ProximityCalculator.validRssi(it.rssi) }.forEach { ble ->
                        val category = ProximityCalculator.classifyBleDevice(ble.serviceUuids)
                        val distance = ProximityCalculator.estimateDistance(ble.rssi)
                        bleDevices[ble.address] = RadarDevice(
                            id = ble.address,
                            name = ble.displayName,
                            category = category,
                            rssi = ble.rssi,
                            estimatedDistanceM = distance,
                            angle = ProximityCalculator.stableAngle(ble.address),
                            lastSeen = ble.lastSeen,
                            signalPercent = ble.signalPercent
                        )
                    }
                    mergeAndUpdateState()
                }
            if (_state.value.bleStatus == "Scanning (30s)") _state.value = _state.value.copy(bleStatus = "Scan ended; results retained")
        }

        wifiScanJob = viewModelScope.launch {
            wifiScanner.scan()
                .catch { e ->
                    _state.value = _state.value.copy(
                        wifiStatus = "Unavailable or scan failed"
                    )
                }
                .collect { accessPoints ->
                    wifiDevices.clear()
                    _state.value = _state.value.copy(wifiStatus = "Latest Android results (may be cached)")
                    accessPoints.filter { ProximityCalculator.validRssi(it.rssi) }.forEach { ap ->
                        val distance = ProximityCalculator.estimateDistance(ap.rssi, txPower = -40)
                        wifiDevices[ap.bssid] = RadarDevice(
                            id = ap.bssid,
                            name = ap.ssid,
                            category = DeviceCategory.WIFI_AP,
                            rssi = ap.rssi,
                            estimatedDistanceM = distance,
                            angle = ProximityCalculator.stableAngle(ap.bssid),
                            lastSeen = System.currentTimeMillis(),
                            signalPercent = ap.signalPercent,
                            frequencyMhz = ap.frequency,
                            channel = ap.channel
                        )
                    }
                    mergeAndUpdateState()
                }
        }
    }

    fun stopScan() {
        bleScanJob?.cancel()
        wifiScanJob?.cancel()
        bleScanJob = null
        wifiScanJob = null
        _state.value = _state.value.copy(isScanning = false, wifiStatus = "Stopped; results retained", bleStatus = "Stopped; results retained")
    }

    private fun mergeAndUpdateState() {
        val allDevices = (bleDevices.values + wifiDevices.values)
            .sortedByDescending { it.rssi }

        val nearest = allDevices.firstOrNull()
        val scanRadius = ProximityCalculator.autoScanRadius(allDevices)

        _state.value = _state.value.copy(
            devices = allDevices,
            wifiCount = wifiDevices.size,
            bleCount = bleDevices.size,
            nearestDevice = nearest,
            scanRadius = scanRadius
        )
    }

    override fun onCleared() {
        stopScan()
    }

    init {
        observeDemoRequests(demoBus, DemoData.Routes.PROXIMITY_RADAR) { loadDemoData() }
    }

    /** Debug-only: replaces live state with [DemoData] so the populated UI can be verified without hardware. */
    private fun loadDemoData() {
        stopScan()
        val demo = DemoData.radarDevices
        _state.value = _state.value.copy(
            devices = demo,
            wifiCount = demo.count { it.category == DeviceCategory.WIFI_AP },
            bleCount = demo.count { it.category != DeviceCategory.WIFI_AP },
            nearestDevice = demo.maxByOrNull { it.rssi },
            demo = true,
            wifiStatus = "Demo data",
            bleStatus = "Demo data",
            error = null
        )
    }
}

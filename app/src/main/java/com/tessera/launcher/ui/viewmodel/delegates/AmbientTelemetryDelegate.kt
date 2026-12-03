package com.tessera.launcher.ui.viewmodel.delegates

import com.tessera.launcher.data.helper.RamInfo
import com.tessera.launcher.data.helper.SystemInfoHelper
import com.tessera.launcher.data.helper.runSuspendCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Delegado de telemetria ambiente (relógio via BroadcastReceiver, bateria e RAM sob demanda).
 * Mantém a observação de RAM estritamente vinculada à visibilidade da Tela Lateral (-1).
 */
class AmbientTelemetryDelegate(
    private val systemInfoHelper: SystemInfoHelper
) {
    private var timeBatteryJob: Job? = null
    private var ramJob: Job? = null

    fun startTimeAndBattery(
        scope: CoroutineScope,
        onTimeUpdated: (time: String, date: String) -> Unit,
        onBatteryUpdated: (percentage: Int, isCharging: Boolean) -> Unit
    ) {
        timeBatteryJob?.cancel()
        timeBatteryJob = scope.launch {
            launch {
                systemInfoHelper.observeTime()
                    .catch { }
                    .collect { (time, date) -> onTimeUpdated(time, date) }
            }
            launch {
                systemInfoHelper.observeBattery()
                    .catch { }
                    .collect { info -> onBatteryUpdated(info.percentage, info.isCharging) }
            }
        }
    }

    fun startRamObservation(
        scope: CoroutineScope,
        onRamUpdated: (RamInfo) -> Unit
    ) {
        if (ramJob?.isActive == true) return
        ramJob = scope.launch {
            runSuspendCatching {
                systemInfoHelper.observeRam()
                    .catch { }
                    .collect { ram -> onRamUpdated(ram) }
            }
        }
    }

    fun refreshRamOnce(
        scope: CoroutineScope,
        onRamUpdated: (RamInfo) -> Unit
    ) {
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runSuspendCatching {
                onRamUpdated(systemInfoHelper.getRamInfo())
            }
        }
    }

    fun stopRamObservation() {
        ramJob?.cancel()
        ramJob = null
    }
}

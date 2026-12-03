package com.tessera.launcher.data.helper

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class BatteryInfo(
    val percentage: Int,
    val isCharging: Boolean
)

@Immutable
data class RamInfo(
    val totalBytes: Long = 0L,
    val availBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val usedPercentage: Int = 0,
    val usedGb: Float = 0f,
    val totalGb: Float = 0f
)

class SystemInfoHelper(private val context: Context) {

    fun observeBattery(): Flow<BatteryInfo> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                intent?.let {
                    val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    val status = it.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL

                    val percentage = if (level >= 0 && scale > 0) {
                        (level * 100) / scale
                    } else {
                        100
                    }
                    trySend(BatteryInfo(percentage, isCharging))
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initialIntent = context.registerReceiver(receiver, filter)
        initialIntent?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val status = it.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val percentage = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            trySend(BatteryInfo(percentage, isCharging))
        }

        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }.distinctUntilChanged()

    /**
     * Observador reativo de horário baseado em eventos do sistema (`ACTION_TIME_TICK`,
     * `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`), eliminando o loop de wakeup de 1s na CPU.
     */
    fun observeTime(): Flow<Pair<String, String>> = callbackFlow {
        fun computeCurrent(): Pair<String, String> {
            val locale = Locale.getDefault()
            val timeFormat = SimpleDateFormat("HH:mm", locale)
            val dateFormat = SimpleDateFormat("EEEE, d 'de' MMMM", locale)
            val now = Date()
            val time = timeFormat.format(now)
            val date = dateFormat.format(now).replaceFirstChar { it.uppercase() }
            return time to date
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                trySend(computeCurrent())
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }

        context.registerReceiver(receiver, filter)
        trySend(computeCurrent())

        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }.distinctUntilChanged()

    fun getRamInfo(): RamInfo {
        return try {
            val memoryInfo = ActivityManager.MemoryInfo()
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            activityManager?.getMemoryInfo(memoryInfo)
            val total = memoryInfo.totalMem
            val avail = memoryInfo.availMem
            val used = (total - avail).coerceAtLeast(0L)
            val percentage = if (total > 0) ((used.toDouble() / total.toDouble()) * 100).toInt().coerceIn(0, 100) else 0
            val bytesInGb = 1024f * 1024f * 1024f
            RamInfo(
                totalBytes = total,
                availBytes = avail,
                usedBytes = used,
                usedPercentage = percentage,
                usedGb = used / bytesInGb,
                totalGb = total / bytesInGb
            )
        } catch (_: Exception) {
            RamInfo()
        }
    }

    fun observeRam(intervalMs: Long = 5_000L): Flow<RamInfo> = flow {
        while (true) {
            emit(getRamInfo())
            delay(intervalMs)
        }
    }.distinctUntilChanged { old, new ->
        old.usedPercentage == new.usedPercentage &&
            kotlin.math.abs(old.usedGb - new.usedGb) < 0.05f
    }.let { flow ->
        kotlinx.coroutines.flow.flowOn(flow, kotlinx.coroutines.Dispatchers.IO)
    }
}

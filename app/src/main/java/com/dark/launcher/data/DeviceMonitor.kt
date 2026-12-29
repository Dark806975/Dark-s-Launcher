package com.dark.launcher.data

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

data class DeviceStats(
    val usedRamBytes: Long,
    val totalRamBytes: Long,
    val batteryPercent: Int,
    val charging: Boolean,
)

/** Solo consulta mientras alguien recolecta el flujo (panel visible y launcher en pantalla). */
fun deviceStats(context: Context): Flow<DeviceStats> = flow {
    val activityManager = context.getSystemService(ActivityManager::class.java)
    val batteryManager = context.getSystemService(BatteryManager::class.java)
    val memory = ActivityManager.MemoryInfo()
    while (true) {
        activityManager.getMemoryInfo(memory)
        emit(
            DeviceStats(
                usedRamBytes = memory.totalMem - memory.availMem,
                totalRamBytes = memory.totalMem,
                batteryPercent = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
                charging = batteryManager.isCharging,
            )
        )
        delay(5_000)
    }
}.flowOn(Dispatchers.Default)

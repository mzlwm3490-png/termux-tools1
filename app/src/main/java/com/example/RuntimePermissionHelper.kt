package com.example

import android.app.Activity
import android.os.Build
import android.content.pm.PackageManager

object RuntimePermissionHelper {
    private val selected = listOf(
        "android.permission.POST_NOTIFICATIONS"
    )

    private fun supported(permission: String, sdk: Int): Boolean = when (permission) {
        "android.permission.POST_NOTIFICATIONS",
        "android.permission.NEARBY_WIFI_DEVICES",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO",
        "android.permission.BODY_SENSORS_BACKGROUND" -> sdk >= 33
        "android.permission.READ_MEDIA_VISUAL_USER_SELECTED" -> sdk >= 34
        "android.permission.BLUETOOTH_CONNECT",
        "android.permission.BLUETOOTH_SCAN",
        "android.permission.BLUETOOTH_ADVERTISE",
        "android.permission.UWB_RANGING" -> sdk >= 31
        "android.permission.ACCESS_BACKGROUND_LOCATION" -> sdk == 29
        "android.permission.ACCESS_MEDIA_LOCATION" -> sdk >= 29
        "android.permission.ACTIVITY_RECOGNITION" -> sdk >= 29
        "android.permission.READ_PHONE_NUMBERS",
        "android.permission.ANSWER_PHONE_CALLS" -> sdk >= 26
        "android.permission.READ_EXTERNAL_STORAGE" -> sdk < 33
        "android.permission.WRITE_EXTERNAL_STORAGE" -> sdk <= 28
        else -> true
    }

    fun request(activity: Activity) {
        if (Build.VERSION.SDK_INT < 23) return
        val sdk = Build.VERSION.SDK_INT
        val needs = selected.filter { permission ->
            if (!supported(permission, sdk)) return@filter false
            if (permission == "android.permission.ACCESS_BACKGROUND_LOCATION" && sdk >= 30) {
                val foregroundGranted = activity.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == PackageManager.PERMISSION_GRANTED ||
                    activity.checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == PackageManager.PERMISSION_GRANTED
                if (!foregroundGranted) return@filter false
            }
            activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED
        }
        if (needs.isNotEmpty()) activity.requestPermissions(needs.toTypedArray(), 8401)
    }
}

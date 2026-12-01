package com.example.utils

import android.os.Build

object DeviceUtils {
    fun getDeviceName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return if (model.startsWith(manufacturer, ignoreCase = true)) {
            model.ifBlank { "Android Device" }
        } else {
            "$manufacturer $model".trim().ifBlank { "Android Device" }
        }
    }
}

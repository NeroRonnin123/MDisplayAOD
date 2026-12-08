package com.NeroRonnin.mdisplayaod.model

import android.graphics.Bitmap

data class NotificationItem(
    val id: String,
    val appName: String,
    val title: String,
    val message: String,
    val appIcon: Bitmap? = null,
    val timestamp: Long = System.currentTimeMillis()
)
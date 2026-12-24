package com.midnightlock.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = Prefs(context)
        if (prefs.protectionEnabled && prefs.hasPin() &&
            Permissions.hasUsageAccess(context) && Permissions.hasOverlay(context)
        ) {
            LockService.start(context)
        }
    }
}

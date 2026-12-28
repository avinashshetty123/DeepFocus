package com.example.deepfocus.blocking

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.example.deepfocus.data.Store

/** Reads only the package name of the window that opened. No screen content. */
class BlockerService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        val store = Store(this)
        if (pkg == packageName || pkg !in store.blocked || store.active() == null) return
        store.logAttempt(pkg)
        startActivity(Intent(this, BlockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun onInterrupt() = Unit
}

fun isBlockerEnabled(context: Context): Boolean {
    val me = ComponentName(context, BlockerService::class.java)
    val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
    return enabled.orEmpty().split(':').any { ComponentName.unflattenFromString(it) == me }
}

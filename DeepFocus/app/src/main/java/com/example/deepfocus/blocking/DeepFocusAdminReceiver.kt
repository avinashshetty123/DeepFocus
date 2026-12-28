package com.example.deepfocus.blocking

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.example.deepfocus.data.Store

/**
 * Device admin receiver.
 * Being a device admin makes it impossible to uninstall DeepFocus without first
 * going to Settings → Security → Device admin apps and deactivating it manually.
 * During an active strict session we also block the deactivation request.
 */
class DeepFocusAdminReceiver : DeviceAdminReceiver() {

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val store = Store(context.applicationContext)
        return if (store.active()?.strict == true) {
            "A strict focus session is active. Finish or wait for it to end before removing admin rights."
        } else {
            "Removing admin rights will allow DeepFocus to be uninstalled."
        }
    }
}

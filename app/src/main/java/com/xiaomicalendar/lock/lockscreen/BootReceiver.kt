package com.xiaomicalendar.lock.lockscreen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.xiaomicalendar.lock.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = SettingsRepository(context).settingsFlow.first()
                    if (settings.lockScreenEnabled) {
                        LockScreenService.start(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

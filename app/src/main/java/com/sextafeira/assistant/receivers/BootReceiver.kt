package com.sextafeira.assistant.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.sextafeira.assistant.service.SextaFeiraService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val serviceIntent = Intent(context, SextaFeiraService::class.java)
            ContextCompat.startForegroundService(context, serviceIntent)
        }
    }
}

package com.tronx.liveupdatelab.adb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Exported only in debug builds. See src/debug/AndroidManifest.xml. */
class LabReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        Thread {
            try {
                LabCommands.handle(context.applicationContext, intent)
            } finally {
                pending.finish()
            }
        }.start()
    }
}

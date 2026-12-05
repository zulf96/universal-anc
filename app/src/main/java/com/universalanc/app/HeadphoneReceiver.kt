package com.universalanc.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class HeadphoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_HEADSET_PLUG -> {
                val state = intent.getIntExtra("state", -1)
                if (state == 1) {
                    Toast.makeText(context, "تم اكتشاف سماعة سلكية — ANC جاهز", Toast.LENGTH_SHORT).show()
                }
            }
            "android.bluetooth.device.action.ACL_CONNECTED" -> {
                Toast.makeText(context, "تم اكتشاف سماعة Bluetooth — ANC جاهز", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
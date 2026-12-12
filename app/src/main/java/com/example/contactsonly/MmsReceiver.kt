package com.example.contactsonly

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Default SMS app hote hole lagbe. MMS support ei version e nai.
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {}
}

package com.example.contactsonly

import android.app.Service
import android.content.Intent
import android.os.IBinder

class RespondService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}

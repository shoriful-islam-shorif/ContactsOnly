package com.example.contactsonly

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.app.Notification
import android.app.PendingIntent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(i)
        if (msgs.isNullOrEmpty()) return
        val from = msgs[0].originatingAddress ?: ""
        val body = msgs.joinToString("") { it.messageBody ?: "" }

        val allow = !Store.smsBlock(c) ||
                (Store.allowNamed(c) && Store.isNamedSender(from)) ||
                Store.isSaved(c, from)

        if (!allow) {
            Store.addBlocked(c, from, body)   // phone e dekhabe na, shudhu app er "Blocked" tab e thakbe
            return
        }

        // Default SMS app hole nijeke inbox e likhte hoy
        val v = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, from)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
        }
        try { c.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, v) } catch (_: Exception) {}

        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("sms", "Messages", NotificationManager.IMPORTANCE_HIGH))
        val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(c, "sms")
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(from).setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(pi).setAutoCancel(true).build()
        nm.notify(System.currentTimeMillis().toInt(), n)
    }
}

package com.example.contactsonly

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import org.json.JSONArray
import org.json.JSONObject

object Store {
    private fun p(c: Context) = c.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    fun callBlock(c: Context) = p(c).getBoolean("callBlock", true)
    fun setCallBlock(c: Context, v: Boolean) = p(c).edit().putBoolean("callBlock", v).apply()

    fun smsBlock(c: Context) = p(c).getBoolean("smsBlock", true)
    fun setSmsBlock(c: Context, v: Boolean) = p(c).edit().putBoolean("smsBlock", v).apply()

    // Bank/OTP/company er SMS (sender name e.g. "bKash") unsaved thake, tai default e allow
    fun allowNamed(c: Context) = p(c).getBoolean("allowNamed", true)
    fun setAllowNamed(c: Context, v: Boolean) = p(c).edit().putBoolean("allowNamed", v).apply()

    fun addBlocked(c: Context, from: String, body: String) {
        val arr = JSONArray(p(c).getString("blocked", "[]"))
        val o = JSONObject().put("from", from).put("body", body).put("t", System.currentTimeMillis())
        val out = JSONArray().put(o)
        for (i in 0 until minOf(arr.length(), 199)) out.put(arr.get(i))
        p(c).edit().putString("blocked", out.toString()).apply()
    }

    fun blocked(c: Context): List<JSONObject> {
        val arr = JSONArray(p(c).getString("blocked", "[]"))
        return (0 until arr.length()).map { arr.getJSONObject(it) }
    }

    fun clearBlocked(c: Context) = p(c).edit().putString("blocked", "[]").apply()

    /** Number ta contacts e saved ache kina. Permission na thakle true (jate shob block na hoy). */
    fun isSaved(c: Context, number: String): Boolean {
        if (c.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return true
        if (number.isBlank()) return false
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            c.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { it.count > 0 } ?: true
        } catch (e: Exception) { true }
    }

    fun isNamedSender(from: String) = from.any { it.isLetter() }
}

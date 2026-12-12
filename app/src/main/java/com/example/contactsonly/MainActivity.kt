package com.example.contactsonly

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Telephony
import android.telephony.SmsManager
import android.text.InputType
import android.view.View
import android.widget.*
import java.text.DateFormat
import java.util.Date

class MainActivity : Activity() {

    private lateinit var root: LinearLayout

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val sv = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }
        sv.addView(root)
        setContentView(sv)
        requestPermissions(arrayOf(
            Manifest.permission.READ_CONTACTS, Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS,
            Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onResume() { super.onResume(); build() }
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) { build() }
    @Deprecated("") override fun onActivityResult(r: Int, c: Int, d: android.content.Intent?) { build() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun title(t: String) = TextView(this).apply {
        text = t; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(20), 0, dp(6))
    }

    private fun hasRole(role: String): Boolean {
        val rm = getSystemService(RoleManager::class.java)
        return rm.isRoleAvailable(role) && rm.isRoleHeld(role)
    }

    private fun askRole(role: String) {
        val rm = getSystemService(RoleManager::class.java)
        if (rm.isRoleAvailable(role) && !rm.isRoleHeld(role))
            startActivityForResult(rm.createRequestRoleIntent(role), 10)
    }

    private fun build() {
        root.removeAllViews()

        root.addView(TextView(this).apply { text = "Contacts Only"; textSize = 24f; typeface = Typeface.DEFAULT_BOLD })

        // ---- Setup ----
        root.addView(title("Setup"))
        val callOk = hasRole(RoleManager.ROLE_CALL_SCREENING)
        val smsOk = hasRole(RoleManager.ROLE_SMS)
        root.addView(Button(this).apply {
            text = if (callOk) "✓ Call screening chalu ache" else "1. Call screening app hishebe set korun"
            isEnabled = !callOk
            setOnClickListener { askRole(RoleManager.ROLE_CALL_SCREENING) }
        })
        root.addView(Button(this).apply {
            text = if (smsOk) "✓ Default SMS app" else "2. Default SMS app hishebe set korun"
            isEnabled = !smsOk
            setOnClickListener { askRole(RoleManager.ROLE_SMS) }
        })
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            root.addView(TextView(this).apply {
                text = "⚠ Contacts permission dewa hoyni. Permission na dile kichu block hobe na."
            })
        }

        // ---- Switches ----
        root.addView(title("Settings"))
        root.addView(sw("Unsaved number er call block", Store.callBlock(this)) { Store.setCallBlock(this, it) })
        root.addView(sw("Unsaved number er SMS block", Store.smsBlock(this)) { Store.setSmsBlock(this, it) })
        root.addView(sw("Naam wala sender allow (bKash, bank, OTP)", Store.allowNamed(this)) { Store.setAllowNamed(this, it) })

        // ---- Send ----
        root.addView(title("SMS pathan"))
        val to = EditText(this).apply { hint = "Number"; inputType = InputType.TYPE_CLASS_PHONE }
        val msg = EditText(this).apply { hint = "Message" }
        root.addView(to); root.addView(msg)
        root.addView(Button(this).apply {
            text = "Send"
            setOnClickListener {
                val n = to.text.toString().trim(); val m = msg.text.toString()
                if (n.isEmpty() || m.isEmpty()) return@setOnClickListener
                try {
                    val sm = getSystemService(SmsManager::class.java)
                    sm.sendMultipartTextMessage(n, null, sm.divideMessage(m), null, null)
                    if (smsOk) contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, ContentValues().apply {
                        put(Telephony.Sms.ADDRESS, n); put(Telephony.Sms.BODY, m)
                        put(Telephony.Sms.DATE, System.currentTimeMillis())
                        put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                    })
                    msg.setText(""); Toast.makeText(context, "Pathano hoyeche", Toast.LENGTH_SHORT).show()
                    build()
                } catch (e: Exception) { Toast.makeText(context, "Fail: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        })

        // ---- Inbox ----
        root.addView(title("Inbox"))
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        var shown = 0
        try {
            contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                null, null, "date DESC")?.use { c ->
                while (c.moveToNext() && shown < 30) {
                    root.addView(row(c.getString(0) ?: "?", c.getString(1) ?: "", c.getLong(2), fmt))
                    shown++
                }
            }
        } catch (_: Exception) {}
        if (shown == 0) root.addView(TextView(this).apply { text = "Kono message nei (ba permission nei)" })

        // ---- Blocked ----
        root.addView(title("Blocked SMS"))
        val blocked = Store.blocked(this)
        if (blocked.isEmpty()) root.addView(TextView(this).apply { text = "Kichu block hoyni" })
        else {
            root.addView(Button(this).apply {
                text = "Blocked list clear korun"
                setOnClickListener { Store.clearBlocked(context); build() }
            })
            blocked.forEach { root.addView(row(it.getString("from"), it.getString("body"), it.getLong("t"), fmt)) }
        }
    }

    private fun sw(label: String, init: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        text = label; isChecked = init
        setOnCheckedChangeListener { _, v -> onChange(v) }
        setPadding(0, dp(6), 0, dp(6))
    }

    private fun row(from: String, body: String, t: Long, fmt: DateFormat): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(6))
            addView(TextView(context).apply { text = "$from  •  ${fmt.format(Date(t))}"; typeface = Typeface.DEFAULT_BOLD })
            addView(TextView(context).apply { text = body })
        }
}

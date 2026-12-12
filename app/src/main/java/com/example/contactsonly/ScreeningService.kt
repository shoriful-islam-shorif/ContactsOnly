package com.example.contactsonly

import android.telecom.Call
import android.telecom.CallScreeningService

class ScreeningService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        val builder = CallResponse.Builder()
        if (details.callDirection == Call.Details.DIRECTION_INCOMING && Store.callBlock(this)) {
            val number = details.handle?.schemeSpecificPart ?: ""
            if (!Store.isSaved(this, number)) {
                builder.setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipNotification(true)
            }
        }
        respondToCall(details, builder.build())
    }
}

package com.smartinbox.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Telephony.Sms.Intents.SMS_DELIVER_ACTION == intent.action) {
            // In a full implementation we would parse the SMS,
            // classify it, insert into DB and show notification.
            Log.d("SmartInbox", "SMS received")
        }
    }
}

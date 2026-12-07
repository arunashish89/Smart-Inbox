package com.smartinbox.app

import android.app.Application
import com.smartinbox.app.data.db.AppDatabase

class SmartInboxApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
    }
}

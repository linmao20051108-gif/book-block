package com.example.bookblock

import android.app.Application
import com.example.bookblock.data.LoanStore
import com.example.bookblock.data.Prefs
import com.example.bookblock.notify.Notifier

class BookBlockApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        store = LoanStore(this)
        prefs = Prefs(this)
        Notifier.ensureChannel(this)
    }

    companion object {
        lateinit var instance: BookBlockApp
            private set

        lateinit var store: LoanStore
            private set

        lateinit var prefs: Prefs
            private set
    }
}

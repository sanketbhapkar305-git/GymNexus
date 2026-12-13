package com.gymnexus.app

import android.app.Application
import com.gymnexus.app.data.GymDatabase
import com.gymnexus.app.data.Repository
import com.gymnexus.app.work.DueReminderWorker

class GymNexusApp : Application() {
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = Repository(GymDatabase.get(this), this)
        DueReminderWorker.createChannel(this)
        DueReminderWorker.schedule(this)
    }
}

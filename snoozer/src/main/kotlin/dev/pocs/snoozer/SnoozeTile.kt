package dev.pocs.snoozer

import android.app.PendingIntent
import android.content.Intent
import android.service.quicksettings.TileService

class SnoozeTile : TileService() {
    override fun onClick() {
        val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivityAndCollapse(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
    }
}

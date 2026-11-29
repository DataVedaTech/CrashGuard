package com.dataveda.crashguard.core.emergency

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.dataveda.crashguard.core.notifications.Notifier
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Foreground service that keeps the process alive and prevents CPU/sensor suspension during:
 * 1) Active incident live GPS location sharing ([ACTION_SHARING]).
 * 2) Women's Safety Pocket 3-Tap Shield monitoring while the screen is locked and in the pocket ([ACTION_WOMEN_SHIELD]).
 */
@AndroidEntryPoint
class IncidentService : Service() {

    @Inject lateinit var notifier: Notifier

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val isWomenShield = intent?.action == ACTION_WOMEN_SHIELD
        val notif = if (isWomenShield) notifier.womenShieldNotification() else notifier.sharingNotification()
        try {
            val fgsType = if (Build.VERSION.SDK_INT >= 34) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else if (Build.VERSION.SDK_INT >= 29) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else 0
            ServiceCompat.startForeground(
                this, Notifier.ID_SHARING, notif,
                fgsType,
            )
        } catch (e: Exception) {
            Log.w("IncidentService", "startForeground failed", e)
            stopSelf()
        }
        return START_STICKY
    }

    companion object {
        const val ACTION_SHARING = "com.dataveda.crashguard.ACTION_SHARING"
        const val ACTION_WOMEN_SHIELD = "com.dataveda.crashguard.ACTION_WOMEN_SHIELD"

        fun start(context: Context) =
            ContextCompat.startForegroundService(
                context,
                Intent(context, IncidentService::class.java).setAction(ACTION_SHARING)
            )

        fun startWomenShield(context: Context) =
            ContextCompat.startForegroundService(
                context,
                Intent(context, IncidentService::class.java).setAction(ACTION_WOMEN_SHIELD)
            )

        fun stop(context: Context) = context.stopService(Intent(context, IncidentService::class.java))
    }
}

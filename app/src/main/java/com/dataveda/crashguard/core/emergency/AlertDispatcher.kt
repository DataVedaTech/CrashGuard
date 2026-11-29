package com.dataveda.crashguard.core.emergency

import android.Manifest
import android.app.PendingIntent
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dataveda.crashguard.data.local.AlertDeliveryEntity
import com.dataveda.crashguard.data.local.ContactEntity
import com.dataveda.crashguard.data.local.SettingsRepository
import com.dataveda.crashguard.data.repository.IncidentRepository
import com.dataveda.crashguard.domain.models.AlertKind
import com.dataveda.crashguard.domain.models.DeliveryStatus
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

const val MAX_SMS_ATTEMPTS = 3

/**
 * Emergency alert dispatcher.
 *
 * Every delivery is persisted first (offline-safe), then:
 * - If SEND_SMS is granted, the SMS is sent automatically in the background via [SmsManager]. This is the
 *   only path that works when the user is unconscious. Status moves QUEUED -> SENDING, and [SmsSentReceiver]
 *   marks it SENT or FAILED from the radio's result (FAILED is retried up to [MAX_SMS_ATTEMPTS] times).
 * - Otherwise the default SMS app is opened pre-filled (needs a human to press Send) and the delivery is
 *   recorded as MANUAL_REQUIRED, never as SENT, so the SOS screen does not claim alerts went out.
 *
 * SEND_SMS is not one of the permissions Play Protect's enhanced fraud protection blocks for sideloaded APKs
 * (RECEIVE_SMS, READ_SMS, notification listener, accessibility). Google Play listing requires an approved
 * SMS permissions declaration.
 */
@Singleton
class AlertDispatcher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val incidents: IncidentRepository,
    private val settings: SettingsRepository,
) {
    fun canSendSms(smsEnabled: Boolean): Boolean =
        smsEnabled && context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    fun hasSendSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    suspend fun dispatch(incidentId: String, contacts: List<ContactEntity>, kind: AlertKind, message: String) {
        val smsReady = canSendSms(settings.current().smsEnabled)
        val autoSend = smsReady && hasSendSmsPermission()
        val manualPhones = mutableListOf<String>()

        contacts.forEach { c ->
            val id = incidents.addDelivery(
                AlertDeliveryEntity(
                    incidentId = incidentId,
                    contactId = c.id,
                    contactName = c.name,
                    phone = c.phone,
                    kind = kind,
                    message = message,
                    status = DeliveryStatus.QUEUED,
                    attempts = 0,
                )
            )
            when {
                !smsReady || c.phone.isBlank() ->
                    incidents.updateDelivery(id, DeliveryStatus.MANUAL_REQUIRED, "SMS disabled or empty phone")
                autoSend -> sendSms(id)
                else -> {
                    incidents.updateDelivery(id, DeliveryStatus.MANUAL_REQUIRED, "SEND_SMS permission not granted")
                    manualPhones += c.phone
                }
            }
        }

        // Fallback only: pre-addressed composer for the alerts a human can still send by hand.
        if (manualPhones.isNotEmpty() && (kind == AlertKind.INITIAL || kind == AlertKind.TEST || kind == AlertKind.SAFE)) {
            runCatching {
                context.startActivity(composeIntent(manualPhones, message))
            }.onFailure { e ->
                Log.w(TAG, "Unable to auto-open SMS composer intent", e)
            }
        }
    }

    /** Sends (or re-sends) one delivery automatically. Result arrives in [SmsSentReceiver]. */
    suspend fun sendSms(deliveryId: Long) {
        val d = incidents.delivery(deliveryId) ?: return
        if (d.attempts >= MAX_SMS_ATTEMPTS || d.phone.isBlank()) {
            incidents.updateDelivery(deliveryId, DeliveryStatus.FAILED, "Max attempts or empty phone")
            return
        }
        if (!hasSendSmsPermission()) {
            // Manual retry from the SOS screen without permission: open the composer, don't pretend it was sent.
            incidents.updateDelivery(deliveryId, DeliveryStatus.MANUAL_REQUIRED, "SEND_SMS permission not granted")
            runCatching { context.startActivity(composeIntent(listOf(d.phone), d.message)) }
            return
        }
        incidents.markAttempt(deliveryId) // status -> SENDING
        runCatching {
            val sms = smsManager()
            val parts = sms.divideMessage(d.message)
            val sentIntents = ArrayList<PendingIntent>(parts.size)
            parts.indices.forEach { i -> sentIntents += SmsSentReceiver.pendingIntent(context, deliveryId, i, parts.size) }
            sms.sendMultipartTextMessage(d.phone, null, parts, sentIntents, null)
        }.onFailure { e ->
            Log.w(TAG, "SMS send failed for delivery $deliveryId", e)
            incidents.updateDelivery(deliveryId, DeliveryStatus.FAILED, e.javaClass.simpleName)
            if (d.attempts + 1 < MAX_SMS_ATTEMPTS) scheduleRetry(context)
        }
    }

    @Suppress("DEPRECATION")
    private fun smsManager(): SmsManager =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getSystemService(SmsManager::class.java)
        else SmsManager.getDefault()

    /** Opens the default SMS app pre-filled for all contacts (no restricted SEND_SMS permission needed). */
    fun composeIntent(phones: List<String>, message: String): Intent {
        val sep = if (Build.MANUFACTURER.equals("samsung", true)) "," else ";"
        return Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phones.joinToString(sep)))
            .putExtra("sms_body", message)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun shareIntent(message: String): Intent =
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message), null
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    companion object {
        private const val TAG = "AlertDispatcher"

        fun scheduleRetry(context: Context) {
            val req = OneTimeWorkRequestBuilder<AlertRetryWorker>()
                .setInitialDelay(15, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("alert-retry", ExistingWorkPolicy.REPLACE, req)
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AlertRetryEntryPoint {
    fun incidents(): IncidentRepository
    fun dispatcher(): AlertDispatcher
}

/** Retries failed/queued SMS deliveries up to [MAX_SMS_ATTEMPTS] times. */
class AlertRetryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ep = EntryPointAccessors.fromApplication(applicationContext, AlertRetryEntryPoint::class.java)
        val pending = ep.incidents().pendingRetries(MAX_SMS_ATTEMPTS)
        pending.forEach { ep.dispatcher().sendSms(it.id) }
        return Result.success()
    }
}

/**
 * Receives the radio result for each SMS part. Any failed part marks the delivery FAILED and schedules a retry;
 * the last part succeeding marks it SENT (only if nothing failed first).
 */
class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val deliveryId = intent.getLongExtra(EXTRA_DELIVERY_ID, -1L)
        if (deliveryId < 0) return
        val part = intent.getIntExtra(EXTRA_PART, 0)
        val parts = intent.getIntExtra(EXTRA_PARTS, 1)
        // Read the result code BEFORE goAsync(): afterwards BroadcastReceiver.getResultCode() returns 0.
        val code = resultCode
        val ok = code == Activity.RESULT_OK
        val pending = goAsync()
        receiverScope.launch {
            try {
                val incidents = EntryPointAccessors.fromApplication(context.applicationContext, AlertRetryEntryPoint::class.java).incidents()
                val d = incidents.delivery(deliveryId) ?: return@launch
                if (!ok) {
                    incidents.updateDelivery(deliveryId, DeliveryStatus.FAILED, "Radio error $code (part ${part + 1}/$parts)")
                    if (d.attempts < MAX_SMS_ATTEMPTS) AlertDispatcher.scheduleRetry(context.applicationContext)
                } else if (part == parts - 1 && d.status == DeliveryStatus.SENDING) {
                    incidents.updateDelivery(deliveryId, DeliveryStatus.SENT)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_SMS_SENT = "com.dataveda.crashguard.SMS_SENT"
        private const val EXTRA_DELIVERY_ID = "delivery_id"
        private const val EXTRA_PART = "part"
        private const val EXTRA_PARTS = "parts"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun pendingIntent(context: Context, deliveryId: Long, part: Int, parts: Int): PendingIntent {
            val intent = Intent(context, SmsSentReceiver::class.java)
                .setAction(ACTION_SMS_SENT)
                .setData(Uri.parse("crashguard://sms/$deliveryId/$part")) // unique per part so intents don't collapse
                .putExtra(EXTRA_DELIVERY_ID, deliveryId)
                .putExtra(EXTRA_PART, part)
                .putExtra(EXTRA_PARTS, parts)
            return PendingIntent.getBroadcast(
                context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}

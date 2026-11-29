package com.dataveda.crashguard.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class LiveSensorTelemetry(
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 0f,
    val accelG: Double = 1.0,
    val peakG: Double = 1.0,
    val gyroDps: Double = 0.0,
    val peakGyroDps: Double = 0.0,
    val sampleCount: Long = 0,
    val active: Boolean = false,
    val pocketTapCount: Int = 0,
    val lastTapForceG: Double = 0.0,
)

/**
 * Hardware SensorManager wrapper that:
 * 1) Feeds high-frequency accelerometer + gyroscope samples to [CrashDetectionEngine] on a dedicated HandlerThread.
 * 2) Publishes real-time hardware telemetry ([telemetry]).
 * 3) Runs the Women's Safety 3x Forceful Pocket-Tap Detector (3 forceful taps within ~1 second) on a wake-locked
 *    background HandlerThread so it works even when the screen is locked and the phone is inside a pocket.
 */
@Singleton
class SensorMonitor @Inject constructor(@ApplicationContext private val context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val hasAccelerometer get() = accelerometer != null
    val hasGyroscope get() = gyroscope != null

    private val _telemetry = MutableStateFlow(LiveSensorTelemetry())
    val telemetry: StateFlow<LiveSensorTelemetry> = _telemetry.asStateFlow()

    private var thread: HandlerThread? = null
    private var listener: SensorEventListener? = null

    private var previewThread: HandlerThread? = null
    private var previewListener: SensorEventListener? = null
    private var pocketWakeLock: PowerManager.WakeLock? = null

    private var peakG = 1.0
    private var peakDps = 0.0
    private var samples = 0L

    fun resetPeaks() {
        peakG = 1.0
        peakDps = 0.0
        _telemetry.value = _telemetry.value.copy(peakG = 1.0, peakGyroDps = 0.0, pocketTapCount = 0)
    }

    /**
     * Starts hardware sensor streaming for trip monitoring and crash detection.
     * Timestamps delivered to callbacks are wall-clock millis so they align with GPS updates.
     */
    fun start(
        onAccel: (Long, Float, Float, Float) -> Unit,
        onGyro: (Long, Float, Float, Float) -> Unit,
    ) {
        stop()
        val t = HandlerThread("cg-sensors").also { it.start() }
        thread = t
        val handler = Handler(t.looper)
        val offset = System.currentTimeMillis() - SystemClock.elapsedRealtime()
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val ts = e.timestamp / 1_000_000L + offset
                when (e.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        val x = e.values[0]; val y = e.values[1]; val z = e.values[2]
                        updateAccelTelemetry(x, y, z)
                        onAccel(ts, x, y, z)
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        val x = e.values[0]; val y = e.values[1]; val z = e.values[2]
                        updateGyroTelemetry(x, y, z)
                        onGyro(ts, x, y, z)
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        listener = l
        accelerometer?.let { sensorManager.registerListener(l, it, SensorManager.SENSOR_DELAY_GAME, handler) }
        gyroscope?.let { sensorManager.registerListener(l, it, SensorManager.SENSOR_DELAY_GAME, handler) }
        _telemetry.value = _telemetry.value.copy(active = true)
    }

    /**
     * Hardware sensor listener for:
     * - Tester Mode Live Sensor Lab & Shake-to-Crash ([shakeThresholdG], [onShakeCrash]), AND/OR
     * - Women's Safety 3x Forceful Pocket-Tap SOS ([tripleTapForceG], [onTripleTapSos]):
     *   Detects 3 distinct forceful taps within 1,100 ms (~1 second) even while the screen is locked in a pocket.
     */
    fun startLiveInspector(
        shakeThresholdG: Double? = null,
        onShakeCrash: ((Double, Double) -> Unit)? = null,
        tripleTapForceG: Double? = null,
        onTripleTapSos: (() -> Unit)? = null,
    ) {
        stopLiveInspector()

        val ht = HandlerThread("cg-pocket-tap").also { it.start() }
        previewThread = ht
        val handler = Handler(ht.looper)

        // Hold PARTIAL_WAKE_LOCK when Women's Safety 3-Tap is armed so sensors stay active when screen is locked in pocket
        if (tripleTapForceG != null && onTripleTapSos != null) {
            runCatching {
                val wl = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RakshaKavach::PocketTapLock")
                wl.setReferenceCounted(false)
                wl.acquire(12 * 60 * 60 * 1000L) // up to 12 hours
                pocketWakeLock = wl
            }
        }

        var lastShakeTrigger = 0L
        var lastTripleTapSosTrigger = 0L

        // 3-Tap state machine variables
        val tapTimestamps = LongArray(3)
        var tapCount = 0
        var lastTapTime = 0L
        var waitingForValley = false
        var prevX = 0f
        var prevY = 0f
        var prevZ = 0f
        var hasPrev = false

        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                when (e.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        val x = e.values[0]; val y = e.values[1]; val z = e.values[2]
                        val g = updateAccelTelemetry(x, y, z)
                        val now = SystemClock.elapsedRealtime()

                        // High-frequency sample-to-sample impulse (jerk) for sharp pocket taps
                        val jerkG = if (hasPrev) {
                            val dx = x - prevX; val dy = y - prevY; val dz = z - prevZ
                            sqrt((dx * dx + dy * dy + dz * dz).toDouble()) / CrashDetectionEngine.GRAVITY
                        } else 0.0
                        prevX = x; prevY = y; prevZ = z; hasPrev = true

                        // Combined tap force metric: captures both direct g-spike and sharp knuckle/palm tap jerk
                        val tapForce = max(g, 1.0 + jerkG * 0.90)

                        // 1) Women's Safety 3x Forceful Tap Within 1 Second Detector
                        if (tripleTapForceG != null && onTripleTapSos != null) {
                            // Expire taps if more than 1,150 ms (~1 second) has elapsed since the previous tap
                            if (tapCount > 0 && now - lastTapTime > TRIPLE_TAP_WINDOW_MS) {
                                tapCount = 0
                                waitingForValley = false
                                _telemetry.value = _telemetry.value.copy(pocketTapCount = 0)
                            }

                            val valleyResetG = max(1.28, tripleTapForceG * 0.78)
                            if (waitingForValley) {
                                // Require brief decay between taps (or >= 110ms separation) so 1 tap doesn't count 3 times
                                if (tapForce < valleyResetG || now - lastTapTime >= 115L) {
                                    waitingForValley = false
                                }
                            }

                            if (!waitingForValley &&
                                tapForce >= tripleTapForceG &&
                                now - lastTapTime >= MIN_INTER_TAP_MS &&
                                now - lastTripleTapSosTrigger > 4_000L
                            ) {
                                if (tapCount == 0 || (now - tapTimestamps[0] <= TRIPLE_TAP_WINDOW_MS)) {
                                    tapTimestamps[tapCount] = now
                                    tapCount++
                                } else {
                                    // Shift window so the latest 3 taps within 1 second are evaluated
                                    tapTimestamps[0] = tapTimestamps[1]
                                    tapTimestamps[1] = now
                                    tapCount = 2
                                }
                                lastTapTime = now
                                waitingForValley = true
                                _telemetry.value = _telemetry.value.copy(
                                    pocketTapCount = tapCount,
                                    lastTapForceG = tapForce,
                                )

                                if (tapCount >= 3 && (tapTimestamps[2] - tapTimestamps[0] <= TRIPLE_TAP_WINDOW_MS)) {
                                    lastTripleTapSosTrigger = now
                                    tapCount = 0
                                    waitingForValley = false
                                    vibrateConfirm(isSos = true)
                                    wakeScreenForPocketSos()
                                    _telemetry.value = _telemetry.value.copy(pocketTapCount = 3, lastTapForceG = tapForce)
                                    onTripleTapSos()
                                } else {
                                    vibrateConfirm(isSos = false)
                                }
                            }
                        }

                        // 2) Tester Mode Single Shake-to-Crash Detector (only when tripleTap is not armed)
                        if (tripleTapForceG == null && shakeThresholdG != null && onShakeCrash != null) {
                            val wallNow = System.currentTimeMillis()
                            if (g >= shakeThresholdG && wallNow - lastShakeTrigger > 8_000L) {
                                lastShakeTrigger = wallNow
                                onShakeCrash(g, peakDps)
                            }
                        }
                    }
                    Sensor.TYPE_GYROSCOPE -> updateGyroTelemetry(e.values[0], e.values[1], e.values[2])
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        previewListener = l
        accelerometer?.let { sensorManager.registerListener(l, it, SensorManager.SENSOR_DELAY_GAME, handler) }
        gyroscope?.let { sensorManager.registerListener(l, it, SensorManager.SENSOR_DELAY_GAME, handler) }
        _telemetry.value = _telemetry.value.copy(active = true)
    }

    private fun vibrateConfirm(isSos: Boolean) {
        runCatching {
            val vib: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (isSos) {
                vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 80, 250), -1))
            } else {
                vib?.vibrate(VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenForPocketSos() {
        runCatching {
            val wl = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "RakshaKavach::PocketSosScreenWake"
            )
            wl.acquire(10_000L)
        }
    }

    fun stopLiveInspector() {
        previewListener?.let { sensorManager.unregisterListener(it) }
        previewListener = null
        previewThread?.quitSafely()
        previewThread = null
        runCatching {
            if (pocketWakeLock?.isHeld == true) pocketWakeLock?.release()
        }
        pocketWakeLock = null
        if (listener == null) {
            _telemetry.value = _telemetry.value.copy(active = false, pocketTapCount = 0)
        }
    }

    private fun updateAccelTelemetry(x: Float, y: Float, z: Float): Double {
        val g = sqrt((x * x + y * y + z * z).toDouble()) / CrashDetectionEngine.GRAVITY
        peakG = max(peakG, g)
        samples++
        if (samples % 4L == 0L) {
            _telemetry.value = _telemetry.value.copy(
                accelX = x, accelY = y, accelZ = z,
                accelG = g, peakG = peakG, sampleCount = samples, active = true,
            )
        }
        return g
    }

    private fun updateGyroTelemetry(x: Float, y: Float, z: Float) {
        val dps = Math.toDegrees(sqrt((x * x + y * y + z * z).toDouble()))
        peakDps = max(peakDps, dps)
        if (samples % 4L == 0L) {
            _telemetry.value = _telemetry.value.copy(gyroDps = dps, peakGyroDps = peakDps, active = true)
        }
    }

    /** Runs [block] on the sensor thread so engine access stays single-threaded. */
    fun post(block: () -> Unit) {
        thread?.looper?.let { Handler(it).post(block) } ?: block()
    }

    fun stop() {
        listener?.let { sensorManager.unregisterListener(it) }
        listener = null
        thread?.quitSafely()
        thread = null
        if (previewListener == null) {
            _telemetry.value = _telemetry.value.copy(active = false)
        }
    }

    companion object {
        /** 3 forceful taps must complete within ~1 second (1,150 ms tolerance for natural human 3-tap cadence). */
        const val TRIPLE_TAP_WINDOW_MS = 1_150L
        /** Minimum 85 ms gap between taps so a single tap's mechanical ringing doesn't count as multiple taps. */
        const val MIN_INTER_TAP_MS = 85L
    }
}

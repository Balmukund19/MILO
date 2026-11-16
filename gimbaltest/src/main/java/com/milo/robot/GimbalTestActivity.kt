package com.milo.robot

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

/** Small physical-only test app: no LLM, TTS, ASR, camera, or bundled models. */
class GimbalTestActivity : ComponentActivity(), SensorEventListener {
    private var controller: OsmoMobile2GimbalController? = null
    private lateinit var status: TextView
    private lateinit var diagnostics: TextView
    private lateinit var enable: Switch
    private lateinit var sensors: SensorManager
    private var timestamp = 0L
    private var degrees = 0f
    private val permissionResult = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (it.values.all { granted -> granted }) connect() else status.text = "Bluetooth permissions are required."
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(30, 35, 30, 35) }
        setContentView(ScrollView(this).apply { addView(root) })
        fun label(text: String) = TextView(this).apply { this.text = text; textSize = 18f; root.addView(this) }
        fun button(text: String, action: () -> Unit) = root.addView(Button(this).apply { this.text = text; setOnClickListener { action() } })
        label("MILO · DIRECT OSMO MOBILE 2 TEST")
        status = label("Connect the powered-on, paired Osmo Mobile 2.")
        diagnostics = label("Disconnected")
        button("CONNECT THE PAIRED OSMO") { connect() }
        enable = Switch(this).apply { text = "Enable motor control"; setOnCheckedChangeListener { _, checked -> controller?.armed = checked } }
        root.addView(enable)
        button("START ±45° MOVEMENT LOOP") { enable.isChecked = true; controller?.startMovementLoop() }
        button("STOP") { enable.isChecked = false; controller?.stopMovementLoop(); controller?.stop() }
        button("YAW LEFT") { controller?.drive(com.milo.core.Drive(-.08f, 0f)) }
        button("YAW RIGHT") { controller?.drive(com.milo.core.Drive(.08f, 0f)) }
        sensors = getSystemService(SENSOR_SERVICE) as SensorManager
    }

    private fun connect() {
        val needed = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (android.os.Build.VERSION.SDK_INT >= 31) needed += listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        val missing = needed.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) { permissionResult.launch(missing.toTypedArray()); return }
        if (controller == null) controller = OsmoMobile2GimbalController(this).apply { onStatus = { status.text = it } }
        controller?.connect()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GYROSCOPE) return
        if (timestamp != 0L) {
            val seconds = (event.timestamp - timestamp) / 1_000_000_000f
            val speed = kotlin.math.sqrt(event.values.sumOf { (it * it).toDouble() }.toFloat())
            degrees += speed * seconds * 57.29578f
            controller?.reportGyroMotion(degrees)
            diagnostics.text = "Connected: ${controller?.state?.connected == true} · Gyro travel: ${"%.1f".format(degrees)}°"
        }
        timestamp = event.timestamp
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    override fun onResume() { super.onResume(); sensors.registerListener(this, sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE), SensorManager.SENSOR_DELAY_GAME) }
    override fun onPause() { sensors.unregisterListener(this); enable.isChecked = false; controller?.disconnect(); super.onPause() }
    override fun onDestroy() { controller?.close(); super.onDestroy() }
}

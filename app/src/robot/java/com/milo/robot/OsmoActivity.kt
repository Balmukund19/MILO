package com.milo.robot

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.*
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.milo.core.*
import android.bluetooth.BluetoothDevice
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.util.Locale

class OsmoActivity:ComponentActivity(), SensorEventListener {
    private var controller:OsmoMobile2GimbalController?=null
    private lateinit var camera:CameraController
    private lateinit var status:TextView
    private lateinit var diagnostic:TextView
    private lateinit var armed:Switch
    private lateinit var follow:Switch
    private lateinit var calibrated:CheckBox
    private lateinit var reverseYaw:CheckBox
    private lateinit var reversePitch:CheckBox
    private lateinit var preview:PreviewView
    private var devices=listOf<BluetoothDevice>()
    private var target:FaceTarget?=null
    private val selector=FaceSelector()
    private val tracking=TrackingController()
    private val handler=Handler(Looper.getMainLooper())
    private var manual=Drive(); private var until=0L
    private var centering=false
    private lateinit var sensors:SensorManager
    private var gyroTimestamp=0L
    private var gyroDegrees=0f
    private val permissions=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if(result.values.all { it }) controller?.connect() else status.text="Bluetooth and location permissions are required for DJI scanning."
    }
    private val cameraPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if(granted) camera.start(preview) }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(24,48,24,48) }
        setContentView(ScrollView(this).apply { addView(root) })
        fun text(s:String)=TextView(this).apply { text=s; textSize=16f; root.addView(this) }
        fun button(s:String, action:()->Unit) { root.addView(Button(this).apply { text=s; setOnClickListener { runCatching(action).onFailure { status.text="Hardware unavailable: ${it.javaClass.simpleName}" } } }) }
        text("MILO · OSMO MOBILE 2")
        text("Physical hardware test. Mount and balance the phone before enabling motors. Initial DJI registration needs internet.")
        status=text("Register, select the gimbal, then test each axis at low speed.")
        diagnostic=text("Disconnected")
        button("Connect Osmo") {
            if(controller==null) controller=OsmoMobile2GimbalController(this).apply { onStatus={status.text=it}; onDevices={devices=it} }
            val needed=mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION)
            if(Build.VERSION.SDK_INT>=31) needed+=listOf(Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT)
            val missing=needed.filter { ContextCompat.checkSelfPermission(this,it)!=PackageManager.PERMISSION_GRANTED }
            if(missing.isEmpty()) controller?.connect() else permissions.launch(missing.toTypedArray())
        }
        armed=Switch(this).apply { text="Enable motor control"; setOnCheckedChangeListener { _,on -> controller?.armed=on; if(!on) stopMotion() } }; root.addView(armed)
        button("Start physical movement loop") { armed.isChecked=true; controller?.startMovementLoop() }
        button("STOP") { armed.isChecked=false; stopMotion() }
        button("Disconnect") { armed.isChecked=false; controller?.disconnect() }
        for((name,command) in listOf("Yaw −" to Drive(-.08f,0f),"Yaw +" to Drive(.08f,0f),"Pitch −" to Drive(0f,-.08f),"Pitch +" to Drive(0f,.08f))) {
            button(name) { follow.isChecked=false; centering=false; manual=command; until=SystemClock.elapsedRealtime()+300 }
        }
        button("Return to connection center") { follow.isChecked=false; centering=true; until=0 }
        calibrated=CheckBox(this).apply { text="I verified both axis directions" }; root.addView(calibrated)
        reverseYaw=CheckBox(this).apply { text="Reverse tracking yaw" }; root.addView(reverseYaw)
        reversePitch=CheckBox(this).apply { text="Reverse tracking pitch" }; root.addView(reversePitch)
        follow=Switch(this).apply { text="Follow face"; setOnCheckedChangeListener { _,on ->
            tracking.reset(); centering=false; until=0
            if(on && !calibrated.isChecked) { isChecked=false; status.text="Verify manual yaw/pitch direction before face following." }
        } }; root.addView(follow)
        button("Start front camera") {
            if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) camera.start(preview)
            else cameraPermission.launch(Manifest.permission.CAMERA)
        }
        preview=PreviewView(this); root.addView(preview,LinearLayout.LayoutParams(-1,400))
        camera=CameraController(this,this).apply {
            onFaces={ target=selector.select(it,SystemClock.elapsedRealtime()) }
            onStatus={status.text=it}; onError={ stopMotion(); status.text=it }
        }
        sensors=getSystemService(SENSOR_SERVICE) as SensorManager
    }
    private fun stopMotion() { manual=Drive(); until=0; centering=false; controller?.stopMovementLoop(); if(::follow.isInitialized) follow.isChecked=false; controller?.stop() }
    override fun onSensorChanged(event:SensorEvent) {
        if(event.sensor.type!=Sensor.TYPE_GYROSCOPE) return
        if(gyroTimestamp!=0L) {
            val seconds=(event.timestamp-gyroTimestamp)/1_000_000_000f
            val angularSpeed=kotlin.math.sqrt(event.values[0]*event.values[0]+event.values[1]*event.values[1]+event.values[2]*event.values[2])
            gyroDegrees+=angularSpeed*seconds*57.29578f; controller?.reportGyroMotion(gyroDegrees)
        }
        gyroTimestamp=event.timestamp
    }
    override fun onAccuracyChanged(sensor:Sensor?, accuracy:Int) {}
    private val loop=object:Runnable {
        override fun run() {
            val now=SystemClock.elapsedRealtime(); val c=controller
            if(c!=null) {
                if(!c.armed && armed.isChecked) armed.isChecked=false
                if(centering) c.center() else {
                    val raw=if(now<until) manual else if(follow.isChecked && calibrated.isChecked) tracking.update(target,now,.05f,.12f) else Drive()
                    c.drive(Drive(raw.yaw*(if(reverseYaw.isChecked) -1 else 1),raw.pitch*(if(reversePitch.isChecked) -1 else 1)))
                }
                diagnostic.text=String.format(Locale.US,"Connected: %s · Armed: %s\nRelative yaw %.1f° / pitch %.1f°\nCommand %.2f / %.2f",c.state.connected,c.armed,c.state.yaw,c.state.pitch,c.state.drive.yaw,c.state.drive.pitch)
            }
            handler.postDelayed(this,50)
        }
    }
    override fun onResume() { super.onResume(); sensors.registerListener(this,sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE),SensorManager.SENSOR_DELAY_GAME); handler.post(loop) }
    override fun onPause() { sensors.unregisterListener(this); handler.removeCallbacks(loop); armed.isChecked=false; stopMotion(); camera.stop(); controller?.disconnect(); super.onPause() }
    override fun onDestroy() { camera.close(); controller?.close(); super.onDestroy() }
}

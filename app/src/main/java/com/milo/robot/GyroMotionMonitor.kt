package com.milo.robot

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.util.Log
import kotlin.math.sqrt

/**
 * Reports rotation and calibrated angles. Calibration and photo settling use
 * motion state; continuous face following keeps reading the camera while moving.
 */
class GyroMotionMonitor(context: Context) : SensorEventListener {
    private val sensors=context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyro=sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    @Volatile private var movingUntil=0L
    @Volatile var radiansPerSecond=0f; private set
    private var receivedSample=false
    private var lastTimestamp=0L
    private var lastSampleMs=0L
    private val yawCalibration=FloatArray(3)
    private val pitchCalibration=FloatArray(3)
    private var yawAxis:FloatArray?=null
    private var pitchAxis:FloatArray?=null
    @Volatile var learningYaw=false
    @Volatile var learningPitch=false
    @Volatile var yawDegrees=0f; private set
    @Volatile var pitchDegrees=0f; private set
    val fresh get()=gyro!=null && SystemClock.elapsedRealtime()-lastSampleMs in 0..250L
    val anglesReady get()=yawAxis!=null && pitchAxis!=null && fresh
    fun beginCalibration() { clearCalibration(); yawCalibration.fill(0f);pitchCalibration.fill(0f) }
    fun clearCalibration() { yawAxis=null;pitchAxis=null;learningYaw=false;learningPitch=false;yawDegrees=0f;pitchDegrees=0f }
    fun finishCalibration(downSign:Float):Boolean {
        fun axis(values:FloatArray):FloatArray? {
            val length=sqrt(values.sumOf{(it*it).toDouble()}).toFloat()
            return if(length>.003f) FloatArray(3){values[it]/length} else null
        }
        yawAxis=axis(yawCalibration);pitchAxis=axis(pitchCalibration)?.map{it*downSign}?.toFloatArray()
        learningYaw=false;learningPitch=false;yawDegrees=0f;pitchDegrees=0f
        val yaw=yawAxis;val pitch=pitchAxis
        if(yaw!=null&&pitch!=null&&kotlin.math.abs((0..2).sumOf{(yaw[it]*pitch[it]).toDouble()})>.7){clearCalibration();return false}
        return anglesReady
    }

    fun start() {
        if(gyro==null) Log.e("MiloGyro","No gyroscope is available on this phone")
        else { sensors.registerListener(this,gyro,SensorManager.SENSOR_DELAY_GAME); Log.d("MiloGyro","Gyroscope stability gate started") }
    }
    fun stop() { sensors.unregisterListener(this); radiansPerSecond=0f; movingUntil=0L;lastTimestamp=0L;lastSampleMs=0L;clearCalibration() }
    fun isMoving(now:Long=SystemClock.elapsedRealtime())=now<movingUntil

    override fun onSensorChanged(event: SensorEvent) {
        val dt=if(lastTimestamp==0L)0f else ((event.timestamp-lastTimestamp)/1e9f).coerceIn(0f,.1f)
        lastTimestamp=event.timestamp;lastSampleMs=SystemClock.elapsedRealtime()
        for(i in 0..2) {
            val delta=event.values[i]*dt
            if(learningYaw)yawCalibration[i]+=delta
            if(learningPitch)pitchCalibration[i]+=delta
            yawAxis?.let{yawDegrees+=delta*it[i]*180f/Math.PI.toFloat()}
            pitchAxis?.let{pitchDegrees+=delta*it[i]*180f/Math.PI.toFloat()}
        }
        val v=sqrt(event.values[0]*event.values[0]+event.values[1]*event.values[1]+event.values[2]*event.values[2])
        radiansPerSecond=radiansPerSecond*.72f+v*.28f
        if(!receivedSample) { receivedSample=true; Log.d("MiloGyro","Gyroscope samples are arriving") }
        // About 5 degrees/sec.  Extend the hold after every moving sample so the
        // mechanical stabilizer has time to settle before another correction.
        if(radiansPerSecond>.085f) movingUntil=SystemClock.elapsedRealtime()+260L
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy:Int) = Unit
}

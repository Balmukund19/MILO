package com.milo.robot

import android.Manifest
import android.content.Context
import android.hardware.Sensor
import android.os.SystemClock
import com.milo.core.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSensor
import java.time.Duration

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class CalibrationRecoveryTest {
 @Before fun productionOnly(){assumeTrue(BuildConfig.PRODUCTION)}
 private fun field(name:String)=MainActivity::class.java.getDeclaredField(name).apply{isAccessible=true}
 private fun invoke(a:MainActivity,name:String)=MainActivity::class.java.getDeclaredMethod(name).apply{isAccessible=true}.invoke(a)
 private fun sensor(a:MainActivity,name:String)=GyroMotionMonitor::class.java.getDeclaredField(name).apply{isAccessible=true}
 private fun sample(a:MainActivity){sensor(a,"lastSampleMs").setLong(field("gyro").get(a),SystemClock.elapsedRealtime())}
 private fun prepare(a:MainActivity){
  shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
  (field("handler").get(a) as android.os.Handler).removeCallbacksAndMessages(null)
  field("gimbal").set(a,object:GimbalController{
   override val state=GimbalState(connected=true,session=7L)
   override fun connect(){};override fun disconnect(){};override fun stop(){}
   override fun center(){};override fun drive(command:Drive){}
  })
  field("connectedSession").setLong(a,7L)
  val gyro=field("gyro").get(a)
  sensor(a,"gyro").set(gyro,ShadowSensor.newInstance(Sensor.TYPE_GYROSCOPE))
  sensor(a,"yawAxis").set(gyro,floatArrayOf(1f,0f,0f));sensor(a,"pitchAxis").set(gyro,floatArrayOf(0f,1f,0f));sample(a)
  (field("tracking").get(a) as TrackingController).setRestMarker(FaceTarget(1,0f,0f,.2f,SystemClock.elapsedRealtime()))
  field("cameraOn").setBoolean(a,true)
 }
 private fun detectFace(a:MainActivity){(field("camera").get(a) as CameraController).onFaces(listOf(FaceTarget(1,0f,0f,.2f,SystemClock.elapsedRealtime())))}
 @Test fun calibrateReleasesInterruptedTableCameraAndWaitsForFreshFrontFace(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  try{
   prepare(a);(field("motionSession").get(a) as MotionSession).finishCalibration(true)
   val start=MainActivity::class.java.getDeclaredMethod("startSketch",String::class.java,Int::class.javaObjectType,Boolean::class.javaPrimitiveType,TableAction::class.java).apply{isAccessible=true}
   start.invoke(a,"look at my sketch",null,false,TableAction.LOOK)
   assertTrue(field("observationOwnsMotion").getBoolean(a));assertFalse(field("cameraOn").getBoolean(a))
   invoke(a,"startCalibration")
   val session=field("motionSession").get(a) as MotionSession
   assertFalse(field("observationOwnsMotion").getBoolean(a));assertFalse((field("sketch").get(a) as SketchSequence).active)
   assertTrue(field("cameraOn").getBoolean(a));assertFalse(session.calibrated);assertFalse(session.calibrating)
   val wait=field("calibrationWait").get(a) as Runnable
   detectFace(a);sample(a);wait.run()
   assertTrue(session.calibrating);assertFalse(session.calibrated);assertTrue((field("calibrator").get(a) as GimbalCameraCalibrator).running)
   assertNull(field("calibrationWait").get(a))
  }finally{c.pause().stop().destroy()}
 }
 @Test fun preparationDoesNotArmWithoutFreshGyroAndStopCancelsItsCallback(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  try{
   prepare(a);detectFace(a);sensor(a,"lastSampleMs").setLong(field("gyro").get(a),SystemClock.elapsedRealtime()-1000)
   invoke(a,"startCalibration")
   val session=field("motionSession").get(a) as MotionSession
   val wait=field("calibrationWait").get(a) as Runnable
   assertFalse(session.allowsMovement(true));assertFalse((field("calibrator").get(a) as GimbalCameraCalibrator).running)
   invoke(a,"stopAll");sample(a);detectFace(a);wait.run()
   assertNull(field("calibrationWait").get(a));assertFalse(session.allowsMovement(true))
  }finally{c.pause().stop().destroy()}
 }
 @Test fun missingFacePreparationTimesOutWithMovementLocked(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  try{
   prepare(a);invoke(a,"startCalibration")
   shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(4100))
   assertNull(field("calibrationWait").get(a));assertFalse((field("motionSession").get(a) as MotionSession).allowsMovement(true))
   assertFalse((field("calibrator").get(a) as GimbalCameraCalibrator).running)
  }finally{c.pause().stop().destroy()}
 }
 @Test fun calibrationRebasesOldHardwareTableLimitBeforeArmingPulses(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  val type=Class.forName("com.milo.robot.OsmoMobile2GimbalController")
  val hardware=type.getConstructor(Context::class.java).newInstance(a) as GimbalController
  try{
   prepare(a);detectFace(a)
   type.getDeclaredField("state").apply{isAccessible=true}.set(hardware,GimbalState(connected=true,session=7L,yaw=60f,pitch=70f))
   type.getDeclaredField("pitchLimit").apply{isAccessible=true}.setFloat(hardware,70f)
   field("gimbal").set(a,hardware)
   invoke(a,"startCalibration")
   assertTrue((field("motionSession").get(a) as MotionSession).calibrating)
   assertEquals(0f,hardware.state.yaw,0f);assertEquals(0f,hardware.state.pitch,0f)
   assertEquals(37.5f,type.getDeclaredField("pitchLimit").apply{isAccessible=true}.getFloat(hardware),0f)
   val drive=MotorGuard().apply(Drive(0f,.055f),true,true,hardware.state.yaw,hardware.state.pitch,1000,1000,1000,.05f,67.5f,37.5f)
   assertTrue("The old table limit must not block the new pitch pulse",drive.pitch>0f)
  }finally{c.pause().stop().destroy();type.getMethod("close").invoke(hardware)}
 }
}

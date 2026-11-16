package com.milo.robot

import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Switch
import com.milo.core.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class VideoDemoActivityTest {
 @Before fun videoEditionOnly(){assumeTrue(BuildConfig.VIDEO_DEMO)}
 private fun field(name:String)=MainActivity::class.java.getDeclaredField(name).apply{isAccessible=true}
 private fun children(v:View):List<View> = listOf(v)+if(v is ViewGroup)(0 until v.childCount).flatMap{children(v.getChildAt(it))}else emptyList()
 private fun invoke(a:MainActivity,name:String)=MainActivity::class.java.getDeclaredMethod(name).apply{isAccessible=true}.invoke(a)
 @Test fun actorSwitchArmsTheTakeAndTurningItOffInvalidatesPendingWork(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  val toggle=children(a.window.decorView).filterIsInstance<Switch>().first{it.text=="Actor mode"}
  val session=field("video").get(a) as VideoDemoSession
  toggle.isChecked=true;assertTrue(session.actor);assertFalse(session.interviewing)
  session.accept("Milo action","Hi, I am Milo.",DemoStory.OPENING)
  assertTrue(session.interviewing);val epoch=field("inputEpoch").getInt(a)
  toggle.isChecked=false;assertFalse(session.actor);assertFalse(session.interviewing)
  assertTrue(field("inputEpoch").getInt(a)>epoch)
  assertEquals("com.balmukund.milo.videodemo",a.packageName)
  c.pause().stop().destroy()
 }
 @Test fun stopButtonCancelsBedtimeBeforeItsNextRequest(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var requests=0
  field("openAi").set(a,OpenAiConversation{requests++;error("Canceled bedtime must not request another response")})
  val session=field("video").get(a) as VideoDemoSession
  session.accept("bedtime story","Once upon a time.",DemoStory.BEDTIME)
  invoke(a,"queueBedtimeSection");assertNotNull(field("bedtimeNext").get(a))
  children(a.window.decorView).filterIsInstance<Button>().first{it.text=="Stop story / cut"}.performClick()
  shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
  assertFalse(session.bedtime);assertNull(field("bedtimeNext").get(a));assertEquals(0,requests)
  c.pause().stop().destroy()
 }
 @Test fun voiceFailureDoesNotAdvanceAnAutomaticPaidStoryLoop(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  val session=field("video").get(a) as VideoDemoSession
  session.accept("bedtime story","Once upon a time.",DemoStory.BEDTIME);invoke(a,"queueBedtimeSection")
  val player=field("speech").get(a) as MiloSpeechPlayer
  MiloSpeechPlayer::class.java.getDeclaredMethod("fail",String::class.java).apply{isAccessible=true}.invoke(player,"TTS unavailable")
  assertFalse(session.bedtime);assertNull(field("bedtimeNext").get(a));assertFalse(player.lastSucceeded)
  c.pause().stop().destroy()
 }
 @Test fun requestUsesTheApiForAParaphrasedMovementAndStillRequiresCalibration(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var requests=0
  field("openAi").set(a,OpenAiConversation{body->
   requests++;assertTrue(body.getString("instructions").contains("API MOVEMENT INTENT"))
   """{"output":[{"content":[{"type":"output_text","text":"<head_demo> Watch how my head moves. <happy>"}]}]}"""
  })
  MainActivity::class.java.getDeclaredMethod("answer",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}.invoke(a,"Could you demonstrate the different ways your head moves?",null)
  (field("worker").get(a) as ExecutorService).submit{}.get(5,TimeUnit.SECONDS)
  shadowOf(Looper.getMainLooper()).idle()
  assertEquals(1,requests);assertFalse((field("headPerformance").get(a) as HeadPerformance).active)
  c.pause().stop().destroy()
 }
 @Test fun explicitHeadPerformanceOwnsTheDriveAndPreservesTheFollowSwitch(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var sent=Drive()
  val fake=object:GimbalController {
   override val state=GimbalState(connected=true,session=7L)
   override fun connect(){};override fun disconnect(){};override fun stop(){}
   override fun center(){};override fun drive(command:Drive){sent=command}
  }
  field("gimbal").set(a,fake);field("connectedSession").setLong(a,7L)
  (field("motionSession").get(a) as MotionSession).finishCalibration(true)
  val gyro=field("gyro").get(a)
  fun sensorField(name:String)=GyroMotionMonitor::class.java.getDeclaredField(name).apply{isAccessible=true}
  sensorField("gyro").set(gyro,org.robolectric.shadows.ShadowSensor.newInstance(android.hardware.Sensor.TYPE_GYROSCOPE))
  sensorField("yawAxis").set(gyro,floatArrayOf(1f,0f,0f));sensorField("pitchAxis").set(gyro,floatArrayOf(0f,1f,0f))
  sensorField("lastSampleMs").setLong(gyro,SystemClock.elapsedRealtime())
  val follow=children(a.window.decorView).filterIsInstance<Switch>().first{it.text=="Follow face"}
  follow.isChecked=true
  val start=MainActivity::class.java.getDeclaredMethod("performHead",HeadAct::class.java).apply{isAccessible=true}
  assertEquals(true,start.invoke(a,HeadAct.DEMONSTRATE))
  val performance=field("headPerformance").get(a) as HeadPerformance
  // The motor stays still until Android reports actual voice playback.
  assertEquals(Drive(),performance.update(0f,0f,true,true,true,false,SystemClock.elapsedRealtime()))
  invoke(a,"speakHeadCue")
  val player=field("speech").get(a) as MiloSpeechPlayer
  assertTrue(player.active)
  player.onStarted?.invoke()
  (field("loop").get(a) as Runnable).run()
  assertTrue(sent.yaw<0f);assertTrue(follow.isChecked)
  (field("headPerformance").get(a) as HeadPerformance).cancel()
  (field("loop").get(a) as Runnable).run();assertTrue(follow.isChecked)
  children(a.window.decorView).filterIsInstance<Button>().first{it.text=="Stop"}.performClick()
  assertFalse((field("headPerformance").get(a) as HeadPerformance).active);assertFalse(follow.isChecked)
  c.pause().stop().destroy()
 }
 @Test fun ordinarySpokenReplyListensForPartialMiloStopAndCancelsWithoutAnotherApiRequest(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var requests=0
  field("openAi").set(a,OpenAiConversation{requests++;error("Stop must be local")})
  val recognition=android.content.pm.ResolveInfo().apply {serviceInfo=android.content.pm.ServiceInfo().apply{packageName="test.recognizer";name="Recognizer"}}
  shadowOf(a.packageManager).addResolveInfoForIntent(android.content.Intent(android.speech.RecognitionService.SERVICE_INTERFACE),recognition)
  field("callActive").setBoolean(a,true);field("callGeneration").setInt(a,12)
  val speak=MainActivity::class.java.getDeclaredMethod("speak",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}
  speak.invoke(a,"Let me tell you about my head and my camera.",12)
  shadowOf(Looper.getMainLooper()).idle() // Android installs the recognition listener on its main queue.
  val player=field("speech").get(a) as MiloSpeechPlayer
  assertTrue(player.active);assertFalse((field("video").get(a) as VideoDemoSession).bedtime)
  val recognizer=org.robolectric.shadows.ShadowSpeechRecognizer.getLatestSpeechRecognizer()
  assertNotNull(recognizer)
  val mic=shadowOf(recognizer)
  assertTrue(mic.lastRecognizerIntent.getBooleanExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS,false))
  fun partial(text:String){mic.triggerOnPartialResults(android.os.Bundle().apply{putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION,arrayListOf(text))});shadowOf(Looper.getMainLooper()).idle()}
  partial("the rabbit said stop");assertTrue(player.active)
  partial("Milo stop");assertFalse(player.active)
  assertFalse((field("headPerformance").get(a) as HeadPerformance).active)
  assertEquals(0,requests)
  // A final result from the canceled recognizer cannot restart the conversation.
  mic.triggerOnResults(android.os.Bundle().apply{putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION,arrayListOf("tell me more"))})
  shadowOf(Looper.getMainLooper()).idle();assertEquals(0,requests)
  c.pause().stop().destroy()
 }
 @Test fun adaptiveObservationCanBeStoppedWhileWaitingForVisionWithoutSpeechPlaying(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  val recognition=android.content.pm.ResolveInfo().apply{serviceInfo=android.content.pm.ServiceInfo().apply{packageName="test.recognizer";name="Recognizer"}}
  shadowOf(a.packageManager).addResolveInfoForIntent(android.content.Intent(android.speech.RecognitionService.SERVICE_INTERFACE),recognition)
  field("callActive").setBoolean(a,true);field("callGeneration").setInt(a,7)
  field("adaptiveLook").setBoolean(a,true)
  val sequence=field("sketch").get(a) as SketchSequence
  val now=SystemClock.elapsedRealtime();sequence.startFront(now);sequence.update(0f,false,false,false,false,now+700);sequence.photoReady(now+800)
  assertEquals(SketchSequence.Phase.WAIT_REPLY,sequence.phase)
  val before=field("sketchToken").getInt(a)
  invoke(a,"listenForSpeechStop");shadowOf(Looper.getMainLooper()).idle()
  val recognizer=org.robolectric.shadows.ShadowSpeechRecognizer.getLatestSpeechRecognizer()
  shadowOf(recognizer).triggerOnPartialResults(android.os.Bundle().apply{putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION,arrayListOf("Milo stop"))})
  shadowOf(Looper.getMainLooper()).idle()
  assertFalse(sequence.active);assertFalse(field("adaptiveLook").getBoolean(a));assertTrue(field("sketchToken").getInt(a)>before)
  c.pause().stop().destroy()
 }
}

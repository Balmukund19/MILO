package com.milo.robot

import android.Manifest
import android.hardware.Sensor
import android.os.Looper
import android.os.SystemClock
import com.milo.core.*
import org.json.JSONArray
import org.json.JSONObject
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
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class ProductionVisionPipelineTest {
 @Before fun productionOnly(){assumeTrue(BuildConfig.PRODUCTION)}
 private fun field(name:String)=MainActivity::class.java.getDeclaredField(name).apply{isAccessible=true}
 private fun response(text:String)=JSONObject().put("output",JSONArray().put(JSONObject().put("content",JSONArray().put(JSONObject().put("type","output_text").put("text",text))))).toString()
 private fun imageCount(body:JSONObject):Int {
  val c=body.getJSONArray("input").getJSONObject(0).getJSONArray("content")
  return (0 until c.length()).count{c.getJSONObject(it).optString("type")=="input_image"}
 }
 private fun pipeline(api:OpenAiConversation,captureFailure:Boolean=false,timeout:Boolean=false,action:TableAction=TableAction.LOOK,words:String="look at my sketch",legacyRear:Boolean=false,look:LookGoal?=null):Pair<String,DemoStory>{
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  try{
   shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.CAMERA)
   (field("handler").get(a) as android.os.Handler).removeCallbacksAndMessages(null)
   (field("motionSession").get(a) as MotionSession).finishCalibration(true)
   field("connectedSession").setLong(a,7L)
   field("gimbal").set(a,object:GimbalController{
    override val state=GimbalState(connected=true,session=7L)
    override fun connect(){};override fun disconnect(){};override fun stop(){}
    override fun center(){};override fun drive(command:Drive){}
   })
   val gyro=field("gyro").get(a)
   fun sensor(name:String)=GyroMotionMonitor::class.java.getDeclaredField(name).apply{isAccessible=true}
   sensor("gyro").set(gyro,ShadowSensor.newInstance(Sensor.TYPE_GYROSCOPE))
   sensor("yawAxis").set(gyro,floatArrayOf(1f,0f,0f));sensor("pitchAxis").set(gyro,floatArrayOf(0f,1f,0f))
   sensor("lastSampleMs").setLong(gyro,SystemClock.elapsedRealtime())
   field("openAi").set(a,api)
   (field("sketchRear").get(a) as android.widget.Switch).isChecked=legacyRear
   var captures=0
   val capture:(Boolean,(Result<ByteArray>)->Unit)->Unit={rear,done->
    captures++;assertEquals("Selected lens for $words",look?.rear?: (action==TableAction.BEHIND),rear)
    done(if(captureFailure)Result.failure(IllegalStateException("synthetic camera failure")) else Result.success(javaClass.getResourceAsStream("/scene-memory/sketch.jpg")!!.use{it.readBytes()}))
   }
   field("capturePhoto").set(a,capture)
   MainActivity::class.java.getDeclaredMethod("startObservation",String::class.java,Int::class.javaObjectType,Boolean::class.javaPrimitiveType,TableAction::class.java,LookGoal::class.java).apply{isAccessible=true}.invoke(a,words,null,false,action,look)
   val sequence=field("sketch").get(a) as SketchSequence;val now=SystemClock.elapsedRealtime()
   val pitch=sequence.targetPitch;val yaw=sequence.targetYaw
   sequence.update(pitch,true,false,true,true,now+100,yaw);sequence.update(pitch,true,false,true,true,now+600,yaw)
   sequence.update(pitch,true,false,true,true,now+700,yaw);sequence.update(pitch,true,false,true,true,now+1500,yaw)
   assertEquals(SketchSequence.Phase.CAPTURE,sequence.phase)
   if(timeout){
    sensor("pitchDegrees").setFloat(gyro,70f)
    sequence.photoReady(SystemClock.elapsedRealtime()-60_000L)
    (field("loop").get(a) as Runnable).run()
   }else{
    MainActivity::class.java.getDeclaredMethod("captureSketch").apply{isAccessible=true}.invoke(a)
    (field("worker").get(a) as ExecutorService).submit{}.get(90,TimeUnit.SECONDS)
    assertEquals(1,captures)
   }
   shadowOf(Looper.getMainLooper()).idle()
   assertEquals("The capture/analysis outcome must reach speech",SketchSequence.Phase.SPEAK,sequence.phase)
   val speech=field("speech").get(a) as MiloSpeechPlayer
   assertTrue("Android speech must have queued output",speech.active)
   val lines=(field("diagnosticLines").get(a) as ArrayDeque<*>).joinToString("\n")
   return lines to (field("spokenDemoStory").get(a) as DemoStory)
  }finally{c.pause().stop().destroy()}
 }
 @Test fun tableAndSketchStayOnFrontDespiteLegacyToggleAndBehindKeepsRear(){
  for(words in listOf("look at the table","look at my sketch")){
   val result=pipeline(OpenAiConversation{response("<subject_found> Your drawing is here on the table. <curious>")},words=words,legacyRear=true)
   assertTrue(result.first.contains("Vision: response received"))
  }
  val api=OpenAiConversation{response("<subject_found> There is a red backpack behind me. <curious>")}
  pipeline(api,action=TableAction.BEHIND,words="look behind you")
  pipeline(api,words="look behind you",look=LookGoal(rear=true))
 }
 @Test fun successfulSketchCaptureStartsAStoryAndQueuesSpeech(){
  var requests=0
  val result=pipeline(OpenAiConversation{body->requests++;assertEquals(1,imageCount(body));response("<subject_found><story_short><scene_memory>A bunny drawing beside a carrot.</scene_memory> Your bunny found a little door under her carrot. <curious> She knocked, and someone inside whispered her name. <suspense>")})
  assertEquals(1,requests);assertEquals(DemoStory.SHORT,result.second);assertTrue(result.first.contains("little door"))
 }
 @Test fun cameraAndNetworkFailuresSpeakInsteadOfSilentlyReturning(){
  for(cameraFailed in listOf(true,false)){
   val result=pipeline(OpenAiConversation{throw java.io.IOException("synthetic network failure")},captureFailure=cameraFailed)
   assertEquals(DemoStory.CHAT,result.second);assertTrue(result.first.contains(if(cameraFailed)"couldn't get a clear view" else "couldn't finish looking"))
  }
 }
 @Test fun analysisTimeoutSpeaksWithoutDiscardingCalibration(){
  val result=pipeline(OpenAiConversation{error("A timeout must not start a request")},timeout=true)
  assertTrue(result.first.contains("couldn't finish looking"))
 }
 @Test fun liveProviderSketchPassesThroughTheActivityAndQueuesStorySpeech(){
  assumeTrue(System.getenv("MILO_VIDEO_LIVE_TESTS")=="1")
  val transport=OpenAiConversation()
  val request=OpenAiConversation::class.java.getDeclaredMethod("request",JSONObject::class.java).apply{isAccessible=true}
  var calls=0;var uploads=0
  val result=pipeline(OpenAiConversation{body->calls++;uploads+=imageCount(body);request.invoke(transport,body) as String})
  assertEquals(1,uploads);assertEquals(DemoStory.SHORT,result.second)
  assertTrue(result.first,Regex("(?i)bunny|rabbit").containsMatchIn(result.first))
  assertTrue(result.first.contains("Vision: response received"))
  println("LIVE SKETCH TO SPEECH: calls=$calls imageUploads=$uploads\n${result.first}")
 }
}

package com.milo.robot

import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.Switch
import android.widget.TextView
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

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class ProductionActivityTest {
 @Before fun productionOnly(){assumeTrue(BuildConfig.PRODUCTION)}
 private fun field(name:String)=MainActivity::class.java.getDeclaredField(name).apply{isAccessible=true}
 private fun invoke(a:MainActivity,name:String)=MainActivity::class.java.getDeclaredMethod(name).apply{isAccessible=true}.invoke(a)
 private fun children(v:View):List<View> = listOf(v)+if(v is ViewGroup)(0 until v.childCount).flatMap{children(v.getChildAt(it))}else emptyList()
 @Test fun regularAppStartsInVisualStandbyAndHasNoActorMode(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  shadowOf(Looper.getMainLooper()).idle()
  assertEquals("com.balmukund.milo",a.packageName)
  assertFalse(children(a.window.decorView).filterIsInstance<Switch>().any{it.text=="Actor mode"})
  assertEquals(ProductionPresence.Phase.SLEEP,(field("presence").get(a) as ProductionPresence).phase(SystemClock.elapsedRealtime()))
  assertEquals("Dozing",(field("face").get(a) as RobotView).expression)
  assertFalse((field("motionSession").get(a) as MotionSession).calibrated)
  invoke(a,"productionActivity");assertTrue((field("presence").get(a) as ProductionPresence).phase(SystemClock.elapsedRealtime()) in setOf(ProductionPresence.Phase.WAKING,ProductionPresence.Phase.AWAKE))
  assertFalse((field("motionSession").get(a) as MotionSession).calibrated)
  c.pause().stop().destroy()
 }
 @Test fun byeIsHandledLocallyAndReturnsToStandbyAfterVoice(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var requests=0
  field("openAi").set(a,OpenAiConversation{requests++;error("Goodbye must be local")})
  MainActivity::class.java.getDeclaredMethod("answer",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}.invoke(a,"bye my love",null)
  assertTrue(field("productionGoodbye").getBoolean(a));assertEquals(0,requests)
  val player=field("speech").get(a) as MiloSpeechPlayer
  MiloSpeechPlayer::class.java.getDeclaredMethod("fail",String::class.java).apply{isAccessible=true}.invoke(player,"test completion")
  assertFalse(field("productionGoodbye").getBoolean(a));assertEquals(ProductionPresence.Phase.BORED,(field("presence").get(a) as ProductionPresence).phase(SystemClock.elapsedRealtime()))
  assertFalse((field("productionThinking").get(a) as Boolean))
  c.pause().stop().destroy()
 }
 @Test fun hearAndSeeChecksUseLocalSignalsInsteadOfCameraRequestsOrPointingPrompts(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var requests=0
  field("openAi").set(a,OpenAiConversation{requests++;error("Sensory checks must be local")})
  val submit=MainActivity::class.java.getDeclaredMethod("answer",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}
  field("recentPhoto").set(a,byteArrayOf(1))
  submit.invoke(a,"can you here me",null)
  assertTrue(children(a.window.decorView).filterIsInstance<TextView>().any{it.text.toString()=="Milo: Yes, I can hear you!"})
  field("cameraOn").setBoolean(a,true);field("target").set(a,FaceTarget(1,.5f,.5f,.2f,SystemClock.elapsedRealtime()))
  submit.invoke(a,"can you see me",null)
  assertTrue(children(a.window.decorView).filterIsInstance<TextView>().any{it.text.toString()=="Milo: Yes, I can see you!"})
  assertEquals(0,requests);assertNull(field("recentPhoto").get(a));assertFalse((field("sketch").get(a) as SketchSequence).active)
  field("cameraOn").setBoolean(a,false)
  c.pause().stop().destroy()
 }
 @Test fun unfinishedStoryMoodSurvivesIdleAndThinkingButGoodbyeReleasesIt(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
  (field("controls").get(a) as View).visibility=View.GONE
  field("storyMood").set(a,FaceEmotion.SAD)
  val frame=MainActivity::class.java.getDeclaredMethod("productionFrame",Long::class.javaPrimitiveType).apply{isAccessible=true}
  frame.invoke(a,SystemClock.elapsedRealtime()+60_000)
  assertEquals("Sad",(field("face").get(a) as RobotView).expression)
  field("productionThinking").setBoolean(a,true);frame.invoke(a,SystemClock.elapsedRealtime()+61_000)
  assertEquals("Sad",(field("face").get(a) as RobotView).expression)
  MainActivity::class.java.getDeclaredMethod("answer",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}.invoke(a,"bye Milo",null)
  assertNull(field("storyMood").get(a))
  c.pause().stop().destroy()
 }
 @Test fun tableFollowUpUsesStoredSceneWithoutStartingAnotherObservation(){
  val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var requests=0
  (field("sceneMemory").get(a) as SceneMemory).remember("look around","left/right/front","A tablet on the table shows a weather forecast.",0)
  field("openAi").set(a,OpenAiConversation{body->
   requests++;assertFalse(body.toString().contains("input_image"));assertTrue(body.toString().contains("weather forecast"))
   """{"output":[{"content":[{"type":"output_text","text":"Your tablet showed a weather forecast. <curious>"}]}]}"""
  })
  MainActivity::class.java.getDeclaredMethod("answer",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}.invoke(a,"what is on the tablet",null)
  (field("worker").get(a) as java.util.concurrent.ExecutorService).submit{}.get(5,java.util.concurrent.TimeUnit.SECONDS)
  shadowOf(Looper.getMainLooper()).idle()
  assertEquals(1,requests);assertFalse((field("sketch").get(a) as SketchSequence).active)
  assertTrue(children(a.window.decorView).filterIsInstance<TextView>().any{it.text.toString().contains("Milo: Your tablet showed a weather forecast.")})
  c.pause().stop().destroy()
 }
}

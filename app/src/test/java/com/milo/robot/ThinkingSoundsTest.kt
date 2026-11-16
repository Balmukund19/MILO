package com.milo.robot

import android.media.MediaPlayer
import android.os.Looper
import java.io.File
import java.time.Duration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class ThinkingSoundsTest {
 @Test fun stalledFillerCannotSwallowTheGeneratedReply(){
  val s=sounds();s.start();shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(850))
  player(s)!!.pause();var replies=0;s.finish{replies++}
  shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(6100))
  assertEquals(1,replies);assertNull(player(s));s.close()
 }
 private fun sounds():ThinkingSounds {
  val context=RuntimeEnvironment.getApplication()
  repeat(4){i->
   val file=File(context.cacheDir,"milo-thinking-v1-$i.wav");file.writeBytes(ByteArray(45))
   ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(file.absolutePath),ShadowMediaPlayer.MediaInfo(1000,100))
  }
  return ThinkingSounds(context,SpeechAnimation())
 }
 private fun player(s:ThinkingSounds)=ThinkingSounds::class.java.getDeclaredField("player").apply{isAccessible=true}.get(s) as MediaPlayer?
 @Test fun readyReplyWaitsForPreparingClipAndNoSecondFillerStarts(){
  val s=sounds();s.start();shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(700))
  assertNotNull(player(s));var replies=0;s.finish{replies++}
  assertEquals(0,replies)
  shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1200))
  assertEquals(1,replies);assertNull(player(s))
  shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))
  assertNull(player(s));assertEquals(1,replies);s.close()
 }
 @Test fun fastReplyDoesNotWaitForAnUnstartedFiller(){
  val s=sounds();s.start();var replied=false;s.finish{replied=true}
  assertTrue(replied);shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))
  assertNull(player(s));s.close()
 }
 @Test fun cancellationDiscardsQueuedReplyAndPlaybackFailureReleasesIt(){
  val s=sounds();s.start();shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(850))
  var replies=0;s.finish{replies++};s.stop()
  shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));assertEquals(0,replies)
  s.start();shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(850))
  s.finish{replies++};shadowOf(player(s)!!).invokeErrorListener(1,0)
  assertEquals(1,replies);assertNull(player(s));s.close()
 }
}

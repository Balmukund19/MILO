package com.milo.robot

import com.milo.core.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class ProductionLiveTest {
 @Test fun actualProviderUsesShortHappyNameCorrectedConversationAndSimpleExpressiveStories(){
  assumeTrue(BuildConfig.PRODUCTION&&System.getenv("MILO_VIDEO_LIVE_TESTS")=="1")
  val api=OpenAiConversation()
  val hi=api.reply("Hi my love, can we play a game?",emptyList(),demo=DemoTurn(production=true))
  assertTrue(VideoDemoPrompt.wordCount(hi.beats)<=24);assertFalse(hi.speech.lowercase().contains("my love"));assertFalse(hi.beats.any{it.emotion==FaceEmotion.CALM})
  val story=api.reply("Tell me a little story about a rabbit.",emptyList(),demo=DemoTurn(DemoStory.SHORT,explicitSize=true,production=true))
  println("LIVE STORY count=${VideoDemoPrompt.wordCount(story.beats)}: ${story.speech}; moods=${story.beats.map{it.emotion}}")
  assertTrue(story.speech,VideoDemoPrompt.wordCount(story.beats) in 48..64);assertTrue(story.speech.endsWith("Want to know what happens next?"));assertEquals(story.beats[story.beats.lastIndex-1].emotion,story.beats.last().emotion)
  val self=api.reply("How does your moving head work?",emptyList(),demo=DemoTurn(production=true))
  assertTrue(VideoDemoPrompt.wordCount(self.beats)<=24);assertTrue(self.beats.any{it.emotion==FaceEmotion.CURIOUS});assertFalse(self.beats.any{it.emotion==FaceEmotion.CALM})
  val chat=api.reply("are you sleeping",listOf("look here [Photo: old view]" to "I can't see it. Can you point it out?"),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationContext="Additional views allowed: 3")
  assertNull(chat.look);assertEquals(TableAction.NONE,chat.visualAction);assertFalse(chat.speech.lowercase().contains("point"))
  val look=api.reply("Look at my laptop on the right side of the table.",emptyList(),demo=DemoTurn(production=true))
  assertNotNull(look.look);assertTrue(look.look!!.yaw>0f&&look.look!!.pitch>0f)
  println("PRODUCTION LIVE greeting: ${hi.speech}; moods=${hi.beats.map{it.emotion.key}}")
  println("PRODUCTION LIVE story: ${story.speech}; moods=${story.beats.map{it.emotion.key}}")
  println("PRODUCTION LIVE self: ${self.speech}; moods=${self.beats.map{it.emotion.key}}")
  println("PRODUCTION LIVE ordinary after old photo: ${chat.speech}; explicit observation=${look.look}")
 }
}

package com.milo.robot

import com.milo.core.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class ObservationRoutingLiveTest {
 @Test fun providerUnderstandsVisualParaphrasesAndDoesNotTreatASleepQuestionAsACameraRequest(){
  assumeTrue(BuildConfig.PRODUCTION&&System.getenv("MILO_VIDEO_LIVE_TESTS")=="1")
  val api=OpenAiConversation()
  for(words in listOf("Would you mind assessing the item beside my elbow?","Turn right and tell me who is there.")){
   val r=api.reply(words,emptyList(),demo=DemoTurn(production=true))
   assertNotNull(words,r.look)
   if(words.startsWith("Turn"))assertTrue(r.look!!.yaw>0f)
   println("OBSERVATION LIVE $words -> ${r.look}")
  }
  val ordinary=api.reply("are you sleeping",listOf("look on the table [Photo: old table]" to "Can you point it out?"),demo=DemoTurn(production=true))
  assertNull(ordinary.look);assertEquals(TableAction.NONE,ordinary.visualAction)
  println("OBSERVATION LIVE ordinary: ${ordinary.speech}")
 }
}

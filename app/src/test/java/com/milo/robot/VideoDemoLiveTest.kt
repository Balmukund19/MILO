package com.milo.robot

import com.milo.core.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Opt-in paid provider checks; never opens a microphone or sends motor commands. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class VideoDemoLiveTest {
 @Test fun actualProviderPlansDirectionalViewsAndRespectsTheObservationBudget(){
  val api=OpenAiConversation()
  val state="No view captured for this request yet. The conversational partner is at the original forward direction. Movement calibrated; safe yaw -67.5 to 67.5, pitch -37.5 to 70."
  val right=api.reply("Look who is on your right.",emptyList(),demo=DemoTurn(),observationContext=state)
  assertNotNull(right.look);assertTrue(right.look!!.yaw>0f);assertEquals(TableAction.NONE,right.visualAction)
  val table=api.reply("Look at my laptop on the left side of the table.",emptyList(),demo=DemoTurn(),observationContext=state)
  assertNotNull(table.look);assertTrue(table.look!!.yaw<0f);assertTrue(table.look!!.pitch>0f)
  val point=api.reply("Look at what I am pointing at.",emptyList(),demo=DemoTurn(),observationContext=state)
  assertNotNull(point.look)
  val file=File("../.tools/video-demo-sketch.jpg").takeIf{it.exists()}?:File(".tools/video-demo-sketch.jpg")
  assumeTrue(file.exists())
  val retry=api.reply("Find my laptop on the table.",emptyList(),jpeg=file.readBytes(),demo=DemoTurn(),observationContext="View 1: yaw 0, tilt 70, front camera. Additional views allowed: 2. The requested laptop has not been located yet. Bearings relative to original request pose.")
  assertNotNull("Expected another observation, got ${retry.speech}",retry.look)
  val last=api.reply("Find my laptop on the table.",emptyList(),jpeg=file.readBytes(),demo=DemoTurn(),observationContext="View 1: yaw 0, tilt 70, front camera. Additional views allowed: 0. The full observation budget is exhausted. No laptop was found in the inspected areas.")
  assertNull(last.look);assertFalse(last.speech.isBlank())
  assertFalse(last.speech,Regex("(?i)bunny|rabbit|carrot|drawing").containsMatchIn(last.speech))
  val found=api.reply("Look at my rabbit drawing. Recognize the rabbit and tell a tiny story.",emptyList(),jpeg=file.readBytes(),demo=DemoTurn(DemoStory.SHORT,explicitSize=true),observationContext="View 1: yaw 0, tilt 70, front camera. Additional views allowed: 2. This is a fresh observation of the requested drawing.")
  assertNull(found.look);assertTrue(found.speech,Regex("(?i)bunny|rabbit").containsMatchIn(found.speech));assertTrue(VideoDemoPrompt.wordCount(found.beats)<=25)
  println("LIVE adaptive right=${right.look}, table=${table.look}, pointing=${point.look}, retry=${retry.look}; missing=${last.speech}; found=${found.speech}")
 }
 @Before fun explicitlyEnabled(){assumeTrue(BuildConfig.VIDEO_DEMO&&System.getenv("MILO_VIDEO_LIVE_TESTS")=="1")}
 @Test fun actualProviderFollowsShortLongAndBedtimeBudgets(){
  val api=OpenAiConversation()
  for((request,mode) in listOf("Tell me a tiny story about a rabbit finding a mysterious door." to DemoStory.SHORT,"I have time for a longer story about a fox and a moon." to DemoStory.LONG,"Tell me a bedtime story about a sleepy turtle." to DemoStory.BEDTIME)){
   val turn=DemoTurn(mode,explicitSize=true)
   val reply=api.reply(request,emptyList(),demo=turn)
   val count=VideoDemoPrompt.wordCount(reply.beats)
   assertTrue("$mode returned $count words",count in turn.minWords..turn.maxWords)
   assertEquals(mode,reply.story);assertFalse(reply.speech.contains('<'))
   println("LIVE $mode: $count words; ${reply.speech}")
  }
 }
 @Test fun actualProviderUnderstandsParaphrasedMovementAndTheActorOpening(){
  val api=OpenAiConversation()
  val right=api.reply("Would you face a little more to your right for me?",emptyList(),demo=DemoTurn())
  assertEquals(TableAction.RIGHT,right.visualAction)
  val noMove=api.reply("Do not turn your head left. Just stay where you are.",emptyList(),demo=DemoTurn())
  assertEquals(TableAction.NONE,noMove.visualAction);assertEquals(HeadAct.NONE,noMove.head)
  val opening=api.reply("Milo action",emptyList(),demo=DemoTurn(DemoStory.OPENING,actor=true))
  assertEquals(HeadAct.NONE,opening.head);assertEquals(TableAction.NONE,opening.visualAction)
  assertTrue(opening.speech,opening.speech.startsWith("Hi, I am Milo."))
  assertTrue(opening.speech,opening.speech.endsWith("How do you feel talking to me?"))
  assertTrue(opening.speech.contains("Balmukund"));assertTrue(opening.speech.contains("Shradha"));assertTrue(opening.speech.contains("Vidhi"))
  println("LIVE actor opening: ${opening.speech}")
  val interview=api.reply("I feel curious because you have such expressive eyes.",listOf("Milo action" to opening.speech),demo=DemoTurn(actor=true,interview=true))
  assertTrue(interview.speech,interview.speech.contains('?'));assertFalse(interview.speech.startsWith("Hi, I am Milo."))
  println("LIVE interview continuation: ${interview.speech}")
 }
 @Test fun actualVisionRecognizesASyntheticDrawingThenBuildsATinyStory(){
  val file=File("../.tools/video-demo-sketch.jpg").takeIf{it.exists()}?:File(".tools/video-demo-sketch.jpg")
  assumeTrue(file.exists())
  val reply=OpenAiConversation().reply("Look at my rabbit drawing. Briefly recognize it, then make its little world come alive in a tiny open-ended story.",emptyList(),jpeg=file.readBytes(),demo=DemoTurn(DemoStory.SHORT,explicitSize=true))
  assertTrue(VideoDemoPrompt.wordCount(reply.beats)<=25)
  assertEquals(TableAction.NONE,reply.visualAction)
  assertTrue(reply.speech,Regex("(?i)rabbit|bunny").containsMatchIn(reply.speech))
  println("LIVE drawing: ${reply.speech}")
 }
}

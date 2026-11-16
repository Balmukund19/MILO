package com.milo.robot

import com.milo.core.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class SingleTableViewTest {
 @Test fun aUsableSketchStoryIsSpokenWithoutWordCountRepairsOrRejection(){
  var calls=0
  val api=OpenAiConversation{body->calls++;assertTrue(body.getString("instructions").contains("SKETCH PERFORMANCE"));response("<subject_found><story_short> Your bunny has a secret wish. <curious> One morning, she found a tiny door under her carrot. <suspense> She knocked twice, and a little voice whispered her name. <surprised>")}
  val r=api.reply("look at my sketch",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(DemoStory.SHORT,production=true,explicitSize=true),observationActive=true,singleView=true)
  assertEquals(1,calls);assertTrue(r.speech.contains("tiny door"));assertTrue(r.speech.endsWith("Want to know what happens next?"));assertEquals(DemoStory.SHORT,r.story)
 }
 private fun response(text:String)=JSONObject().put("output",JSONArray().put(JSONObject().put("content",JSONArray().put(JSONObject().put("type","output_text").put("text",text))))).toString()
 private fun images(body:JSONObject):Int {
  val content=body.getJSONArray("input").getJSONObject(0).getJSONArray("content")
  return (0 until content.length()).count{content.getJSONObject(it).getString("type")=="input_image"}
 }
 @Test fun missingTableSubjectGetsOneHonestAnswerWithoutSearching(){
  var calls=0
  val api=OpenAiConversation{body->
   calls++;assertEquals(1,images(body));assertTrue(body.getString("instructions").contains("SINGLE DOWNWARD VIEW"))
   response("<scene_memory>A book is visible; the requested laptop is not visible.</scene_memory><subject_missing> I can't see your laptop clearly here. Can you bring it into view? <curious>")
  }
  val r=api.reply("look at my laptop",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationActive=true,singleView=true)
  assertEquals(1,calls);assertNull(r.look);assertEquals(TableAction.NONE,r.visualAction)
  assertTrue(r.subjectMissing);assertFalse(r.scanWhileSpeaking);assertTrue(r.speech.contains("bring it into view"))
  assertFalse(r.speech.contains("left"));assertTrue(r.sceneMemory.contains("book"))
 }
 @Test fun anUnwantedNewBearingCannotTriggerAnotherCaptureOrLoop(){
  var calls=0;var uploads=0
  val api=OpenAiConversation{body->calls++;uploads+=images(body);response("<observe yaw=\"35\" pitch=\"70\" camera=\"front\">")}
  val r=api.reply("look at my sketch",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationActive=true,singleView=true)
  assertEquals(2,calls);assertEquals(1,uploads);assertNull(r.look);assertFalse(r.scanWhileSpeaking)
  assertEquals(TableAction.NONE,r.visualAction);assertTrue(r.speech.contains("bring it into view"))
 }
 @Test fun tableAnswerCannotPanWhileSpeakingAndLookAroundStillAcceptsThreeViews(){
  val api=OpenAiConversation{response("<subject_found><scan_while_speaking> Your laptop is open on the table. <happy>")}
  val table=api.reply("look on the table",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationActive=true,singleView=true)
  assertFalse(table.scanWhileSpeaking);assertNull(table.look)
  var count=0
  val around=OpenAiConversation{body->count=images(body);response("<subject_found> There's a book on my left and a mug on my right. <happy>")}
  assertEquals(TableAction.AROUND,around.reply("look around",emptyList(),demo=DemoTurn(production=true)).visualAction)
  val r=around.reply("look around",emptyList(),photos=listOf(byteArrayOf(1),byteArrayOf(2),byteArrayOf(3)),demo=DemoTurn(production=true))
  assertEquals(3,count);assertTrue(r.speech.contains("book"));assertNull(r.look)
 }
}

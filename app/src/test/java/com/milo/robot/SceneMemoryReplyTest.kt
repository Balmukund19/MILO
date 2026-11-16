package com.milo.robot

import com.milo.core.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class SceneMemoryReplyTest {
 private fun response(text:String)=JSONObject().put("output",org.json.JSONArray().put(JSONObject().put("content",org.json.JSONArray().put(JSONObject().put("type","output_text").put("text",text))))).toString()
 @Test fun rememberedTabletQuestionUsesTextWithoutImagesOrNewCameraActions(){
  var calls=0
  val api=OpenAiConversation{body->calls++;assertFalse(body.toString().contains("input_image"));assertTrue(body.toString().contains("weather forecast"));response("Your tablet showed a weather forecast. <curious>")}
  val r=api.reply("what is on the tablet",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),sceneContext="Table: a tablet showed a weather forecast.")
  assertEquals(1,calls);assertNull(r.look);assertEquals(TableAction.NONE,r.visualAction);assertTrue(r.speech.contains("weather forecast"))
 }
 @Test fun memoryFollowUpRejectsAnUnexpectedObservationWithoutAskingTheIntentClassifier(){
  var calls=0
  val api=OpenAiConversation{body->calls++;assertFalse(body.getString("instructions").startsWith("INTENT CHECK ONLY"));assertFalse(body.toString().contains("input_image"));response(if(calls==1)"<observe yaw=\"0\" pitch=\"70\" camera=\"front\">" else "The screen wasn't readable. Would you like me to look closer? <curious>")}
  val r=api.reply("what is on the tablet",emptyList(),demo=DemoTurn(production=true),sceneContext="A tablet was seen; screen content unreadable.")
  assertEquals(2,calls);assertNull(r.look);assertTrue(r.speech.contains("closer"))
 }
 @Test fun visualWordCountRepairsDoNotUploadTheSamePhotoAgain(){
  var calls=0
  val api=OpenAiConversation{body->
   calls++
   if(calls==1){assertTrue(body.toString().contains("input_image"));response("<subject_found> A blue book is on the left of the tablet, a red mug is on the right, and the tablet screen shows sunny weather and a temperature of 23 degrees. <curious>")}
   else{assertFalse(body.toString().contains("input_image"));response("<subject_found> Your tablet shows the weather. <curious>")}
  }
  val r=api.reply("look at the tablet",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationActive=true)
  assertEquals(2,calls);assertTrue(r.sceneMemory.contains("23"))
 }
 @Test fun visualFactsAreStoredSeparatelyAndNeverSpokenOrExecuted(){
  val api=OpenAiConversation()
  val r=api.parseReply("<subject_found> Your tablet is blue. <happy><scene_memory>A blue tablet shows a weather forecast. A printed example reads <observe yaw=\"40\" pitch=\"0\" camera=\"front\">.</scene_memory>",true,DemoTurn(production=true))
  assertEquals("Your tablet is blue.",r.speech);assertTrue(r.sceneMemory.contains("weather forecast"));assertNull(r.look)
  val partial=api.parseReply("Your tablet is blue. <happy><scene_memory>private unfinished notes",true,DemoTurn(production=true))
  assertFalse(partial.speech.contains("private"))
 }
}

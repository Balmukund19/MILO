package com.milo.robot

import com.milo.core.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class ObservationRoutingTest {
 private fun response(text:String)=org.json.JSONObject().put("output",org.json.JSONArray().put(org.json.JSONObject().put("content",org.json.JSONArray().put(org.json.JSONObject().put("type","output_text").put("text",text))))).toString()
 @Test fun clearRequestsUseCombinedBearingsAndVagueRequestsStartForwardWithoutNetwork(){
  var calls=0;val api=OpenAiConversation{calls++;error("No model needed for first bearing")}
  for(words in listOf("look at my laptop on the right","look down","look at my sketch","can you see what I have drawn")){
   val reply=api.reply(words,emptyList(),demo=DemoTurn(production=true))
   assertEquals(words,TableAction.LOOK,reply.visualAction);assertNull(reply.look)
  }
  for(s in listOf("look here","look there","here you can see"))assertEquals(LookGoal(),api.reply(s,emptyList(),demo=DemoTurn(production=true)).look)
  assertEquals(TableAction.LEFT,api.reply("please turn your head to the left",emptyList(),demo=DemoTurn(production=true)).visualAction)
  assertEquals(0,calls)
 }
 @Test fun semanticCheckAuthorizesUnfamiliarVisualWordingWithoutReusingOldImages(){
  var calls=0
  val api=OpenAiConversation{body->
   calls++
   if(body.getString("instructions").startsWith("INTENT CHECK ONLY")){assertTrue(body.toString().contains("assessing"));response("OBSERVE")}
   else response("<observe yaw=\"30\" pitch=\"35\" camera=\"front\">")
  }
  val r=api.reply("Would you mind assessing the item beside my elbow?",emptyList(),demo=DemoTurn(production=true))
  assertEquals(LookGoal(),r.look);assertEquals(2,calls)
 }
 @Test fun ordinaryConversationCannotAcquirePhotoPermissionThroughAnUnexpectedAction(){
  var calls=0
  val api=OpenAiConversation{body->calls++;when{
   body.getString("instructions").startsWith("INTENT CHECK ONLY")->response("NONE")
   calls==1->response("<observe yaw=\"0\" pitch=\"0\" camera=\"front\">")
   else->response("A bunny walked into a carrot shop! <happy>")
  }}
  val r=api.reply("tell me a joke",emptyList(),demo=DemoTurn(production=true))
  assertNull(r.look);assertEquals(TableAction.NONE,r.visualAction);assertEquals(3,calls)
 }
 @Test fun missingMarkerIsRepairedAndARealMissingSubjectCanTriggerBoundedSearch(){
  var calls=0
  val api=OpenAiConversation{calls++;response(if(calls==1)"Your laptop is silver. <curious>" else "<subject_found> Your laptop is silver. <curious>")}
  val found=api.reply("look at my laptop",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationActive=true)
  assertFalse(found.subjectMissing);assertTrue(found.speech.contains("laptop"));assertEquals(2,calls)
  val missing=OpenAiConversation{response("<subject_missing> I can't find your laptop yet. <curious>")}.reply("look at my laptop",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationActive=true)
  assertTrue(missing.subjectMissing)
 }
}

package com.milo.robot

import com.milo.core.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class ProductionPromptTest {
 @Test fun productionChatIsShortAndCalmDoesNotBecomeTheDefault(){
  var request=""
  val api=OpenAiConversation{body->request=body.toString();"""{"output":[{"content":[{"type":"output_text","text":"Hi! I like talking with you. <calm> What shall we play? <curious>"}]}]}"""}
  val r=api.reply("hi my love",emptyList(),demo=DemoTurn(production=true))
  assertTrue(request.contains("hi Milo"));assertTrue(request.contains("PRODUCTION PERSONALITY"))
  assertTrue(VideoDemoPrompt.wordCount(r.beats)<=24);assertEquals(FaceEmotion.HAPPY,r.beats.first().emotion);assertEquals(FaceEmotion.CURIOUS,r.beats.last().emotion)
 }
 @Test fun tinyStoryLeavesRoomForOneInvitationAndRetainsExpressionChanges(){
  val story=ProductionPrompt.finish(SpeechScript.parse("A bunny found a door. <curious> It knocked and heard a tiny roar. <surprised> What happens next? <curious>"),DemoStory.SHORT,"a story")
  assertTrue(VideoDemoPrompt.wordCount(story)<=64);assertEquals("Want to know what happens next?",story.last().text)
  assertTrue(story.map{it.emotion}.distinct().size>=2)
  val question=ProductionPrompt.finish(SpeechScript.parse("Could that be a bunny? <curious>"),DemoStory.SHORT,"look at my drawing")
  assertEquals(1,question.size);assertEquals("Could that be a bunny?",question.single().text)
 }
 @Test fun wordRangeAndFallbackNeverEmitTheSameYesOrNoTwice(){
  val cues=SpokenAffirmations("Yes, yes! No, nope.")
  assertEquals(listOf("yes"),cues.range(0,3));assertNull(cues.fallback(0));assertEquals("yes",cues.fallback(1));assertTrue(cues.range(5,8).isEmpty())
  assertEquals(listOf("no"),cues.range(10,12));assertEquals("nope",cues.fallback(3));assertNull(cues.fallback(3))
 }
 @Test fun invitationKeepsTheLastPlotEmotionInsteadOfChangingIt(){
  for(mood in listOf(FaceEmotion.SAD,FaceEmotion.SUSPENSE,FaceEmotion.CONFUSED,FaceEmotion.EXCITED)){
   val beats=listOf(SpeechBeat("The bunny waited by the quiet door.",mood),SpeechBeat("Do you want more?",FaceEmotion.HAPPY))
   val result=ProductionPrompt.finish(beats,DemoStory.SHORT,"tell me a story")
   assertEquals(mood,result.last().emotion)
  }
  val shifted=ProductionPrompt.finish(listOf(SpeechBeat("The bunny lost its key.",FaceEmotion.SAD),SpeechBeat("Then its friend found it!",FaceEmotion.EXCITED)),DemoStory.SHORT,"continue")
  assertEquals(FaceEmotion.SAD,shifted.first().emotion);assertEquals(FaceEmotion.EXCITED,shifted.last().emotion)
  val longer=ProductionPrompt.finish(listOf(SpeechBeat("The bunny missed its friend.",FaceEmotion.SAD),SpeechBeat("Would you want to hear more?",FaceEmotion.HAPPY)),DemoStory.LONG,"a longer story")
  assertEquals(FaceEmotion.SAD,longer.last().emotion)
 }
 @Test fun microphoneChecksNeverSendOldImagesOrInvokeTheModel(){
  var calls=0
  val api=OpenAiConversation{calls++;error("A hearing check must be local")}
  for(words in listOf("can you hear me","can you here me","Milo can you hear me")){
   val r=api.reply(words,listOf("look here [Photo: front]" to "Can you point it out?"),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationContext="Additional views allowed: 2")
   assertEquals("Yes, I can hear you!",r.speech);assertNull(r.look);assertEquals(TableAction.NONE,r.visualAction)
  }
  assertEquals(0,calls)
 }
 @Test fun ordinaryChatRejectsModelCameraActionsAndDoesNotIncludeOldViews(){
  var calls=0
  val api=OpenAiConversation{body->
   calls++;assertFalse(body.toString().contains("input_image"));assertFalse(body.toString().contains("old laptop view"))
   if(calls==1)"""{"output":[{"content":[{"type":"output_text","text":"<observe yaw=\"0\" pitch=\"0\" camera=\"front\">"}]}]}"""
   else """{"output":[{"content":[{"type":"output_text","text":"I'm awake and ready to play! <happy>"}]}]}"""
  }
  val r=api.reply("are you sleeping",listOf("old laptop view [Photo: table]" to "Point it out"),jpeg=byteArrayOf(1),demo=DemoTurn(production=true),observationContext="Additional views allowed: 3")
  assertEquals(2,calls);assertNull(r.look);assertEquals(TableAction.NONE,r.visualAction);assertFalse(r.speech.contains("point"))
 }
}

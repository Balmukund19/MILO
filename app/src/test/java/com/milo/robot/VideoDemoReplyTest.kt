package com.milo.robot

import com.milo.core.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class VideoDemoReplyTest {
 @Test fun observationsCanCombineAxesAndRequestAnotherViewAfterAnImage(){
  val api=OpenAiConversation()
  val r=api.parseReply("""<observe yaw="35" pitch="70" camera="front">""",false,DemoTurn())
  assertEquals(LookGoal(35f,70f),r.look);assertFalse(r.speech.contains("observe"))
  val retry=api.parseReply("""<observe yaw="-35" pitch="70" camera="rear"> Checking the other side. <curious>""",true,DemoTurn())
  assertEquals(LookGoal(-35f,70f,true),retry.look)
  val final=api.parseReply("<scan_while_speaking> Your laptop is beside your book. <curious>",true,DemoTurn())
  assertTrue(final.scanWhileSpeaking);assertNull(final.look);assertFalse(final.speech.contains("scan_while"))
 }
 @Test fun anIntermediateObservationIsNotRewrittenOrPaddedToAStoryBudget(){
  var calls=0
  val api=OpenAiConversation{body->calls++;assertTrue(body.toString().contains("Additional views allowed: 2"));response("""<observe yaw="-30" pitch="70" camera="front">""")}
  val reply=api.reply("Look at my drawing",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(DemoStory.SHORT,explicitSize=true),observationContext="View 1: yaw 0, tilt 70. Additional views allowed: 2")
  assertEquals(1,calls);assertEquals(LookGoal(-30f,70f),reply.look)
 }
 @Test fun missingOrUnconfirmedSubjectCannotDescribeAnUnrelatedSubstitute(){
  for(tag in listOf("<subject_missing>","")){
   val api=OpenAiConversation{response("$tag I cannot find your laptop, but here is a bunny drawing. <curious>")}
   val r=api.reply("Find my laptop",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(),observationContext="View 1: table. Additional views allowed: 0")
   assertFalse(r.speech.contains("bunny"));assertTrue(r.speech.contains("Could you point"));assertNull(r.look);assertFalse(r.scanWhileSpeaking)
  }
  val found=OpenAiConversation{response("<subject_found> Your laptop is open on the table. <curious>")}.reply("Look at my laptop",emptyList(),jpeg=byteArrayOf(1),demo=DemoTurn(),observationContext="View 1: table. Additional views allowed: 2")
  assertEquals("Your laptop is open on the table.",found.speech)
 }
 @Test fun malformedConflictingOrOutOfRangeObservationsAreRejected(){
  val api=OpenAiConversation()
  listOf("""<observe yaw="NaN" pitch="0" camera="front">""",
   """<observe yaw="1000" pitch="0" camera="front">""",
   """<observe yaw="0" pitch="0" camera="front"><head_demo>""",
   """<observe yaw="0" pitch="0" camera="front"><observe yaw="30" pitch="0" camera="front">""").forEach{line->
   try{api.parseReply(line,false,DemoTurn());fail("Invalid command accepted: $line")}catch(expected:IllegalArgumentException){}catch(expected:IllegalStateException){}
  }
  assertNull(api.parseReply("""<observe yaw="35" pitch="70" camera="front"> Hello. <happy>""",false,DemoTurn(DemoStory.OPENING)).look)
 }
 @Test fun negationAlsoBlocksAnApiRequestedObservation(){
  val r=OpenAiConversation{response("""<observe yaw="35" pitch="0" camera="front">""")}.reply("Do not look right",emptyList(),demo=DemoTurn())
  assertNull(r.look);assertEquals("Okay, I will stay here.",r.speech)
 }
 @Test fun labeledObservationImagesDoNotClaimFixedLeftRightFrontOrdering(){
  val content=OpenAiConversation().photoContent("look",listOf(byteArrayOf(1),byteArrayOf(2),byteArrayOf(3)),true).toString()
  assertTrue(content.contains("Attached image 3"));assertFalse(content.contains("View 1: left"))
 }
 @Test fun videoSpeechPreservesContractionsWithoutChangingTheAndroidVoiceEngine(){
  val r=OpenAiConversation().parseReply("I’m Milo. That’s my head. <happy>",false,DemoTurn())
  assertEquals("I'm Milo. That's my head.",r.speech)
 }
 @Test fun anInterviewOpeningCannotAccidentallyStartACameraOrHeadDemonstration(){
  val reply=OpenAiConversation().parseReply("<head_demo><photo_table> Hello, I am Milo. <happy>",false,DemoTurn(DemoStory.OPENING,actor=true))
  assertEquals(HeadAct.NONE,reply.head);assertEquals(TableAction.NONE,reply.visualAction)
 }
 @Test fun smallCountingGapsAreClosedExactlyAndOpeningAlwaysHasItsCueAndCredits(){
  for(gap in 1..12){
   val beats=SpeechScript.plain(List(50-gap){"bunny"}.joinToString(" "),FaceEmotion.CALM)
   assertEquals("gap $gap",50,VideoDemoPrompt.wordCount(VideoDemoPrompt.closeSmallGap(beats,50)))
  }
  val intro=VideoDemoPrompt.opening(SpeechScript.plain("Hello, I am Milo. I love to make stories. What shall we do?",FaceEmotion.HAPPY)).joinToString(" "){it.text}
  assertTrue(intro.startsWith("Hi, I am Milo."));assertTrue(intro.endsWith("How do you feel talking to me?"))
  assertTrue(intro.contains("Balmukund"));assertTrue(intro.contains("Shradha"));assertTrue(intro.contains("Vidhi"))
 }
 @Test fun negatedMovementCannotExecuteEvenIfTheModelEmitsTheWrongTag(){
  val reply=OpenAiConversation{response("<turn_left> Turning left. <happy>")}.reply("Do not turn left",emptyList(),demo=DemoTurn())
  assertEquals(TableAction.NONE,reply.visualAction);assertEquals(HeadAct.NONE,reply.head)
  assertEquals("Okay, I will stay here.",reply.speech)
 }
 private fun response(text:String)=JSONObject().put("output",JSONArray().put(JSONObject().put("content",JSONArray().put(JSONObject().put("type","output_text").put("text",text))))).toString()
 @Test fun shortStoryIsActuallyCappedAndControlTagsNeverReachSpeech(){
  var calls=0
  val api=OpenAiConversation{calls++;response("<story_short> "+List(80){"bunny"}.joinToString(" ")+" <curious>")}
  val reply=api.reply("Tell a short story",emptyList(),demo=DemoTurn(DemoStory.SHORT,explicitSize=true))
  assertEquals(2,calls);assertEquals(25,VideoDemoPrompt.wordCount(reply.beats))
  assertFalse(reply.speech.contains('<'));assertEquals(reply.speech,reply.beats.joinToString(" "){it.text})
 }
 @Test fun longStoryGetsOneBoundedRepairBeforePlayback(){
  var calls=0
  val api=OpenAiConversation { body->
   calls++
   if(calls==1)response("<story_long> A bunny found a door. <curious>")
   else{assertTrue(body.getString("instructions").contains("REWRITE FOR WORD COUNT"));response("<story_long> "+List(55){"bunny"}.joinToString(" ")+" <calm>")}
  }
  val reply=api.reply("Tell me a longer story",emptyList(),demo=DemoTurn(DemoStory.LONG,explicitSize=true))
  assertEquals(2,calls);assertEquals(55,VideoDemoPrompt.wordCount(reply.beats));assertEquals(DemoStory.LONG,reply.story)
 }
 @Test fun fiftyWordBedtimeIsValidatedAndDoesNotRequestMoreCaptures(){
  val api=OpenAiConversation {response("<bedtime_story> "+List(50){"bunny"}.joinToString(" ")+" <calm>")}
  val reply=api.reply("Bedtime story",emptyList(),demo=DemoTurn(DemoStory.BEDTIME,part=2,explicitSize=true))
  assertEquals(50,VideoDemoPrompt.wordCount(reply.beats));assertEquals(TableAction.NONE,reply.visualAction)
 }
 @Test fun failedLengthRepairDoesNotReturnATinyBedtimeLoop(){
  var calls=0;val api=OpenAiConversation{calls++;response("<bedtime_story> Good night. <calm>")}
  try{api.reply("bedtime story",emptyList(),demo=DemoTurn(DemoStory.BEDTIME,explicitSize=true));fail("invalid short response accepted")}catch(expected:IllegalStateException){}
  assertEquals(2,calls)
 }
 @Test fun semanticMovementTagsUseBoundedTypedActions(){
  val api=OpenAiConversation()
  val reply=api.parseReply("<turn_right> I will face a little to my right. <curious>",false,DemoTurn())
  assertEquals(TableAction.RIGHT,reply.visualAction);assertFalse(reply.speech.contains("turn_right"))
  assertEquals(HeadAct.DEMONSTRATE,api.parseReply("<head_demo> Watch my head. <happy>",false,DemoTurn()).head)
  val photo=api.parseReply("<head_demo> Here is your rabbit. <happy>",true,DemoTurn())
  assertEquals(HeadAct.NONE,photo.head)
 }
 @Test fun multiplePhysicalActionsAreRejectedBeforeExecution(){
  try{OpenAiConversation().parseReply("<turn_left><photo_table> Watch me. <happy>",false,DemoTurn());fail("ambiguous movement accepted")}catch(expected:IllegalStateException){}
 }
 @Test fun explicitShortRequestCannotBePromotedToALongStory(){
  assertEquals(DemoStory.SHORT,VideoDemoPrompt.story("<story_long>",DemoTurn(DemoStory.SHORT,explicitSize=true)))
 }
 @Test fun interviewPromptKeepsCreditsEmbodimentAndSpecificOpeningQuestion(){
  val text=VideoDemoPrompt.instructions(DemoTurn(DemoStory.OPENING,actor=true))
  listOf("Balmukund","Shradha","Vidhi","INSTALLED DEVICE FACTS","Osmo Mobile 2","How do you feel talking to me?","RUNTIME TRUTH").forEach{assertTrue(it,text.contains(it))}
  assertFalse(text.contains("Motorola Edge 2024"))
  assertFalse(VideoDemoPrompt.instructions(DemoTurn()).contains("ACTION CUE: Start a fresh take"))
 }
 @Test fun ordinaryEditionRetainsItsOriginalUncappedReplyRules(){
  var sent=""
  val api=OpenAiConversation{body->sent=body.getString("instructions");response(List(80){"bunny"}.joinToString(" ")+" <calm>")}
  assertEquals(80,VideoDemoPrompt.wordCount(api.reply("a story",emptyList()).beats))
  assertFalse(sent.contains("VIDEO DEMO EDITION"));assertTrue(sent.contains("80 to 130"))
 }
}

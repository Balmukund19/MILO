package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class VideoDemoTest {
 @Test fun affirmativeContinuesAnExistingStoryButDoesNotStartOne(){
  val s=VideoDemoSession();assertEquals(DemoStory.CHAT,s.turn("yes").story)
  s.accept("tell a sad bunny story","The bunny lost its kite.",DemoStory.SHORT)
  assertEquals(DemoStory.SHORT,s.turn("yes please").story)
  s.accept("yes please","Its friend came to help.",DemoStory.SHORT)
  assertTrue(s.turn("continue").context.contains("The bunny lost its kite."))
  assertEquals(DemoStory.CHAT,s.turn("how does your head work").story)
 }
 @Test fun narratedDemoWaitsForActualAudioAndForBothSpeechAndMovementBeforeNextDirection(){
  val p=HeadPerformance();assertTrue(p.start(HeadAct.DEMONSTRATE,0f,0f,1000,true))
  assertEquals("I can look left.",p.cueText)
  assertEquals(Drive(),p.update(0f,0f,true,true,true,false,1100))
  p.voiceStarted();assertTrue(p.update(0f,0f,true,true,true,false,1200).yaw<0f)
  p.update(-20f,0f,true,true,true,false,1300)
  p.update(-20f,0f,true,true,true,false,1600)
  assertEquals(0,p.cueIndex) // Motor arrived, but this phrase is still playing.
  p.voiceFinished();p.update(-20f,0f,true,true,true,false,1700)
  assertEquals(1,p.cueIndex);assertEquals("",p.cueText)
  p.update(0f,0f,true,true,true,false,1800);p.update(0f,0f,true,true,true,false,2100)
  assertEquals(2,p.cueIndex);assertEquals("I can look right.",p.cueText)
  assertEquals(Drive(),p.update(0f,0f,true,true,true,false,2200))
  p.voiceStarted();p.voiceFinished()
  assertTrue(p.update(0f,0f,true,true,true,false,2300).yaw>0f)
  assertEquals(2,p.cueIndex) // Speech finished, but the motor has not arrived yet.
 }
 @Test fun synchronizedDemoCompletesAllFourDirectionsAndCancellationIgnoresLateVoiceCallbacks(){
  val p=HeadPerformance();p.start(HeadAct.DEMONSTRATE,0f,0f,1000,true)
  var yaw=0f;var pitch=0f;var now=1000L;val cues=mutableListOf<String>();var cue=-1
  repeat(1500){
   if(p.active&&p.cueIndex!=cue){cue=p.cueIndex;if(p.cueText.isNotEmpty()){cues+=p.cueText;p.voiceStarted();p.voiceFinished()}}
   val d=p.update(yaw,pitch,true,true,true,false,now);yaw+=d.yaw*280*.04f;pitch+=d.pitch*280*.04f;now+=40
  }
  assertEquals(listOf("I can look left.","I can look right.","I can look up.","And I can look down."),cues)
  assertFalse(p.active);assertFalse(p.failed);assertEquals(0f,yaw,1.1f);assertEquals(0f,pitch,1.1f)
  p.start(HeadAct.DEMONSTRATE,0f,0f,now,true);p.cancel();p.voiceStarted();p.voiceFinished()
  assertEquals(Drive(),p.update(0f,0f,true,true,true,false,now+100));assertFalse(p.active)
 }
 @Test fun startingAFreshTakeEndsAnExistingBedtimeLoop(){
  val s=VideoDemoSession();s.actorMode(true)
  s.accept("bedtime story","The turtle went to sleep.",DemoStory.BEDTIME)
  assertTrue(s.bedtime);assertEquals("",s.turn("Milo action").context)
  s.accept("Milo action","Hi, I am Milo.",DemoStory.OPENING)
  assertFalse(s.bedtime);assertTrue(s.interviewing);assertEquals(0,s.sections)
 }
 @Test fun mentioningBedtimeDoesNotStartTheLoopAndANewStoryDoesNotReuseTheOldPremise(){
  val s=VideoDemoSession()
  listOf("What is your bedtime story mode?","What's a bedtime story mode?","Tell me about your bedtime story feature.").forEach{assertEquals(it,DemoStory.CHAT,s.turn(it).story);assertTrue(s.turn(it).explicitSize)}
  s.accept("Tell a rabbit story","A bunny found a door.",DemoStory.SHORT)
  assertEquals("",s.turn("Tell a new pirate story").context)
  s.accept("Tell a new pirate story","A pirate found a map.",DemoStory.SHORT)
  assertFalse(s.turn("Continue").context.contains("bunny"))
  assertTrue(s.turn("Continue").context.contains("pirate"))
 }
 @Test fun actorCueRequiresTheSwitchAndCutKeepsSwitchReadyForAnotherTake(){
  val s=VideoDemoSession();assertEquals(DemoStory.CHAT,s.turn("Milo action").story)
  s.actorMode(true);assertEquals(DemoStory.OPENING,s.turn("Milo action").story)
  s.accept("Milo action","Hi I am Milo",DemoStory.OPENING);assertTrue(s.turn("I feel excited").interview)
  s.stop();assertFalse(s.interviewing);assertTrue(s.actor)
  s.actorMode(false);assertFalse(s.turn("Milo action").actor)
 }
 @Test fun storyIntentAndContinuationKeepAnExplicitShortDefault(){
  val s=VideoDemoSession();assertEquals(DemoStory.SHORT,s.turn("Tell me a story").story)
  s.accept("Tell me a rabbit story","A rabbit opened a tiny door.",DemoStory.SHORT)
  assertEquals(DemoStory.SHORT,s.turn("What happens next?").story)
  assertTrue(s.turn("Please continue").context.contains("rabbit"))
  assertEquals(DemoStory.LONG,s.turn("Tell me a longer story").story)
  assertEquals(DemoStory.SHORT,s.turn("Tell me a short story").story)
  assertEquals(DemoStory.CHAT,s.turn("Tell me about your camera").story)
 }
 @Test fun bedtimeRunsInThreePartCyclesAndStopClearsItsContinuation(){
  val s=VideoDemoSession();val first=s.turn("Tell me a bedtime story")
  assertEquals(DemoStory.BEDTIME,first.story)
  s.accept("bedtime story","The first section",DemoStory.BEDTIME)
  assertTrue(s.bedtime);assertEquals(1,s.nextSection().part)
  s.spokenSection();assertEquals(2,s.nextSection().part)
  s.spokenSection();assertEquals(3,s.nextSection().part)
  s.spokenSection();assertEquals(1,s.nextSection().part)
  s.stopStory();assertFalse(s.bedtime);assertEquals("",s.turn("continue").context)
 }
 @Test fun stopCommandsDoNotTreatStoryDialogueOrQuestionsAsStop(){
  listOf("Milo stop","stop the story","That's enough","Milo cut","pause the story please","Could you stop the story please?").forEach{assertTrue(it,VideoDemoSession.stopRequest(it))}
  listOf("The rabbit could not stop laughing","what happens when you stop?","tell a story about a bus stop").forEach{assertFalse(it,VideoDemoSession.stopRequest(it))}
 }
 @Test fun everyHeadPerformanceReturnsToHomeAndNeverChangesSessionPermission(){
  for(act in listOf(HeadAct.NOD,HeadAct.SHAKE,HeadAct.DEMONSTRATE)) {
   val p=HeadPerformance();assertTrue(p.start(act,0f,0f,1000));var yaw=0f;var pitch=0f;var now=1000L
   repeat(1000){val d=p.update(yaw,pitch,true,true,true,false,now);yaw+=d.yaw*280*.04f;pitch+=d.pitch*280*.04f;now+=40
    assertTrue(yaw in -67.5f..67.5f);assertTrue(pitch in -37.5f..37.5f)
   }
   assertFalse(act.name,p.active);assertFalse(p.failed);assertEquals(0f,yaw,1.1f);assertEquals(0f,pitch,1.1f)
  }
 }
 @Test fun headPerformanceFailsClosedAndCanBeCanceled(){
  val p=HeadPerformance();p.start(HeadAct.DEMONSTRATE,0f,0f,1000)
  assertEquals(Drive(),p.update(0f,0f,false,true,true,false,1100));assertTrue(p.failed);assertFalse(p.active)
  p.start(HeadAct.NOD,0f,0f,2000);p.cancel();assertEquals(Drive(),p.update(0f,0f,true,true,true,false,2100))
  assertFalse(p.start(HeadAct.NOD,Float.NaN,0f,3000))
 }
}

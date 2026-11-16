package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class ObservationIntentTest {
 @Test fun tableParaphrasesUseOneDownwardViewWithoutHorizontalSearch(){
  for(words in listOf("look down","look on the table","can you see what is on the desk","Milo take a look at the tabletop","please inspect my drawing","show me the table","check this sketch out","have a peek over at my laptop","look what I have drown","look under the table","look what is around on my table","I have never seen this, look at the table","look at my laptop on the left side of the desk","look at the right side of the table")){
   assertEquals(words,ObservationPlan(action=TableAction.LOOK),ObservationIntent.plan(words))
  }
  assertEquals(LookGoal(),ObservationIntent.plan("look at the sketch in my hand")!!.look)
 }
 @Test fun vagueShowingStartsForwardAndExplicitDirectionsStillWork(){
  for(words in listOf("look here","look there","have a look","check this out","here you can see","look at what I am pointing at","look right here","look at the stop sign"))assertEquals(words,LookGoal(),ObservationIntent.plan(words)!!.look)
  assertEquals(LookGoal(35f),ObservationIntent.plan("look who is on the right")!!.look)
  assertEquals(LookGoal(pitch=-30f),ObservationIntent.plan("look up")!!.look)
  assertEquals(TableAction.RIGHT,ObservationIntent.plan("could you please turn your head to the right")!!.action)
  assertEquals(TableAction.LEFT,ObservationIntent.plan("milo trun left")!!.action)
  assertEquals(LookGoal(35f),ObservationIntent.plan("turn right and tell me who is there")!!.look)
 }
 @Test fun ordinaryAudioStoriesAndNegatedOrHypotheticalCommandsNeverStartObserving(){
  for(words in listOf("can you hear me","can you here me","can you see me","are you sleeping","hello Milo","tell me a story about a table","don't look at the table","stop looking","do not take a picture","if I ask you to look at the table","explain how you turn left","I see what you mean","see you later","what can you do"))assertNull(words,ObservationIntent.plan(words))
 }
 @Test fun explicitLookAroundAndRearViewsKeepTheirExistingRoutes(){
  assertEquals(ObservationPlan(action=TableAction.AROUND),ObservationIntent.plan("look around"))
  assertEquals(ObservationPlan(action=TableAction.AROUND),ObservationIntent.plan("scan the room"))
  assertEquals(LookGoal(rear=true),ObservationIntent.plan("look behind you")!!.look)
  assertEquals(TableAction.DOWN,ObservationIntent.plan("turn down")!!.action)
 }
 @Test fun fixedTableSequenceKeepsYawAndReturnsAfterOneCapture(){
  val sequence=SketchSequence()
  assertTrue(sequence.start(0f,-37.5f,70f,1000,yaw=12f))
  assertEquals(12f,sequence.targetYaw,0f);assertEquals(70f,sequence.targetPitch,0f)
  assertEquals(1,sequence.photoCount)
  sequence.update(70f,true,false,true,true,1100,yaw=12f)
  sequence.update(70f,true,false,true,true,1600,yaw=12f)
  sequence.update(70f,true,false,true,true,1700,yaw=12f)
  sequence.update(70f,true,false,true,true,2500,yaw=12f)
  assertEquals(SketchSequence.Phase.CAPTURE,sequence.phase)
  sequence.photoReady(2600);assertEquals(SketchSequence.Phase.WAIT_REPLY,sequence.phase)
  sequence.replyReady(2700);sequence.speechFinished(3000)
  assertEquals(SketchSequence.Phase.RETURN,sequence.phase)
  sequence.update(0f,true,false,true,true,3100,yaw=12f)
  sequence.update(0f,true,false,true,true,3600,yaw=12f)
  assertEquals(SketchSequence.Phase.DONE,sequence.phase)
 }
}

package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class VisualExplorationTest {
 @Test fun planningIsBoundedAndDifferentCamerasAreDistinctViews(){
  val s=VisualExploration()
  assertTrue(s.request(LookGoal(30f,70f)));assertFalse(s.request(LookGoal(32f,71f)))
  assertTrue(s.request(LookGoal(-30f,70f)));assertTrue(s.request(LookGoal(-30f,70f,true)))
  assertEquals(0,s.remaining);assertFalse(s.request(LookGoal(0f,0f)))
  s.captured(LookGoal(30f,70f));assertTrue(s.context().contains("yaw 30.0"))
  s.reset();assertEquals(3,s.remaining);assertTrue(s.views.isEmpty())
 }
 private fun capture(s:SketchSequence,yaw:Float,pitch:Float,now:Long){
  s.update(pitch,true,false,true,true,now,yaw)
  s.update(pitch,true,false,true,true,now+400,yaw)
  s.update(pitch,true,false,true,true,now+500,yaw)
  s.update(pitch,true,false,true,true,now+1200,yaw)
  assertEquals(SketchSequence.Phase.CAPTURE,s.phase);s.photoReady(now+1300)
 }
 @Test fun diagonalLookSettlesBeforeCaptureAndRetryKeepsTheOriginalPose(){
  val s=SketchSequence();assertTrue(s.startLook(LookGoal(35f,70f),5f,10f,70f,1000))
  assertEquals(45f,s.targetYaw,0f);assertEquals(70f,s.targetPitch,0f)
  val d=s.update(5f,true,false,true,true,1100,10f);assertTrue(d.yaw>0f&&d.pitch>0f)
  assertFalse(s.lookAgain(LookGoal(),70f,1200))
  capture(s,45f,70f,2000)
  assertTrue(s.lookAgain(LookGoal(-35f,70f),70f,4000))
  assertEquals(-25f,s.targetYaw,0f);assertEquals(10f,s.homeYaw,0f);assertEquals(5f,s.homePitch,0f)
  capture(s,-25f,70f,5000);s.replyReady(6400);s.speechFinished(7000)
  val back=s.update(70f,true,false,true,true,7100,-25f);assertTrue(back.yaw>0f&&back.pitch<0f)
  s.update(5f,true,false,true,true,7500,10f);s.update(5f,true,false,true,true,7900,10f)
  assertEquals(SketchSequence.Phase.DONE,s.phase)
 }
 @Test fun limitsAndMissingFeedbackRemainEnforcedDuringExplorationAndNarration(){
  val s=SketchSequence();assertTrue(s.startLook(LookGoal(90f,80f),0f,20f,50f,1000))
  assertEquals(67.5f,s.targetYaw,0f);assertEquals(50f,s.targetPitch,0f)
  capture(s,67.5f,50f,2000)
  s.narrateViews(listOf(Drive(67.5f,50f),Drive(0f,50f)),3400);s.replyReady(3400)
  s.update(50f,true,false,true,true,6000,67.5f)
  val d=s.update(50f,true,false,true,true,6100,67.5f);assertTrue(d.yaw<0f);assertTrue(kotlin.math.abs(d.yaw)<=.045f)
  assertEquals(Drive(),s.update(50f,false,false,true,true,6200,67.5f));assertEquals(SketchSequence.Phase.FAILED,s.phase)
  s.cancel();assertEquals(Drive(),s.update(50f,true,false,true,true,6300,67.5f))
 }
 @Test fun uncalibratedStationaryCaptureCannotEscalateToMovement(){
  val s=SketchSequence();s.startFront(1000);s.update(0f,false,false,false,false,1700);s.photoReady(1800)
  assertFalse(s.lookAgain(LookGoal(30f,0f),70f,1900));assertFalse(s.requiresMovement)
 }
}

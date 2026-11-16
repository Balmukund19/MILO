package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class VisualCommandsTest {
    @Test fun rearAroundDirectionsAndTableObjectsRouteWithoutConfirmation() {
        val cases=mapOf("look what's behind" to TableAction.BEHIND,"see behind you" to TableAction.BEHIND,
            "look around" to TableAction.AROUND,"scan the room" to TableAction.AROUND,
            "Milo turn right" to TableAction.RIGHT,"milo trun righ" to TableAction.RIGHT,
            "please turn left" to TableAction.LEFT,"Milo look up" to TableAction.UP,"turn down" to TableAction.DOWN,
            "look at my laptop" to TableAction.LOOK,"describe my cup" to TableAction.LOOK,
            "look at my laptop in my hands" to TableAction.FRONT,"look on the table" to TableAction.LOOK)
        cases.forEach{(text,action)->assertEquals(text,action,TableDialogue().accept(text,1000))}
        val dialogue=TableDialogue();dialogue.accept("here you can see",1000)
        assertEquals(TableAction.BEHIND,dialogue.accept("look behind",2000));assertFalse(dialogue.awaitingConfirmation)
        assertEquals(TableAction.NONE,dialogue.accept("yes",3000))
    }
    @Test fun negativeCommandsNeverMoveOrCapture() {
        listOf("don't look around","do not turn left","stop looking behind","no look around","never look at my laptop").forEach{
            assertEquals(it,TableAction.NONE,TableDialogue().accept(it,1000))
        }
    }
    private fun arrive(s:SketchSequence,pitch:Float,yaw:Float,time:Long) {
        s.update(pitch,true,false,true,true,time,yaw)
        s.update(pitch,true,false,true,true,time+400,yaw)
        s.update(pitch,true,false,true,true,time+500,yaw)
        s.update(pitch,true,false,true,true,time+1200,yaw)
    }
    @Test fun aroundCapturesLeftRightFrontAndWaitsForAllThreeThenReturns() {
        val s=SketchSequence();assertTrue(s.startAround(5f,10f,1000));assertEquals(100f,s.yawLimit,0f)
        assertEquals(-80f,s.targetYaw,0f);assertEquals(3,s.photoCount)
        assertTrue(s.update(5f,true,false,true,true,1100,10f).yaw<0)
        for((index,yaw) in listOf(-80f,100f,10f).withIndex()) {
            val t=2000L+index*2000
            arrive(s,5f,yaw,t);assertEquals(SketchSequence.Phase.CAPTURE,s.phase)
            assertEquals(index,s.photoIndex);s.photoReady(t+1300)
            assertEquals(if(index==2)SketchSequence.Phase.WAIT_REPLY else SketchSequence.Phase.DOWN,s.phase)
        }
        s.replyReady(8000);s.speechFinished(9000)
        arrive(s,5f,10f,10000);assertEquals(SketchSequence.Phase.DONE,s.phase)
    }
    @Test fun turnsHoldNewPoseWithoutCapturingAndClampAtLimits() {
        val s=SketchSequence();assertTrue(s.startDirection(TableAction.RIGHT,0f,60f,1000))
        assertEquals(67.5f,s.targetYaw,0f);assertTrue(s.moveOnly)
        arrive(s,0f,67.5f,2000);assertEquals(SketchSequence.Phase.DONE,s.phase)
        s.cancel();assertTrue(s.startDirection(TableAction.UP,-30f,0f,4000));assertEquals(-37.5f,s.targetPitch,0f)
        arrive(s,-37.5f,0f,5000);assertEquals(SketchSequence.Phase.DONE,s.phase)
    }
    @Test fun toursStopOnFeedbackLossTimeoutAndCancellation() {
        for(reason in 0..3){
            val s=SketchSequence();s.startAround(0f,0f,1000)
            assertEquals(Drive(),s.update(0f,reason!=0,false,reason!=1,reason!=2,if(reason==3)22000 else 1100,0f))
            assertEquals(SketchSequence.Phase.FAILED,s.phase)
        }
        val s=SketchSequence();s.startAround(0f,67.5f,1000);assertEquals(157.5f,s.yawLimit,0f)
        s.cancel();assertEquals(Drive(),s.update(0f,true,false,true,true,2000,0f))
    }
}

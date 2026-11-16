package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class VisualIdleTest {
    @Test fun clearFrontAndTableRequestsChooseDifferentActions() {
        listOf("see this","look at this","how do I look","look at my hands","look at this sketch I am holding in front of you").forEach {
            assertEquals(it,TableAction.FRONT,TableDialogue().accept(it,1000))
        }
        listOf("look what I have drawn","look what I have drown","look at this sketch","can you see what I am drawing","see the toy on the table").forEach {
            assertEquals(it,TableAction.LOOK,TableDialogue().accept(it,1000))
        }
    }
    @Test fun clarificationIsConsumedOnceAndHereOverridesTable() {
        val d=TableDialogue();assertEquals(TableAction.ASK,d.accept("I had this thing can you tell me what it is",1000))
        assertEquals(TableAction.LOOK,d.accept("yes",2000));assertEquals(TableAction.NONE,d.accept("yes",2100))
        d.accept("here you can see",3000)
        assertEquals(TableAction.FRONT,d.accept("no, I am holding it in my hands",3100))
        d.photoTaken(TableAction.FRONT,4000)
        assertEquals(TableAction.FRONT,d.accept("what is this",5000))
        d.reset();assertEquals(TableAction.ASK,d.accept("what is this",6000))
    }
    @Test fun frontPhotoNeverRequiresMotionOrReturnsThroughAMotionPhase() {
        val s=SketchSequence();assertTrue(s.startFront(1000))
        assertEquals(Drive(),s.update(Float.NaN,false,false,false,false,1700,yaw=Float.NaN))
        assertEquals(SketchSequence.Phase.CAPTURE,s.phase)
        s.photoReady(1800);s.replyReady(1900);s.speechFinished(2000)
        assertEquals(SketchSequence.Phase.DONE,s.phase)
    }
    @Test fun steadyNonSpeechProbabilitiesNeverProduceSpeechAtTimeout() {
        val e=SpeechEndpoint()
        repeat(937){assertFalse(e.accept(.3f));assertFalse(e.speaking)}
        assertTrue(e.accept(.3f));assertFalse(e.speaking)
    }
    @Test fun sleepyDipClampsTravelAndWakeReturnsQuicklyToSavedPose() {
        val s=SleepyIdle();assertTrue(s.start(0f,10f,70f,1000));assertEquals(70f,s.targetPitch,0f)
        assertEquals(4f/280f,s.update(0f,10f,true,true,true,false,1100).pitch,.0001f)
        s.update(35f,10f,true,true,true,true,5000);assertEquals(.5f,s.sleepiness,.001f)
        s.wake(6000);assertEquals(0f,s.update(70f,10f,true,true,true,true,6100).yaw,0f)
        assertEquals(-120f/280f,s.update(70f,10f,true,true,true,true,6200).pitch,.0001f)
        s.update(0f,10f,true,true,true,false,7000);s.update(0f,10f,true,true,true,false,7250)
        assertEquals(SleepyIdle.Phase.DONE,s.phase)
    }
    @Test fun sleepyPauseWakesAutomaticallyAndStopsOnAnyPermissionLoss() {
        val s=SleepyIdle();s.start(0f,0f,80f,1000)
        s.update(80f,0f,true,true,true,false,21000);s.update(80f,0f,true,true,true,false,21250)
        assertEquals(SleepyIdle.Phase.NAP,s.phase)
        s.update(80f,0f,true,true,true,false,23000);assertEquals(SleepyIdle.Phase.WAKE,s.phase)
        assertEquals(Drive(),s.update(80f,0f,false,true,true,false,23100));assertEquals(SleepyIdle.Phase.FAILED,s.phase)
        s.cancel();assertFalse(s.active);assertEquals(0f,s.sleepiness,0f)
    }
}

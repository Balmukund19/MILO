package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class SketchSequenceTest {
    @Test fun returnCorrectsBothPitchAndYawAfterReplyGestures() {
        val s=SketchSequence();s.start(5f,-37.5f,70f,1000,yaw=12f);s.recover(2000)
        val drive=s.update(60f,true,false,true,true,2100,yaw=20f)
        assertTrue(drive.yaw<0f&&drive.pitch<0f)
        s.update(5f,true,false,true,true,2200,yaw=20f)
        assertEquals(SketchSequence.Phase.RETURN,s.phase)
    }
    @Test fun calibrationPermissionIsNeverInheritedAcrossConnections() {
        val session=MotionSession()
        assertFalse(session.allowsMovement(true))
        session.beginCalibration();assertTrue(session.allowsMovement(true));assertFalse(session.calibrated)
        session.finishCalibration(false);assertFalse(session.allowsMovement(true))
        session.beginCalibration();session.finishCalibration(true);assertTrue(session.allowsMovement(true))
        assertFalse(session.allowsMovement(false))
        session.reset();assertFalse(session.allowsMovement(true))
    }
    @Test fun sketchAliasesAndOrdinaryConversationAreDistinct() {
        listOf("Look what I have sketched", "look at my drawing", "check my sketch", "take a picture", "Click a photo", "describe this painting").forEach{assertTrue(it,isSketchCommand(it))}
        listOf("Tell me a story", "I like drawing", "look at me", "photography is fun").forEach{assertFalse(it,isSketchCommand(it))}
    }
    @Test fun targetIsClampedToConfiguredTravelAndCannotBeStartedTwice() {
        val s=SketchSequence();assertTrue(s.start(10f,-37.5f,50f,1000));assertEquals(50f,s.targetPitch,0f)
        assertFalse(s.start(0f,-37.5f,70f,1100));assertEquals(10f,s.homePitch,0f)
        assertTrue(s.update(10f,true,false,true,true,1200).pitch>0)
    }
    @Test fun noCaptureUntilAtTargetAndSettledThenReturnToOriginalAngle() {
        val s=SketchSequence();s.start(0f,-37.5f,70f,1000)
        s.update(70f,true,true,true,true,1200);assertEquals(SketchSequence.Phase.DOWN,s.phase)
        s.update(70f,true,false,true,true,1500);s.update(70f,true,false,true,true,1900)
        assertEquals(SketchSequence.Phase.SETTLE,s.phase)
        s.update(70f,true,false,true,true,2000);s.update(70f,true,false,true,true,2700)
        assertEquals(SketchSequence.Phase.CAPTURE,s.phase)
        s.photoReady(2800);s.replyReady(3000);s.speechFinished(4000)
        assertTrue(s.update(70f,true,false,true,true,4100).pitch<0)
        s.update(0f,true,false,true,true,5000);s.update(0f,true,false,true,true,5400)
        assertEquals(SketchSequence.Phase.DONE,s.phase)
    }
    @Test fun missingFeedbackDisconnectAndTimeoutNeverCaptureOrContinueMotion() {
        for(reason in 0..3) {
            val s=SketchSequence();s.start(0f,-37.5f,70f,1000)
            assertEquals(Drive(),s.update(0f,reason!=0,false,reason!=1,reason!=2,if(reason==3)22000 else 1200))
            assertEquals(SketchSequence.Phase.FAILED,s.phase)
        }
    }
    @Test fun cancellationAndApiFailureReturnRespectTheOriginalPosition() {
        val s=SketchSequence();s.start(5f,-37.5f,70f,1000);s.recover(2000)
        assertTrue(s.update(60f,true,false,true,true,2100).pitch<0)
        s.cancel();assertFalse(s.active);assertEquals(Drive(),s.update(60f,true,false,true,true,2200))
    }
}

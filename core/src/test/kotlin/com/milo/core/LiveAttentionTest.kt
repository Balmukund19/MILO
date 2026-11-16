package com.milo.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class LiveAttentionTest {
    private fun tick(s:LiveAttention,now:Long,yaw:Float=0f,pitch:Float=0f,faceTime:Long?=now,error:Drive=Drive(),fresh:Boolean=true,connected:Boolean=true,calibrated:Boolean=true,moving:Boolean=false,eligible:Boolean=true)=
        s.update(yaw,pitch,faceTime,error,moving,eligible,fresh,connected,calibrated,now)
    @Test fun settlesOnFaceThenStartsSlowLooksAnchoredToThatPose() {
        val s=LiveAttention(1000)
        tick(s,1000,12f,5f);tick(s,1999,12f,5f);assertTrue(s.attentive)
        val drive=tick(s,2000,12f,5f)
        assertEquals(LiveAttention.Phase.DRIFT,s.phase)
        assertEquals(12f,s.anchorYaw,0f);assertEquals(5f,s.anchorPitch,0f)
        assertTrue(drive.yaw<0f);assertTrue(abs(drive.yaw)<=5f/280f)
        val anchor=s.anchorYaw
        tick(s,2100,0f,5f)
        assertEquals(anchor,s.anchorYaw,0f) // Idle does not move its reference frame.
        assertTrue(hypot(s.targetYaw-s.anchorYaw,s.targetPitch-s.anchorPitch)<=60f)
    }
    @Test fun doesNotEnterIdleUntilCenteredAndStationary() {
        val s=LiveAttention(1000);tick(s,1000)
        tick(s,2000,error=Drive(.2f,0f));assertTrue(s.attentive)
        tick(s,2200,moving=true);assertTrue(s.attentive)
        tick(s,2400);assertEquals(LiveAttention.Phase.DRIFT,s.phase)
    }
    @Test fun edgeOfViewOrLostFaceReturnsInsteadOfContinuingAway() {
        for(edge in listOf(false,true)){
            val s=LiveAttention(1000);tick(s,1000);tick(s,2000)
            val drive=tick(s,2501,-10f,0f,faceTime=if(edge)2501L else null,error=if(edge)Drive(.8f,0f)else Drive())
            assertEquals(LiveAttention.Phase.RETURN,s.phase);assertTrue(drive.yaw>0f)
        }
    }
    @Test fun meaningfulWordsInterruptWanderingAndClearSleepIntent() {
        for(text in listOf("hello Milo","yes","no","look at my sketch","42"))assertTrue(text,meaningfulSpeech(text))
        for(text in listOf("","...","um uh hmm","mmm"))assertFalse(text,meaningfulSpeech(text))
        val s=LiveAttention(1000);tick(s,1000);tick(s,2000);s.wake(2100)
        assertEquals(LiveAttention.Phase.RETURN,s.phase)
        tick(s,2200);tick(s,2500)
        assertTrue(s.attentive);assertFalse(s.wantsSleep)
        tick(s,2600);assertTrue(s.attentive)
    }
    @Test fun completedLooksCheckBackAtFaceThenRequestSleepAndWakeAttentive() {
        val s=LiveAttention(1000);var now=1000L;tick(s,now)
        repeat(2){
            now+=1100;tick(s,now)
            var steps=0
            while(s.phase==LiveAttention.Phase.DRIFT&&steps++<5){
                val yaw=s.targetYaw;val pitch=s.targetPitch
                now+=100;tick(s,now,yaw,pitch);now+=1600;tick(s,now,yaw,pitch)
                assertTrue(hypot(s.targetYaw-s.anchorYaw,s.targetPitch-s.anchorPitch)<=60f)
            }
            assertEquals(LiveAttention.Phase.RETURN,s.phase)
            now+=100;tick(s,now);now+=300;tick(s,now)
            assertTrue(s.attentive)
        }
        assertTrue(s.wantsSleep);assertEquals(58f,s.sleepLimit(70f),0f)
        s.sleepStarted();assertEquals(LiveAttention.Phase.SLEEP,s.phase)
        assertEquals(Drive(),tick(s,now+100,0f,45f,faceTime=null))
        s.sleepFinished(now+1000);assertTrue(s.attentive);assertFalse(s.wantsSleep)
    }
    @Test fun angularBoundaryAndLostPermissionsAlwaysStopIdle() {
        for(reason in 0..3){
            val s=LiveAttention(1000);tick(s,1000);tick(s,2000)
            assertEquals(Drive(),tick(s,2100,yaw=if(reason==3)61f else -5f,fresh=reason!=0,connected=reason!=1,calibrated=reason!=2))
            assertEquals(LiveAttention.Phase.FAILED,s.phase)
        }
        val s=LiveAttention(1000);tick(s,1000,65f,35f);tick(s,2000,65f,35f)
        assertTrue(s.targetYaw in -67.5f..67.5f);assertTrue(s.targetPitch in -37.5f..37.5f)
        s.cancel(2100);assertFalse(s.active);assertFalse(s.anchorReady)
    }
    @Test fun sleepyDipCanShortenToKeepTheFaceVisibleThenWakeHome() {
        val s=SleepyIdle();assertTrue(s.start(0f,0f,58f,1000))
        s.shortenDownTarget(12f);assertEquals(12f,s.targetPitch,0f)
        s.update(12f,0f,true,true,true,false,5000);s.update(12f,0f,true,true,true,false,5250)
        assertEquals(SleepyIdle.Phase.NAP,s.phase);assertEquals(1f,s.sleepiness,0f)
        s.wake(5300);assertTrue(s.update(12f,0f,true,true,true,true,5350).pitch<0f)
        s.update(0f,0f,true,true,true,false,6000);s.update(0f,0f,true,true,true,false,6250)
        assertEquals(SleepyIdle.Phase.DONE,s.phase)
    }
}

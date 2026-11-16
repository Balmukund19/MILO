package com.milo.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class MotionTest {
    private fun calibratedTracking()=TrackingController().apply{
        setRestMarker(FaceTarget(1,0f,0f,1f,0));assertTrue(setCameraResponse(-1f,0f,0f,-1f))
    }
    @Test fun disconnectedCannotMove() {
        val g = SimulatedGimbalController(); g.drive(Drive(1f,1f)); g.tick(.1f)
        assertEquals(0f,g.state.yaw,0f)
    }
    @Test fun motionIsBoundedAndStopsImmediately() {
        val g = SimulatedGimbalController(); g.connect(); g.drive(Drive(100f,-100f))
        repeat(10000) { g.tick(.1f) }
        assertEquals(60f,g.state.yaw,0f); assertEquals(-35f,g.state.pitch,0f)
        g.stop(); val before=g.state; g.tick(.1f); assertEquals(before,g.state)
        g.disconnect(); assertFalse(g.state.connected)
    }
    @Test fun invalidCommandsCannotPoisonState() {
        assertEquals(Drive(),Drive(Float.NaN,Float.POSITIVE_INFINITY).safe())
    }
    @Test fun trackingHonorsDeadZoneAndAcceleration() {
        val c=calibratedTracking()
        assertEquals(Drive(),c.update(FaceTarget(1,.01f,.01f,1f,0),0,.04f,.3f))
        var old=Drive()
        repeat(100) {
            val d=c.update(FaceTarget(1,1f,-1f,1f,it*40L),it*40L,.04f,.3f)
            assertTrue(abs(d.yaw-old.yaw)<=.03201f); assertTrue(abs(d.yaw)<=.3f); old=d
        }
        assertEquals(Drive(),c.update(FaceTarget(1,1f,1f,1f,0),5000,.04f,.3f))
    }
    @Test fun loweringSpeedAppliesImmediately() {
        val c=calibratedTracking()
        repeat(100) { c.update(FaceTarget(1,1f,0f,1f,it*40L),it*40L,.04f,.35f) }
        assertTrue(c.update(FaceTarget(1,1f,0f,1f,4000),4000,.04f,.05f).yaw<=.05f)
    }
    @Test fun smallOffsetsDriveContinuouslyAndNeutralStopsBothAxes() {
        val c=calibratedTracking()
        val drive=c.update(FaceTarget(1,.07f,-.07f,1f,1000),1000,.04f,.12f)
        assertTrue(drive.yaw>0f&&drive.pitch<0f)
        assertTrue(AttentionController().update(FaceTarget(1,.03f,0f,1f,1000),Drive(.03f,0f),1000).moveHead)
        assertEquals(Drive(),c.update(FaceTarget(1,.01f,-.01f,1f,1040),1040,.04f,.12f))
        assertEquals(Drive(),c.update(null,2000,.04f,.12f))
    }
    @Test fun selectionRetainsPersonAndWaitsBeforeSwitching() {
        val s=FaceSelector(); val a=FaceTarget(1,-.7f,0f,.3f,0)
        val b=FaceTarget(2,.7f,0f,.9f,50)
        assertEquals(a,s.select(listOf(a),0))
        assertEquals(a,s.select(listOf(a,b),50))
        assertNull(s.select(listOf(b),200))
        assertEquals(b,s.select(listOf(b),1600))
    }
    @Test fun gestureOwnsAxesThenReleases() {
        val a=GimbalArbiter(); val t=Drive(.3f,.3f); a.begin(Gesture.NOD,0)
        val d=a.resolve(t,200,.35f); assertEquals(0f,d.yaw,0f); assertEquals(.18f,d.pitch,.001f)
        assertEquals(Drive(),a.resolve(t,900,.35f))
        assertEquals(.02f,a.resolve(t,940,.35f).yaw,.001f)
        assertEquals(t,a.resolve(t,1500,.35f))
        a.begin(Gesture.SHAKE,1000); a.cancel(); assertEquals(t,a.resolve(t,1200,.35f))
    }
}

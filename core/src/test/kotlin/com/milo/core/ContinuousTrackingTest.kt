package com.milo.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class ContinuousTrackingTest {
    private fun controller(yawResponse:Float=-1f,pitchResponse:Float=-1f)=TrackingController().apply{
        setRestMarker(FaceTarget(1,.4f,-.3f,1f,0))
        assertTrue(setCameraResponse(yawResponse,0f,0f,pitchResponse))
    }
    @Test fun speedIncreasesWithDistanceAndBothDiagonalAxesDrive() {
        fun settled(offset:Float):Drive{
            val c=controller();var d=Drive()
            repeat(30){val now=1000+it*40L;d=c.update(FaceTarget(1,-offset,offset,1f,now),now,.04f,.16f)}
            return d
        }
        val near=settled(.05f);val middle=settled(.25f);val far=settled(.8f)
        assertTrue(near.yaw<0&&near.pitch>0)
        assertTrue(abs(near.yaw)<abs(middle.yaw)&&abs(middle.yaw)<abs(far.yaw))
        assertEquals(.16f,far.pitch,.00001f)
        val c=controller();assertEquals(Drive(),c.update(FaceTarget(1,0f,0f,1f,1000),1000,.04f,.16f))
    }
    @Test fun crossingCenterReversesInsteadOfHoldingTheOldDirection() {
        val c=controller()
        repeat(10){val now=1000+it*40L;c.update(FaceTarget(1,.6f,-.6f,1f,now),now,.04f,.16f)}
        val reverse=c.update(FaceTarget(1,-.08f,.08f,1f,1400),1400,.04f,.16f)
        assertTrue(reverse.yaw<0f&&reverse.pitch>0f)
    }
    @Test fun predictionsNeverRefreshTheActualMeasurementAge() {
        val visual=FastVisualBoxTracker();val c=controller()
        visual.observe(FaceTarget(1,.6f,0f,1f,1000),1000)
        val initial=c.update(visual.predict(1000),1000,.1f,.16f)
        val predicted=visual.predict(1250)!!;assertEquals(1000,predicted.timeMs)
        val fading=c.update(predicted,1250,.1f,.16f)
        assertTrue(abs(fading.yaw)<abs(initial.yaw))
        assertNull(visual.predict(1301))
        assertEquals(Drive(),c.update(null,1301,.04f,.16f))
        assertEquals(Drive(),c.update(FaceTarget(1,1f,1f,1f,1000),1400,.04f,.16f))
    }
    @Test fun calibrationLossAndInvalidCoordinatesLeaveTheJoystickNeutral() {
        val c=TrackingController();val face=FaceTarget(1,.6f,.6f,1f,1000)
        assertEquals(Drive(),c.update(face,1000,.04f,.16f))
        c.setRestMarker(face);assertEquals(Drive(),c.update(face,1000,.04f,.16f))
        c.setCameraResponse(-1f,0f,0f,-1f);assertTrue(c.update(face,1000,.04f,.16f).yaw>0)
        c.clearCalibration();assertEquals(Drive(),c.update(face,1040,.04f,.16f))
        c.setCameraResponse(-1f,0f,0f,-1f)
        assertEquals(Drive(),c.update(face.copy(x=Float.NaN),1080,.04f,.16f))
    }
    @Test fun closedLoopConvergesWithEitherMotorSignAndDelayedCameraFrames() {
        for(sx in listOf(-1f,1f))for(sy in listOf(-1f,1f)){
            val c=controller(sx,sy);val guard=MotorGuard();var x=.75f;var y=-.65f
            var measured=FaceTarget(1,x,y,1f,1000)
            repeat(250){
                val now=1000+it*40L
                if(it%3==0)measured=FaceTarget(1,x,y,1f,now)
                val request=c.update(measured,now,.04f,.16f)
                val drive=guard.apply(request,true,true,0f,0f,now,now,now,.04f)
                x+=sx*drive.yaw*9f*.04f;y+=sy*drive.pitch*9f*.04f
                assertTrue(x.isFinite()&&y.isFinite());assertTrue(abs(drive.yaw)<=.16f&&abs(drive.pitch)<=.16f)
            }
            assertTrue("yaw sign $sx: $x",abs(x)<.035f)
            assertTrue("pitch sign $sy: $y",abs(y)<.035f)
        }
    }
}

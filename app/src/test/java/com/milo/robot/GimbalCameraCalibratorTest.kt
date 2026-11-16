package com.milo.robot

import com.milo.core.Drive
import com.milo.core.FaceTarget
import org.junit.Assert.*
import org.junit.Test

class GimbalCameraCalibratorTest {
    private fun face(at:Long,x:Float=0f,y:Float=0f)=FaceTarget(1,x,y,.2f,at)
    private fun command(calibrator:GimbalCameraCalibrator,at:Long,face:FaceTarget?,moving:Boolean=false)=calibrator.update(face,moving,at)!!.first

    @Test fun baselineAndInPulseFramesCannotMeasureOutgoingYaw(){
        val c=GimbalCameraCalibrator();val baseline=face(1000)
        c.start(baseline,1000)
        assertEquals(Drive(.055f,0f),command(c,1000,baseline))
        assertEquals(Drive(),command(c,1280,face(1279,.1f)))
        assertEquals(Drive(),command(c,1290,baseline))
        assertEquals(Drive(),command(c,1300,face(1279,.1f)))
        assertEquals(Drive(),command(c,1310,face(1400,.1f)))
        assertTrue(c.running)
        assertEquals(Drive(-.055f,0f),command(c,1320,face(1310,.1f)))
    }

    @Test fun returnNeedsItsOwnFreshBaselineBeforePitchPulse(){
        val c=GimbalCameraCalibrator();c.start(face(1000),1000)
        command(c,1280,face(1280,.1f))
        command(c,1300,face(1290,.1f))
        assertEquals(Drive(),command(c,1580,face(1570,.04f)))
        assertEquals(Drive(),command(c,1590,face(1290,.1f)))
        assertEquals(Drive(),command(c,1600,face(1570,.04f)))
        // This fresh return frame is accepted as the pitch baseline while neutral.
        assertEquals(Drive(),command(c,1620,face(1610,.01f)))
        assertEquals(Drive(0f,.055f),command(c,1630,face(1610,.01f)))
    }

    @Test fun fullSequenceMeasuresOnlyFreshSettledFramesAndReleasesDrive(){
        val c=GimbalCameraCalibrator();assertNull(c.update(null,false,900))
        c.start(face(1000,.01f,.02f),1000)
        assertEquals(Drive(.055f,0f),command(c,1000,face(1000)))
        assertEquals(Drive(),command(c,1280,face(1270,.13f,.03f)))
        assertEquals(Drive(),command(c,1300,face(1290,.13f,.03f),true))
        assertEquals(Drive(-.055f,0f),command(c,1320,face(1310,.13f,.03f)))
        assertEquals(Drive(),command(c,1600,face(1590,.03f,.04f)))
        assertEquals(Drive(),command(c,1620,face(1610,.02f,.04f)))
        assertEquals(Drive(0f,.055f),command(c,1640,face(1630,.02f,.04f)))
        assertEquals(Drive(),command(c,1900,face(1890,.03f,.18f)))
        assertEquals(Drive(),command(c,1920,face(1890,.03f,.18f)))
        assertEquals(Drive(0f,-.055f),command(c,1940,face(1930,.03f,.18f)))
        assertEquals(Drive(),command(c,2220,face(2210),true))
        val finished=c.update(face(2230),false,2240)!!
        assertEquals(Drive(),finished.first)
        val result=finished.second!!
        assertEquals(.12f,result.yawX,.0001f);assertEquals(.01f,result.yawY,.0001f)
        assertEquals(.01f,result.pitchX,.0001f);assertEquals(.14f,result.pitchY,.0001f)
        assertFalse(c.running);assertFalse(c.failed)
        assertNull(c.update(face(2250),false,2260))
    }

    @Test fun missingFaceDuringMeasurementTimesOutAndReleasesDrive(){
        val c=GimbalCameraCalibrator();c.start(face(1000),1000)
        command(c,1280,null)
        assertEquals(Drive(),command(c,2000,null))
        assertEquals(Drive(),command(c,5281,null))
        assertTrue(c.failed);assertFalse(c.running)
        assertNull(c.update(null,false,5300))
    }

    @Test fun cancelledCalibrationNoLongerOwnsDrive(){
        val c=GimbalCameraCalibrator();c.start(face(1000),1000)
        assertEquals(Drive(.055f,0f),command(c,1000,face(1000)))
        c.cancel()
        assertFalse(c.running);assertFalse(c.failed)
        assertNull(c.update(face(1100),false,1100))
    }
}
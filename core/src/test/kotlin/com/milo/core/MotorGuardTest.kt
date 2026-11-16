package com.milo.core
import org.junit.Assert.*
import org.junit.Test
class MotorGuardTest {
    @Test fun expandedTravelStillBlocksOutwardMotionAndAllowsReturn() {
        val g=MotorGuard()
        assertEquals(Drive(),g.apply(Drive(1f,1f),true,true,67.5f,70f,0,0,0,.1f,67.5f,70f))
        val back=g.apply(Drive(-1f,-1f),true,true,67.5f,70f,0,0,0,.1f,67.5f,70f)
        assertTrue(back.yaw<0f&&back.pitch<0f)
    }
    @Test fun staleTelemetryOrCommandsAndDisarmingStopImmediately() {
        val g=MotorGuard()
        fun drive(armed:Boolean=true, connected:Boolean=true, telemetry:Long=1000, command:Long=1000)=g.apply(Drive(1f,1f),armed,connected,0f,0f,telemetry,command,1000,.1f)
        assertTrue(drive().yaw>0)
        assertEquals(Drive(),drive(telemetry=0)); assertEquals(Drive(),drive(command=0))
        assertEquals(Drive(),drive(armed=false)); assertEquals(Drive(),drive(connected=false))
    }
    @Test fun travelLimitsAllowOnlyMotionBackTowardCenter() {
        val g=MotorGuard()
        assertEquals(Drive(),g.apply(Drive(1f,-1f),true,true,45f,-25f,0,0,0,.1f))
        val inward=g.apply(Drive(-1f,1f),true,true,45f,-25f,0,0,0,.1f)
        assertTrue(inward.yaw<0 && inward.pitch>0)
    }
    @Test fun outputIsSlowAndBoundedWithImmediateStop() {
        val g=MotorGuard(); var old=0f
        repeat(50) { val d=g.apply(Drive(1f,1f),true,true,0f,0f,0,0,0,.04f)
            assertTrue(d.yaw<=.2f); assertTrue(d.yaw-old<=.02001f); old=d.yaw }
        assertEquals(Drive(),g.apply(Drive(),true,true,0f,0f,0,0,0,.04f))
    }
}

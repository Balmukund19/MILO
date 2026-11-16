package com.milo.core

/** Final hardware boundary. Zero commands bypass the ramp so STOP is immediate. */
class MotorGuard {
    private var output = Drive()
    fun reset() { output=Drive() }
    fun apply(command: Drive, armed: Boolean, connected: Boolean, yaw: Float, pitch: Float,
              telemetryMs: Long, commandMs: Long, now: Long, dt: Float,
              yawLimit: Float = 45f, pitchLimit: Float = 25f, fastTravel:Boolean=false): Drive {
        if(!armed || !connected || now-telemetryMs !in 0..500 || now-commandMs !in 0..300 ||
            !yaw.isFinite() || !pitch.isFinite() || !yawLimit.isFinite() || !pitchLimit.isFinite() || yawLimit<=0 || pitchLimit<=0) { reset(); return output }
        val limit=if(fastTravel)120f/280f else .2f
        val safe=command.safe(limit)
        val desired=Drive(
            if((yaw>=yawLimit && safe.yaw>0) || (yaw<=-yawLimit && safe.yaw<0)) 0f else safe.yaw,
            if((pitch>=pitchLimit && safe.pitch>0) || (pitch<=-pitchLimit && safe.pitch<0)) 0f else safe.pitch)
        val step=(if(dt.isFinite()) dt.coerceIn(0f,.1f) else 0f)*(if(fastTravel)1.5f else .5f)
        fun ramp(value: Float, old: Float)=if(value==0f) 0f else old+(value-old).coerceIn(-step,step)
        output=Drive(ramp(desired.yaw,output.yaw),ramp(desired.pitch,output.pitch))
        return output
    }
}

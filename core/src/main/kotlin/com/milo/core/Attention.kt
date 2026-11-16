package com.milo.core

import kotlin.math.abs
import kotlin.math.exp

/** High-level owner of Milo's attention; more targets can be added without changing motor transport. */
enum class AttentionTarget { PERSON, DRAWING, OBJECT, TABLE, SEARCH, IDLE }

data class AttentionState(
    val target: AttentionTarget,
    val eyeGaze: Drive = Drive(),
    val moveHead: Boolean = false
)

/**
 * An alpha-beta bounding-box tracker. ML Kit establishes identity; this state
 * predicts the person's next image position between detector completions and
 * supplies velocity/confidence to the attention layer.
 */
class FastVisualBoxTracker {
    private var tracked: FaceTarget? = null
    private var vx=0f; private var vy=0f
    private var confidence=0f
    private var updatedAt=0L

    fun reset() { tracked=null; vx=0f; vy=0f; confidence=0f; updatedAt=0L }

    fun observe(face:FaceTarget, now:Long=face.timeMs) {
        val old=tracked
        if(old==null) {
            tracked=face.copy(timeMs=now); vx=0f; vy=0f; confidence=1f; updatedAt=now; return
        }
        val dt=((now-updatedAt)/1000f).coerceIn(.016f,.35f)
        val predictedX=old.x+vx*dt; val predictedY=old.y+vy*dt
        val rx=face.x-predictedX; val ry=face.y-predictedY
        val alpha=.68f; val beta=.16f
        vx=(vx+beta*rx/dt).coerceIn(-3f,3f)
        vy=(vy+beta*ry/dt).coerceIn(-3f,3f)
        tracked=face.copy(x=predictedX+alpha*rx,y=predictedY+alpha*ry,timeMs=now)
        confidence=(confidence+.35f).coerceAtMost(1f); updatedAt=now
    }

    /** Predicted target remains valid only briefly; this is not a substitute for re-detection. */
    fun predict(now:Long):FaceTarget? {
        val old=tracked?:return null; val age=now-updatedAt
        if(age !in 0..300L) return null
        val seconds=age.coerceAtMost(80L)/1000f
        val c=confidence*exp(-age/1000f*2.4f)
        if(c<.24f) return null
        return old.copy(x=(old.x+vx*seconds).coerceIn(-1f,1f),y=(old.y+vy*seconds).coerceIn(-1f,1f),timeMs=updatedAt)
    }

    fun velocity()=Drive(vx,vy)
}

/** Decides what Milo is attending to; it does not know Bluetooth or camera implementation details. */
class AttentionController {
    var target:AttentionTarget=AttentionTarget.IDLE; private set
    private var personLostAt=0L

    fun update(person:FaceTarget?, relative:Drive, now:Long):AttentionState {
        if(person==null) {
            if(personLostAt==0L) personLostAt=now
            target=if(now-personLostAt>850L) AttentionTarget.SEARCH else AttentionTarget.IDLE
            return AttentionState(target)
        }
        personLostAt=0L; target=AttentionTarget.PERSON
        // Eyes lead attention. The head moves only outside the broad arrival window.
        val eyes=Drive(relative.yaw.coerceIn(-.75f,.75f),relative.pitch.coerceIn(-.65f,.65f))
        val outside=abs(relative.yaw)>.02f || abs(relative.pitch)>.02f
        return AttentionState(target,eyes,outside)
    }
}

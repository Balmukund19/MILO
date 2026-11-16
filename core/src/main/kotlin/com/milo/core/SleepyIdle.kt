package com.milo.core

import kotlin.math.abs
import kotlin.math.sign

/** Slow doze, brief nap, quick wake. Only fresh calibrated angle feedback drives it. */
class SleepyIdle {
    enum class Phase { IDLE, DOWN, NAP, WAKE, DONE, FAILED }
    var phase=Phase.IDLE;private set
    var homePitch=0f;private set
    var homeYaw=0f;private set
    var targetPitch=0f;private set
    var sleepiness=0f;private set
    private var began=0L
    private var stable=0L
    private var holdNap=false
    val active get()=phase in setOf(Phase.DOWN,Phase.NAP,Phase.WAKE)
    fun start(pitch:Float,yaw:Float,limit:Float,now:Long,hold:Boolean=false):Boolean {
        if(active||!pitch.isFinite()||pitch !in -37.5f..37.5f||!yaw.isFinite()||abs(yaw)>67.5f||!limit.isFinite()||limit !in 0f..80f)return false
        holdNap=hold;homePitch=pitch;homeYaw=yaw;targetPitch=minOf(pitch+80f,limit)
        if(targetPitch-pitch<5f)return false
        sleepiness=0f;enter(Phase.DOWN,now);return true
    }
    fun cancel(){phase=Phase.IDLE;sleepiness=0f}
    fun wake(now:Long){if(active&&phase!=Phase.WAKE)enter(Phase.WAKE,now)}
    /** Let camera feedback shorten the doze before the user's face reaches an edge. */
    fun shortenDownTarget(pitch:Float){
        if(phase==Phase.DOWN&&pitch.isFinite()&&pitch-homePitch>=5f)targetPitch=minOf(targetPitch,pitch)
    }
    private fun enter(next:Phase,now:Long){phase=next;began=now;stable=0L}
    fun update(pitch:Float,yaw:Float,fresh:Boolean,connected:Boolean,calibrated:Boolean,moving:Boolean,now:Long):Drive {
        if(!active)return Drive()
        if(!fresh||!connected||!calibrated||!pitch.isFinite()||!yaw.isFinite()||(!(holdNap&&phase==Phase.NAP)&&now-began>if(phase==Phase.DOWN)45000L else 20000L)){phase=Phase.FAILED;sleepiness=0f;return Drive()}
        if(phase==Phase.NAP){sleepiness=1f;if(!holdNap&&now-began>=1600L)enter(Phase.WAKE,now);return Drive()}
        val goal=if(phase==Phase.DOWN)targetPitch else homePitch
        val delta=goal-pitch
        val yawDelta=homeYaw-yaw
        sleepiness=if(phase==Phase.DOWN)((pitch-homePitch)/(targetPitch-homePitch)).coerceIn(0f,1f) else 0f
        if(abs(delta)<=1f&&abs(yawDelta)<=1f){
            if(moving)stable=0L else if(stable==0L)stable=now
            if(stable>0&&now-stable>=250L){if(phase==Phase.DOWN)enter(Phase.NAP,now)else{phase=Phase.DONE;sleepiness=0f}}
            return Drive()
        }
        stable=0L
        val speed=if(phase==Phase.DOWN)minOf(4f,maxOf(0f,abs(delta)-1f)/.25f)/280f*sign(delta) else fastTravelPitch(delta)
        return Drive(if(abs(yawDelta)<=1f)0f else (yawDelta*.012f).coerceIn(-.09f,.09f),speed)
    }
}

/** OM2 speed request with braking for BLE and sensor delay. */
fun fastTravelPitch(delta:Float):Float {
    if(abs(delta)<=1f)return 0f
    val remaining=abs(delta)-1f
    return sign(delta)*minOf(120f,remaining/.20f,kotlin.math.sqrt(2f*400f*remaining))/280f
}

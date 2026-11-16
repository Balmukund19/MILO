package com.milo.robot

import com.milo.core.Drive
import com.milo.core.FaceTarget

/** Optical calibration: learn camera displacement from safe, short gimbal pulses. */
class GimbalCameraCalibrator {
    data class Result(val yawX:Float,val yawY:Float,val pitchX:Float,val pitchY:Float)
    private enum class Step { IDLE,YAW_FORWARD,YAW_SAMPLE,YAW_RETURN,YAW_RETURN_SAMPLE,PITCH_FORWARD,PITCH_SAMPLE,PITCH_RETURN,DONE,FAILED }
    private var step=Step.IDLE; private var began=0L; private var baseline:FaceTarget?=null
    private var yawX=0f; private var yawY=0f; private var pitchX=0f; private var pitchY=0f
    val running get()=step !in setOf(Step.IDLE,Step.DONE,Step.FAILED)
    val failed get()=step==Step.FAILED
    fun start(face:FaceTarget,now:Long) { baseline=face; began=now; step=Step.YAW_FORWARD }
    fun cancel(){step=Step.IDLE;baseline=null}
    /** Return the exclusive gimbal command for this calibration frame, or null when done. */
    fun update(face:FaceTarget?, phoneMoving:Boolean, now:Long):Pair<Drive,Result?>? {
        // DONE/FAILED are terminal states. Returning a zero command here used to
        // override face-follow forever after a successful calibration.
        if(step in setOf(Step.IDLE,Step.DONE,Step.FAILED)) return null
        // A recent detection may still precede the pulse that we are measuring.
        // Require a frame captured after the stop command, not just one whose
        // callback arrived after it. Never accept a future-dated observation.
        fun freshAfter(stoppedAt:Long)=face?.takeIf { now-it.timeMs in 0..900L && it.timeMs>stoppedAt }
        fun moved():Pair<Float,Float>? { val b=baseline?:return null; val f=freshAfter(began)?:return null; return (f.x-b.x) to (f.y-b.y) }
        fun advance(next:Step){step=next;began=now}
        // CameraX/ML Kit may drop one or two frames as the gimbal begins a motion.  Do
        // not abandon the optical measurement until it has had time to reacquire.
        if(now-began>4000L && step !in setOf(Step.DONE,Step.FAILED,Step.IDLE)) {
            step=Step.FAILED
            return Drive() to null
        }
        return when(step) {
            // Small pulses plus a gyro-confirmed settling period produce an optical
            // measurement instead of sampling a blurred, moving camera image.
            Step.YAW_FORWARD -> if(now-began<280L) Drive(.055f,0f) to null else { advance(Step.YAW_SAMPLE); Drive() to null }
            Step.YAW_SAMPLE -> if(phoneMoving) Drive() to null else moved()?.let { (x,y)->yawX=x;yawY=y;advance(Step.YAW_RETURN);Drive(-.055f,0f) to null } ?: (Drive() to null)
            Step.YAW_RETURN -> if(now-began<280L) Drive(-.055f,0f) to null else { advance(Step.YAW_RETURN_SAMPLE);Drive() to null }
            Step.YAW_RETURN_SAMPLE -> {
                // The next axis needs a baseline from after the return stopped.
                // Reusing the yaw-displaced frame would corrupt the pitch mapping.
                if(phoneMoving) Drive() to null else freshAfter(began)?.let { baseline=it; advance(Step.PITCH_FORWARD); Drive() to null } ?: (Drive() to null)
            }
            Step.PITCH_FORWARD -> if(now-began<280L) Drive(0f,.055f) to null else { advance(Step.PITCH_SAMPLE);Drive() to null }
            Step.PITCH_SAMPLE -> if(phoneMoving) Drive() to null else moved()?.let { (x,y)->pitchX=x;pitchY=y;advance(Step.PITCH_RETURN);Drive(0f,-.055f) to null } ?: (Drive() to null)
            Step.PITCH_RETURN -> if(now-began<280L) Drive(0f,-.055f) to null else if(phoneMoving) Drive() to null else { advance(Step.DONE);Drive() to Result(yawX,yawY,pitchX,pitchY) }
            else -> Drive() to null
        }
    }
}
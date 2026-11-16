package com.milo.core

import kotlin.math.*

data class Drive(val yaw: Float = 0f, val pitch: Float = 0f) {
    fun safe(limit: Float = .35f) = Drive(clean(yaw, limit), clean(pitch, limit))
    companion object {
        private fun clean(v: Float, limit: Float) = if (v.isFinite()) v.coerceIn(-limit, limit) else 0f
    }
}
data class GimbalState(val connected: Boolean = false, val yaw: Float = 0f, val pitch: Float = 0f, val drive: Drive = Drive(), val session: Long = 0L)
interface GimbalController {
    val state: GimbalState
    fun connect()
    fun disconnect()
    fun center()
    fun drive(command: Drive)
    fun stop()
}

/** No Bluetooth or motor packets. All angles here describe the simulator only. */
class SimulatedGimbalController : GimbalController {
    override var state = GimbalState(); private set
    override fun connect() { state = state.copy(connected = true) }
    override fun disconnect() { state = state.copy(connected = false, drive = Drive()) }
    override fun center() { state = state.copy(yaw = 0f, pitch = 0f, drive = Drive()) }
    override fun drive(command: Drive) { state = state.copy(drive = if (state.connected) command.safe() else Drive()) }
    override fun stop() { state = state.copy(drive = Drive()) }
    fun tick(seconds: Float) {
        if (!seconds.isFinite() || seconds <= 0f) return
        val dt = seconds.coerceAtMost(.1f)
        state = state.copy(
            yaw = (state.yaw + state.drive.yaw * 60f * dt).coerceIn(-60f, 60f),
            pitch = (state.pitch + state.drive.pitch * 60f * dt).coerceIn(-35f, 35f))
    }
}

data class FaceTarget(val id: Int?, val x: Float, val y: Float, val size: Float, val timeMs: Long)

/** Preserve the same person through brief losses; never jump straight to a bystander. */
class FaceSelector {
    private var previous: FaceTarget? = null
    fun clear() { previous = null }
    fun select(faces: List<FaceTarget>, now: Long): FaceTarget? = select(faces,now,false)
    fun select(faces: List<FaceTarget>, now: Long, cameraMoving:Boolean): FaceTarget? {
        val valid = faces.filter { it.x.isFinite() && it.y.isFinite() && it.size.isFinite() }
        val old = previous
        val same = if (old?.id != null) valid.find { it.id == old.id } else null
        // ML Kit may renew an ID. Permit a large handoff only while the phone's gyro
        // confirms genuine camera movement. When it is stationary, a large jump is a
        // different face or detector error, never a target to chase.
        val handoffDistance=if(cameraMoving) .78f else .18f
        val near = old?.let { p -> valid.minByOrNull { hypot(it.x-p.x, it.y-p.y) }
            ?.takeIf { hypot(it.x-p.x, it.y-p.y) < handoffDistance } }
        val chosen = same ?: near ?: if (old == null || now-old.timeMs > 1500) valid.maxByOrNull { it.size } else null
        if (chosen != null) previous = chosen
        return chosen
    }
}

/** Continuous face-position joystick, with calibrated negative feedback. */
class TrackingController {
    private var x = 0f; private var y = 0f
    private var output = Drive()
    /** The last measured target is held briefly to prevent a blink or one dropped frame from stopping Milo. */
    private var held: FaceTarget? = null
    // A shared, smoothed gaze signal drives both the eyes and the motors.
    val gaze get() = Drive(x,y)
    private var yawDirection=1f; private var pitchDirection=1f
    private var cameraCalibrated=false
    val calibrated get() = cameraCalibrated
    private var restMarked=false
    val hasRestMarker get()=restMarked
    fun setRestMarker(face:FaceTarget) { require(face.x.isFinite()&&face.y.isFinite());restMarked=true;cameraCalibrated=false;reset() }
    fun restoreRestMarker(x:Float,y:Float) { if(x.isFinite()&&y.isFinite())restMarked=true }
    fun clearRestMarker(){restMarked=false;reset()}
    fun relativeToCenter(face:FaceTarget)=Drive(face.x,face.y)
    /** Learn only each physical axis direction. Cross-axis matrix inversion magnified detector noise. */
    fun setCameraResponse(yawX:Float,yawY:Float,pitchX:Float,pitchY:Float):Boolean {
        val valid=yawX.isFinite() && pitchY.isFinite() && abs(yawX)>.02f && abs(pitchY)>.02f
        // Calibration measures image displacement from a positive motor pulse.
        // Correcting that displacement must use the opposite sign on each axis.
        if(valid) { yawDirection=-sign(yawX); pitchDirection=-sign(pitchY); cameraCalibrated=true } else cameraCalibrated=false
        return valid
    }
    fun clearCalibration() { cameraCalibrated=false;reset() }
    fun reset() { x=0f;y=0f;output=Drive();held=null }
    fun update(face: FaceTarget?, now: Long, dt: Float, maxSpeed: Float): Drive {
        if(!restMarked||!calibrated){reset();return Drive()}
        val fresh=face?.takeIf { now-it.timeMs in 0..300 && it.x.isFinite() && it.y.isFinite() }
        if(fresh!=null)held=fresh
        // A real detection timestamp bounds dropout motion. Repeated predictions
        // cannot keep an old face alive by replacing its timestamp with "now".
        val target=fresh ?: held?.takeIf { now-it.timeMs in 0..300L }
        if (target == null) {
            // Do not continue a stale correction: a lost camera measurement must stop
            // the physical gimbal immediately rather than turn into a blind sweep.
            reset()
            return Drive()
        }
        val step = if (dt.isFinite()) dt.coerceIn(.001f, .1f) else .04f
        val alpha=1f-exp(-step/.06f)
        val relative=relativeToCenter(target)
        val targetX=relative.yaw.coerceIn(-1f,1f)
        val targetY=relative.pitch.coerceIn(-1f,1f)
        // On crossing center, stop following the old side immediately.
        x=if(x*targetX<=0f)targetX else x+alpha*(targetX-x)
        y=if(y*targetY<=0f)targetY else y+alpha*(targetY-y)
        val limit = if (maxSpeed.isFinite()) maxSpeed.coerceIn(0f,.35f) else 0f
        val age=now-target.timeMs
        val confidence=if(age<=150L)1f else ((300L-age)/150f).coerceIn(0f,1f)
        fun axis(error:Float,rawError:Float,old:Float,direction:Float):Float {
            // No minimum speed: slow continuously to a small neutral center zone.
            if(abs(rawError)<=.02f)return 0f
            val magnitude=((abs(error)-.02f)/.63f).coerceIn(0f,1f)
            val desired=direction*sign(error)*limit*magnitude*confidence
            if(desired==0f)return 0f
            val previous=if(old*desired<0f)0f else old
            return (previous+(desired-previous).coerceIn(-step*.8f,step*.8f)).coerceIn(-limit*confidence,limit*confidence)
        }
        output=Drive(axis(x,targetX,output.yaw,yawDirection),axis(y,targetY,output.pitch,pitchDirection))
        return output
    }
}

enum class Gesture { NOD, SHAKE, TILT_LEFT, TILT_RIGHT }
class GimbalArbiter {
    private var gesture: Gesture? = null
    private var start = 0L; private var duration = 800L
    private var handoverStart: Long? = null
    fun cancel() { gesture = null; handoverStart = null }
    fun begin(value: Gesture, now: Long, durationMs: Long = 800) {
        gesture = value; start = now; duration = durationMs.coerceIn(200,2500); handoverStart = null
    }
    fun resolve(tracking: Drive, now: Long, limit: Float): Drive {
        val current = gesture
        if (current == null) {
            val handover = handoverStart ?: return tracking.safe(limit)
            val blend = ((now-handover)/600f).coerceIn(0f,1f)
            if (blend==1f) handoverStart=null
            return Drive(tracking.yaw*blend,tracking.pitch*blend).safe(limit)
        }
        val t = (now-start).toFloat()/duration
        if (t !in 0f..1f) { gesture = null; handoverStart=now; return Drive() }
        val wave = sin(t*2f*PI.toFloat())*min(limit,.18f)
        return when(current) {
            Gesture.NOD -> Drive(0f,wave)
            Gesture.SHAKE -> Drive(wave,0f)
            Gesture.TILT_LEFT -> Drive(-wave,0f)
            Gesture.TILT_RIGHT -> Drive(wave,0f)
        }.safe(limit)
    }
}

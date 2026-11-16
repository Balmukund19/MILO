package com.milo.core

import kotlin.math.abs

/** Permission belongs to one connection, never to saved preferences. */
class MotionSession {
    var calibrated = false; private set
    var calibrating = false; private set
    fun reset() { calibrated = false; calibrating = false }
    fun beginCalibration() { reset(); calibrating = true }
    fun finishCalibration(success: Boolean) { calibrated = success; calibrating = false }
    fun allowsMovement(connected: Boolean) = connected && (calibrated || calibrating)
}

fun isSketchCommand(text: String): Boolean {
    val line = text.lowercase(java.util.Locale.ROOT).replace(Regex("[^a-z ]"), " ").replace(Regex("\\s+"), " ").trim()
    if(Regex("\\b(don t|do not|never|stop|cancel)\\b").containsMatchIn(line))return false
    return Regex("\\b(look|check|see|describe|review)\\b.*\\b(sketch|skech|sketched|drawing|drawings|drawn|draw|drew|drown|derowing|picture|painted|painting)\\b").containsMatchIn(line) ||
        Regex("\\b(take|click|snap) (a |the )?(photo|picture)\\b").containsMatchIn(line)
}

/** Sensor-confirmed positioning. All timestamps are monotonic milliseconds. */
class SketchSequence {
    enum class Phase { IDLE, DOWN, SETTLE, CAPTURE, WAIT_REPLY, SPEAK, RETURN, DONE, FAILED }
    var phase = Phase.IDLE; private set
    var targetPitch = 0f; private set
    var homePitch = 0f; private set
    var homeYaw = 0f; private set
    var targetYaw = 0f; private set
    var yawLimit = 67.5f; private set
    var moveOnly = false; private set
    private var views=emptyList<Float>()
    var photoIndex=0; private set
    val photoCount get()=if(views.isEmpty())1 else views.size
    var error = ""; private set
    private var began = 0L
    private var stableSince = 0L
    private var narration=emptyList<Drive>()
    private var narrationIndex=0
    private var narrationSince=0L
    val travelPitchLimit get()=maxOf(targetPitch,narration.maxOfOrNull{it.pitch}?:targetPitch)
    var requiresMovement=true;private set
    val active get() = phase !in setOf(Phase.IDLE, Phase.DONE, Phase.FAILED)
    fun start(pitch: Float, minPitch: Float, maxPitch: Float, now: Long, yaw:Float=0f): Boolean {
        if(active || !pitch.isFinite() || !minPitch.isFinite() || !maxPitch.isFinite() || minPitch>=maxPitch || pitch !in minPitch..maxPitch) return false
        if(!yaw.isFinite() || abs(yaw)>67.5f)return false
        homePitch = pitch;homeYaw=yaw;targetYaw=yaw;yawLimit=67.5f;moveOnly=false;views=emptyList();photoIndex=0
        targetPitch = (pitch + 70f).coerceIn(minPitch, maxPitch)
        error = ""; enter(Phase.DOWN, now)
        requiresMovement=true
        return true
    }
    fun startFront(now:Long):Boolean {
        if(active)return false
        requiresMovement=false;homePitch=0f;homeYaw=0f;targetPitch=0f;targetYaw=0f;yawLimit=67.5f;moveOnly=false;views=emptyList();photoIndex=0;error="";enter(Phase.SETTLE,now);return true
    }
    fun startAround(pitch:Float,yaw:Float,now:Long):Boolean {
        if(active||!pitch.isFinite()||pitch !in -37.5f..37.5f||!yaw.isFinite()||abs(yaw)>67.5f)return false
        homePitch=pitch;targetPitch=pitch;homeYaw=yaw
        views=listOf(yaw-90f,yaw+90f,yaw);photoIndex=0;targetYaw=views.first()
        yawLimit=views.maxOf{abs(it)};moveOnly=false;requiresMovement=true;error="";enter(Phase.DOWN,now);return true
    }
    fun startDirection(action:TableAction,pitch:Float,yaw:Float,now:Long):Boolean {
        if(active||!pitch.isFinite()||pitch !in -37.5f..37.5f||!yaw.isFinite()||abs(yaw)>67.5f)return false
        if(action !in setOf(TableAction.LEFT,TableAction.RIGHT,TableAction.UP,TableAction.DOWN))return false
        homePitch=pitch;homeYaw=yaw;targetPitch=pitch;targetYaw=yaw;yawLimit=67.5f
        when(action){
            TableAction.LEFT->targetYaw=(yaw-30f).coerceAtLeast(-67.5f)
            TableAction.RIGHT->targetYaw=(yaw+30f).coerceAtMost(67.5f)
            TableAction.UP->targetPitch=(pitch-30f).coerceAtLeast(-37.5f)
            TableAction.DOWN->targetPitch=(pitch+30f).coerceAtMost(37.5f)
            else->Unit
        }
        views=emptyList();photoIndex=0;moveOnly=true;requiresMovement=true;error="";enter(Phase.DOWN,now);return true
    }
    private fun enter(next: Phase, now: Long) { phase=next; began=now; stableSince=0L }
    fun cancel() { phase=Phase.IDLE; stableSince=0L;narration=emptyList() }
    fun startLook(goal:LookGoal,pitch:Float,yaw:Float,maxPitch:Float,now:Long):Boolean {
        if(active||!pitch.isFinite()||!yaw.isFinite()||!maxPitch.isFinite()||maxPitch !in 0f..80f||pitch !in -37.5f..maxPitch||yaw !in -67.5f..67.5f)return false
        homePitch=pitch;homeYaw=yaw;requiresMovement=true;moveOnly=false;views=emptyList();photoIndex=0;yawLimit=67.5f;error="";narration=emptyList()
        setLook(goal,maxPitch,now);return true
    }
    private fun setLook(goal:LookGoal,maxPitch:Float,now:Long){
        targetYaw=(homeYaw+goal.yaw).coerceIn(-67.5f,67.5f)
        targetPitch=(homePitch+goal.pitch).coerceIn(-37.5f,maxPitch)
        enter(Phase.DOWN,now)
    }
    fun lookAgain(goal:LookGoal,maxPitch:Float,now:Long):Boolean {
        if(phase!=Phase.WAIT_REPLY||!maxPitch.isFinite()||maxPitch !in 0f..80f)return false
        // Front-only captures have no saved sensor pose and cannot be upgraded to motion.
        if(!requiresMovement){
            if(goal.yaw!=0f||goal.pitch!=0f)return false
            photoIndex++;enter(Phase.SETTLE,now);return true
        }
        photoIndex++;setLook(goal,maxPitch,now);return true
    }
    fun narrateViews(points:List<Drive>,now:Long){
        narration=if(requiresMovement)points.filter{it.yaw.isFinite()&&it.pitch.isFinite()&&it.yaw in -67.5f..67.5f&&it.pitch in -37.5f..80f}.distinct()else emptyList()
        narrationIndex=0;narrationSince=now
    }
    fun fail(reason: String) { error=reason; phase=Phase.FAILED }
    fun photoReady(now: Long) {
        if(phase!=Phase.CAPTURE)return
        if(views.isNotEmpty()&&photoIndex<views.lastIndex){photoIndex++;targetYaw=views[photoIndex];enter(Phase.DOWN,now)}else enter(Phase.WAIT_REPLY,now)
    }
    fun replyReady(now: Long) { if(phase==Phase.WAIT_REPLY) enter(Phase.SPEAK,now) }
    fun failureReply(now:Long) {
        if(phase in setOf(Phase.CAPTURE,Phase.WAIT_REPLY,Phase.FAILED))enter(Phase.SPEAK,now)
    }
    fun speechFinished(now: Long) { if(phase==Phase.SPEAK) enter(if(requiresMovement)Phase.RETURN else Phase.DONE,now) }
    fun recover(now: Long) { if(active) enter(if(requiresMovement)Phase.RETURN else Phase.DONE,now) }
    fun update(pitch: Float, sensorFresh: Boolean, moving: Boolean, connected: Boolean, calibrated: Boolean, now: Long, yaw:Float=homeYaw): Drive {
        if(!active) return Drive()
        if(requiresMovement && (!connected || !calibrated || !sensorFresh || !pitch.isFinite() || !yaw.isFinite())) { fail("Movement stopped: connection, calibration, or angle sensor unavailable"); return Drive() }
        val timeout = when(phase) { Phase.DOWN,Phase.RETURN -> 20_000L; Phase.CAPTURE -> 10_000L; Phase.WAIT_REPLY -> 50_000L; Phase.SPEAK -> 60_000L; else -> 8_000L }
        if(now-began>timeout) { fail("Sketch sequence timed out during ${phase.name.lowercase()}"); return Drive() }
        if(!requiresMovement){if(phase==Phase.SETTLE&&now-began>=700L)enter(Phase.CAPTURE,now);return Drive()}
        if(phase==Phase.SPEAK&&narration.size>1){
            val target=narration[narrationIndex]
            if(abs(target.yaw-yaw)<2f&&abs(target.pitch-pitch)<2f){
                if(now-narrationSince>2200L){narrationIndex=(narrationIndex+1)%narration.size;narrationSince=now}
                return Drive()
            }
            return Drive(((target.yaw-yaw)*.006f).coerceIn(-.045f,.045f),((target.pitch-pitch)*.006f).coerceIn(-.035f,.035f))
        }
        if(phase==Phase.DOWN || phase==Phase.RETURN) {
            val delta=(if(phase==Phase.DOWN)targetPitch else homePitch)-pitch
            val yawDelta=(if(phase==Phase.DOWN)targetYaw else homeYaw)-yaw
            if(abs(delta)<=1f && abs(yawDelta)<=1f) {
                if(moving) stableSince=0L else if(stableSince==0L) stableSince=now
                if(stableSince>0L && now-stableSince>=400L) enter(if(phase==Phase.DOWN&&!moveOnly)Phase.SETTLE else Phase.DONE,now)
                return Drive()
            }
            stableSince=0L
            return Drive(if(abs(yawDelta)<=1f)0f else (yawDelta*.012f).coerceIn(-.16f,.16f),fastTravelPitch(delta))
        }
        if(phase==Phase.SETTLE) {
            if(abs(pitch-targetPitch)>2f || abs(yaw-targetYaw)>2f) { enter(Phase.DOWN,now); return Drive() }
            if(moving) stableSince=0L else if(stableSince==0L) stableSince=now
            if(stableSince>0L && now-stableSince>=700L) enter(Phase.CAPTURE,now)
        }
        return Drive()
    }
}

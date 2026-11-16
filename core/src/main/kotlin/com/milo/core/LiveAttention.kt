package com.milo.core

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sign

/** Natural idle owns the head briefly, then gives it back to the face joystick. */
class LiveAttention(private val idleAfterMs:Long=12_000L) {
    enum class Phase { ATTENTIVE, DRIFT, RETURN, SLEEP, FAILED }
    var phase=Phase.ATTENTIVE;private set
    var anchorYaw=0f;private set
    var anchorPitch=0f;private set
    var targetYaw=0f;private set
    var targetPitch=0f;private set
    var anchorReady=false;private set
    var wantsSleep=false;private set
    val active get()=phase==Phase.DRIFT||phase==Phase.RETURN
    val attentive get()=phase==Phase.ATTENTIVE
    private var attentiveUntil=0L
    private var lastSeen=0L
    private var anchorFrame=-1L
    private var began=0L
    private var stableSince=0L
    private var index=0
    private var cycles=0
    private var route=emptyList<Drive>()
    private var interrupted=false
    fun noteActivity(now:Long){attentiveUntil=now+idleAfterMs;wantsSleep=false}
    fun cancel(now:Long=0L){phase=Phase.ATTENTIVE;anchorReady=false;anchorFrame=-1;lastSeen=0;cycles=0;route=emptyList();noteActivity(now)}
    fun pause(now:Long){phase=Phase.ATTENTIVE;route=emptyList();noteActivity(now)}
    fun wake(now:Long){noteActivity(now);if(active){interrupted=true;phase=Phase.RETURN;began=now;stableSince=0L}}
    fun sleepStarted(){phase=Phase.SLEEP;wantsSleep=false}
    fun sleepFinished(now:Long){phase=Phase.ATTENTIVE;noteActivity(now)}
    fun sleepLimit(configuredLimit:Float)=minOf(configuredLimit,anchorPitch+58f,80f)
    fun faceRecentlySeen(now:Long)=now-lastSeen in 0..450L
    private fun bounded(offset:Drive):Drive {
        val length=hypot(offset.yaw,offset.pitch)
        val scale=if(length>58f)58f/length else 1f
        return Drive((anchorYaw+offset.yaw*scale).coerceIn(-67.5f,67.5f),(anchorPitch+offset.pitch*scale).coerceIn(-37.5f,37.5f))
    }
    private fun setTarget(){val pose=bounded(route[index]);targetYaw=pose.yaw;targetPitch=pose.pitch;stableSince=0L}
    fun update(yaw:Float,pitch:Float,faceTime:Long?,error:Drive,moving:Boolean,eligible:Boolean,fresh:Boolean,connected:Boolean,calibrated:Boolean,now:Long):Drive {
        if(!fresh||!connected||!calibrated||!yaw.isFinite()||!pitch.isFinite()){
            if(active||phase==Phase.SLEEP)phase=Phase.FAILED else anchorReady=false
            return Drive()
        }
        if((active||phase==Phase.SLEEP)&&anchorReady&&hypot(yaw-anchorYaw,pitch-anchorPitch)>60f){phase=Phase.FAILED;return Drive()}
        val visible=faceTime!=null&&now-faceTime in 0..300L&&error.yaw.isFinite()&&error.pitch.isFinite()
        if(visible)lastSeen=faceTime!!
        if(phase==Phase.SLEEP||phase==Phase.FAILED)return Drive()
        if(phase==Phase.ATTENTIVE){
            if(visible&&abs(error.yaw)<.12f&&abs(error.pitch)<.12f&&!moving&&faceTime!!>anchorFrame){
                if(!anchorReady)attentiveUntil=now+idleAfterMs
                anchorYaw=yaw;anchorPitch=pitch;anchorFrame=faceTime!!;anchorReady=true
            }
            if(!eligible||!anchorReady||!visible||moving||abs(error.yaw)>.03f||abs(error.pitch)>.03f||now<attentiveUntil||wantsSleep)return Drive()
            route=when(cycles%3){
                0->listOf(Drive(-18f,0f),Drive(18f,0f))
                1->listOf(Drive(16f,-10f),Drive(-16f,-8f),Drive(12f,7f))
                else->listOf(Drive(-22f,0f),Drive(20f,-6f))
            }
            phase=Phase.DRIFT;began=now;index=0;interrupted=false;setTarget()
        }
        if(phase==Phase.DRIFT&&(now-lastSeen>450L||abs(error.yaw)>.68f||abs(error.pitch)>.68f||!eligible)){
            phase=Phase.RETURN;began=now;stableSince=0L
            interrupted=true
        }
        if(now-began>if(phase==Phase.DRIFT)60_000L else 20_000L){phase=Phase.FAILED;return Drive()}
        val returning=phase==Phase.RETURN
        val dy=(if(returning)anchorYaw else targetYaw)-yaw
        val dp=(if(returning)anchorPitch else targetPitch)-pitch
        if(abs(dy)<=1f&&abs(dp)<=1f){
            if(moving)stableSince=0L else if(stableSince==0L)stableSince=now
            val pause=if(returning)250L else 850L+index*250L
            if(stableSince>0L&&now-stableSince>=pause){
                if(returning){phase=Phase.ATTENTIVE;if(!interrupted)cycles++;attentiveUntil=maxOf(attentiveUntil,now+idleAfterMs/2);wantsSleep=!interrupted&&eligible&&cycles%2==0;interrupted=false}
                else if(++index>=route.size){phase=Phase.RETURN;began=now;stableSince=0L}
                else setTarget()
            }
            return Drive()
        }
        stableSince=0L
        fun slow(delta:Float,rate:Float)=if(abs(delta)<=1f)0f else sign(delta)*minOf(rate,(abs(delta)-1f)/.4f)/280f
        return Drive(slow(dy,if(returning)45f else 5f),if(returning)fastTravelPitch(dp)else slow(dp,4f))
    }
}

/** Recognized words wake Milo; loudness or a filler-only result does not. */
fun meaningfulSpeech(text:String):Boolean {
    val tokens=Regex("[\\p{L}\\p{N}]+").findAll(text.lowercase(java.util.Locale.ROOT)).map{it.value}.toList()
    return tokens.any{it !in setOf("um","uh","hmm","hm","mm","mmm","erm","er","ah")}
}

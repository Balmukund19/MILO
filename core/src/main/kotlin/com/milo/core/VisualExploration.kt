package com.milo.core

/** Desired bearings relative to the pose at which this request started. Positive pitch is down. */
data class LookGoal(val yaw:Float=0f,val pitch:Float=0f,val rear:Boolean=false) {
    init {require(yaw.isFinite()&&pitch.isFinite()&&yaw in -90f..90f&&pitch in -80f..80f)}
}

/** A model may inspect and revise a view, but cannot create an unbounded capture loop. */
class VisualExploration {
    private val requested=mutableListOf<LookGoal>()
    private val captured=mutableListOf<LookGoal>()
    val views get()=captured.toList()
    val remaining get()=3-requested.size
    var current=LookGoal();private set
    fun reset(){requested.clear();captured.clear();current=LookGoal()}
    fun request(goal:LookGoal):Boolean {
        if(remaining<=0||requested.any{it.rear==goal.rear&&kotlin.math.abs(it.yaw-goal.yaw)<5f&&kotlin.math.abs(it.pitch-goal.pitch)<5f})return false
        requested+=goal;current=goal;return true
    }
    fun captured(actual:LookGoal){captured+=actual}
    fun searchCandidates(words:String):List<LookGoal> {
        val first=ObservationIntent.plan(words)?.look?:LookGoal()
        return when{
            first.rear->listOf(LookGoal(-30f,0f,true),LookGoal(30f,0f,true))
            first.pitch>=50f->listOf(LookGoal(first.yaw,70f),LookGoal(-35f,70f),LookGoal(35f,70f))
            first.yaw<0f->listOf(LookGoal(-60f,first.pitch),LookGoal(-35f,35f))
            first.yaw>0f->listOf(LookGoal(60f,first.pitch),LookGoal(35f,35f))
            else->listOf(LookGoal(-35f,first.pitch),LookGoal(35f,first.pitch))
        }
    }
    fun context()=views.mapIndexed{index,v->"View ${index+1}: yaw ${v.yaw} degrees (negative left, positive right), tilt ${v.pitch} degrees (positive down), ${if(v.rear)"rear" else "front"} camera."}.joinToString("\n")+
        "\nAdditional views allowed: $remaining. All bearings share the original request pose; they are not incremental turns."
}

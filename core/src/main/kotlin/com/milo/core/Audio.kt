package com.milo.core

import kotlin.math.*

data class VadEvent(val speechStarted:Boolean=false,val utterance:FloatArray?=null)
/** 20 ms / 16 kHz frames. Bounded energy VAD, with pre-roll and a 600 ms endpoint. */
class EnergyVad {
    private val pre=ArrayDeque<FloatArray>()
    private val segment=mutableListOf<FloatArray>()
    private var voiced=0; private var quiet=0; private var speaking=false
    private var noise=.003f
    fun reset() { pre.clear(); segment.clear(); voiced=0; quiet=0; speaking=false }
    fun accept(frame:FloatArray):VadEvent {
        require(frame.size==320)
        val energy=sqrt(frame.sumOf { (it*it).toDouble() }/frame.size).toFloat()
        val hasVoice=energy>max(.012f,noise*3f)
        if(!hasVoice && !speaking) noise=.98f*noise+.02f*energy
        if(!speaking) {
            pre.addLast(frame.copyOf()); if(pre.size>10) pre.removeFirst()
            voiced=if(hasVoice) voiced+1 else 0
            if(voiced<6) return VadEvent()
            speaking=true; segment.addAll(pre); pre.clear(); quiet=0
            return VadEvent(speechStarted=true)
        }
        segment.add(frame.copyOf()); quiet=if(hasVoice) 0 else quiet+1
        if(quiet<30 && segment.size<750) return VadEvent()
        val result=FloatArray(segment.size*320)
        segment.forEachIndexed { index, samples -> samples.copyInto(result,index*320) }
        reset(); return VadEvent(utterance=result)
    }
}

object AudioLipSyncEngine {
    fun envelope(samples:FloatArray, sampleRate:Int):FloatArray {
        require(sampleRate>0)
        val window=max(1,sampleRate/50)
        var current=0f
        return FloatArray((samples.size+window-1)/window) { frame ->
            val from=frame*window; val to=min(samples.size,from+window)
            var sum=0.0
            for(i in from until to) { val s=if(samples[i].isFinite()) samples[i] else 0f; sum+=s*s }
            val rms=sqrt(sum/max(1,to-from)).toFloat()
            val target=((rms-.006f)/.12f).coerceIn(0f,.9f)
            current+=(target-current)*(if(target>current) .7f else .25f)
            if(current<.008f) current=0f
            current
        }
    }
}

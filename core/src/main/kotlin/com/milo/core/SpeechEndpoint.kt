package com.milo.core

/** 512 samples at 16 kHz per frame. Energy alone never authorizes transcription. */
class SpeechEndpoint {
    private var voiceFrames=0
    private var silenceFrames=0
    private var frames=0
    var speaking=false; private set
    fun accept(probability:Float):Boolean {
        frames++
        val voiced=probability.isFinite() && probability >= if(speaking) .35f else .55f
        if(voiced) { voiceFrames++;silenceFrames=0;if(voiceFrames>=4)speaking=true }
        else { silenceFrames++;if(!speaking)voiceFrames=0 }
        return (speaking && silenceFrames>=38) || frames>=938
    }
}

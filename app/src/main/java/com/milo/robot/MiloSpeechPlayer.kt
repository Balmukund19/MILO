package com.milo.robot

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** One sentence at a time keeps voice prosody, facial mood and playback aligned. */
internal class MiloSpeechPlayer(
    private val context:Context,
    private val animation:SpeechAnimation,
    private val onMessage:(String)->Unit,
    private val onEmotion:(SpeechBeat)->Unit,
    private val onFinished:()->Unit
) {
    private val handler=Handler(Looper.getMainLooper())
    private var engine:TextToSpeech?=null
    private var ready=false
    private var closed=false
    private var sequence=0L
    private var current:String?=null
    private val queue=ArrayDeque<SpeechBeat>()
    private var audioReported=false
    var lastSucceeded=false;private set
    var onStarted:(()->Unit)?=null
    var onWord:((String)->Unit)?=null
    private var cues=SpokenAffirmations("")
    private var cueRate=1f
    val active get()=current!=null || queue.isNotEmpty()

    fun speak(beats:List<SpeechBeat>) {
        stop()
        lastSucceeded=false
        queue.addAll(beats.filter{it.text.isNotBlank()})
        if(queue.isEmpty())return
        if(engine==null) {
            onMessage("TTS: starting Android voice")
            engine=TextToSpeech(context){result->handler.post {
                if(closed)return@post
                val tts=engine ?: return@post
                if(result!=TextToSpeech.SUCCESS){fail("TTS failed to start ($result)");return@post}
                val language=tts.setLanguage(Locale.US)
                if(language==TextToSpeech.LANG_MISSING_DATA||language==TextToSpeech.LANG_NOT_SUPPORTED){fail("English voice data unavailable");return@post}
                tts.setOnUtteranceProgressListener(listener)
                ready=true;onMessage("TTS: ready");next()
            }}
        } else if(ready)next()
    }

    fun stop() {
        sequence++;current=null;queue.clear()
        engine?.stop();animation.stop()
    }

    fun close(){closed=true;stop();engine?.shutdown();engine=null}

    private fun next() {
        if(closed||!ready)return
        if(queue.isEmpty()){current=null;lastSucceeded=true;onFinished();return}
        val beat=queue.removeFirst()
        val id="milo-${++sequence}"
        current=id;audioReported=false
        cues=SpokenAffirmations(beat.text);cueRate=beat.emotion.rate
        animation.prepare(id,beat.text,beat.emotion.rate)
        onEmotion(beat)
        engine?.setSpeechRate(beat.emotion.rate);engine?.setPitch(beat.emotion.pitch)
        val result=engine?.speak(beat.text,TextToSpeech.QUEUE_FLUSH,null,id)
        if(result!=TextToSpeech.SUCCESS)fail("TTS failed to queue speech")
    }

    private fun fail(message:String){stop();lastSucceeded=false;onMessage(message);onFinished()}

    private val listener=object:UtteranceProgressListener() {
        override fun onBeginSynthesis(id:String,hz:Int,format:Int,channels:Int){animation.beginAudio(id,hz,format,channels)}
        override fun onAudioAvailable(id:String,audio:ByteArray){
            animation.audio(id,audio)
            handler.post{if(id==current&&!audioReported){audioReported=true;onMessage("TTS: audio-driven mouth")}}
        }
        override fun onStart(id:String){
            val now=SystemClock.uptimeMillis()
            handler.post{if(id==current){animation.start(id,now);onMessage("TTS: speaking");onStarted?.invoke()
                cues.cues.forEachIndexed{i,c->handler.postDelayed({if(id==current)cues.fallback(i)?.let{onWord?.invoke(it)}},(c.precedingWords*375f/cueRate).toLong())}
            }}
        }
        override fun onRangeStart(id:String,start:Int,end:Int,frame:Int){animation.range(id,start,end,frame,SystemClock.uptimeMillis());handler.post{if(id==current)cues.range(start,end).forEach{onWord?.invoke(it)}}}
        override fun onDone(id:String){handler.post {
            if(id!=current)return@post
            cues.cues.indices.forEach{i->cues.fallback(i)?.let{onWord?.invoke(it)}}
            animation.stop(id);current=null;onMessage("TTS: finished")
            val token=sequence
            handler.postDelayed({if(token==sequence)next()},110)
        }}
        override fun onStop(id:String,interrupted:Boolean){animation.stop(id)}
        @Deprecated("Deprecated in Java") override fun onError(id:String){onError(id,-1)}
        override fun onError(id:String,errorCode:Int){handler.post{if(id==current)fail("TTS error $errorCode")}}
    }
}

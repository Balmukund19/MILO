package com.milo.robot

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Restores the system recognizer and free-form request used in the 0.3.8 backup. */
class AndroidSpeechInput(private val context:Context) {
    private var recognizer:SpeechRecognizer?=null
    private var epoch=0
    fun stop(){epoch++;recognizer?.cancel()}
    fun close(){stop();recognizer?.destroy();recognizer=null}
    fun start(status:(String)->Unit, words:(String)->Unit, failure:(String)->Unit, activity:(Float,Boolean)->Unit,
              partial:((String)->Boolean)?=null) {
        // Keep the recognition service warm between turns and timeout sessions.
        epoch++
        val token=epoch
        if(!SpeechRecognizer.isRecognitionAvailable(context)){failure("Android speech recognition unavailable");return}
        var finished=false
        var speaking=false
        fun current()=token==epoch&&!finished
        try {
            recognizer=(recognizer?:SpeechRecognizer.createSpeechRecognizer(context)).apply {
                setRecognitionListener(object:RecognitionListener {
                    override fun onReadyForSpeech(params:Bundle?){if(current())status("Call: listening")}
                    override fun onBeginningOfSpeech(){if(current()){speaking=true;activity(0f,true)}}
                    override fun onRmsChanged(rms:Float){if(current())activity(rms,speaking)}
                    override fun onBufferReceived(buffer:ByteArray?){}
                    override fun onEndOfSpeech(){if(current())status("Recognizing speech...")}
                    override fun onError(error:Int){if(current()){finished=true;failure("ASR error $error")}}
                    override fun onResults(results:Bundle?){
                        if(!current())return
                        finished=true
                        val text=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if(text.isNullOrBlank())failure("ASR: no words heard")else words(text)
                    }
                    override fun onPartialResults(results:Bundle?){
                        if(!current())return
                        val text=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?:return
                        if(partial?.invoke(text)==true)finished=true
                    }
                    override fun onEvent(type:Int,params:Bundle?){}
                })
                val request=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                if(partial!=null)request.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
                startListening(request)
            }
        }catch(error:Exception){if(current()){finished=true;failure(error.message?:"Android speech recognition unavailable")}}
    }
}

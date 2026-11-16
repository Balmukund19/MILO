package com.milo.robot

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

/** Generate four short local voice clips once, then reuse them without a network call. */
internal class ThinkingSounds(context:Context,private val animation:SpeechAnimation) {
 private val handler=Handler(Looper.getMainLooper())
 private val phrases=listOf("Hmm.","Oh.","Wait.","I think.")
 private val files=phrases.indices.map{File(context.cacheDir,"milo-thinking-v1-$it.wav")}
 private val pending=phrases.indices.map{File(context.cacheDir,"milo-thinking-v1-$it.tmp.wav")}
 private var engine:TextToSpeech?=null
 private var player:MediaPlayer?=null
 private var epoch=0
 private var index=0
 private var closed=false
 private var speakingId=""
 private var finishing=false
 private var afterClip:(()->Unit)?=null
 init {
  if(files.any{it.length()<44})engine=TextToSpeech(context){result->handler.post{
   val voice=engine?:return@post
   if(closed||result!=TextToSpeech.SUCCESS)return@post
   voice.setLanguage(Locale.US);voice.setPitch(1.08f);voice.setSpeechRate(.84f)
   voice.voices?.firstOrNull{it.locale.language=="en"&&!it.isNetworkConnectionRequired}?.let{voice.voice=it}
   voice.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
    override fun onStart(id:String){}
    override fun onDone(id:String){handler.post{val i=id.removePrefix("thinking-cache-").toIntOrNull()?:return@post;if(!closed&&pending.getOrNull(i)?.length()?.let{it>44}==true)pending[i].renameTo(files[i])}}
    @Deprecated("Deprecated in Java") override fun onError(id:String){}
   })
   phrases.forEachIndexed{i,phrase->if(files[i].length()<44)voice.synthesizeToFile(phrase,Bundle(),pending[i],"thinking-cache-$i")}
  }}
 }
 fun start(){
  stop();val token=epoch
  handler.postDelayed({if(!closed&&!finishing&&token==epoch)play(token)},700)
  handler.postDelayed({if(!closed&&!finishing&&token==epoch&&player==null)play(token)},5500)
 }
 private fun play(token:Int){
  val i=index++%phrases.size;val file=files[i]
  if(file.length()<44)return
  runCatching {
   val sound=MediaPlayer();player=sound;speakingId="thinking-$token-$i"
   sound.setDataSource(file.absolutePath)
   sound.setOnPreparedListener{if(token!=epoch||closed){sound.release();return@setOnPreparedListener};animation.prepare(speakingId,phrases[i],.84f);animation.start(speakingId,android.os.SystemClock.uptimeMillis());sound.start()}
   sound.setOnCompletionListener{complete(it,token)}
   sound.setOnErrorListener{p,_,_->complete(p,token);true}
   sound.prepareAsync()
  }.onFailure{player?.let{complete(it,token)}}
 }
 private fun complete(sound:MediaPlayer,token:Int){
  if(token!=epoch||player!==sound)return
  animation.stop(speakingId);player=null;sound.release()
  val next=afterClip;afterClip=null;next?.invoke()
 }
 /** Cancel future fillers, but let an initiated clip complete before the reply. */
 fun finish(then:()->Unit){
  finishing=true
  if(player==null){afterClip=null;then()}else{
   afterClip=then;val token=epoch;val sound=player!!
   // These fillers last about a second. A missing platform callback must not swallow the reply.
   handler.postDelayed({if(token==epoch&&player===sound){runCatching{sound.stop()};complete(sound,token)}},6000)
  }
 }
 fun stop(){epoch++;afterClip=null;finishing=false;player?.let{runCatching{it.stop()};it.release()};player=null;animation.stop(speakingId)}
 fun close(){closed=true;stop();engine?.shutdown();engine=null}
}

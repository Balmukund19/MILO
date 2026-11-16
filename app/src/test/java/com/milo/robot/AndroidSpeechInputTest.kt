package com.milo.robot

import android.content.Intent
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.os.Bundle
import android.os.Looper
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSpeechRecognizer

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class AndroidSpeechInputTest {
 @Test fun completeUtterancesReuseTheWarmRecognizerAcrossSessions(){
  val context=RuntimeEnvironment.getApplication()
  shadowOf(context.packageManager).addResolveInfoForIntent(Intent(RecognitionService.SERVICE_INTERFACE),ResolveInfo().apply{serviceInfo=ServiceInfo().apply{packageName="test.recognizer";name="Recognizer"}})
  val mic=AndroidSpeechInput(context);val heard=mutableListOf<String>()
  fun start(){mic.start({}, {heard+=it}, {error(it)}, {_,_->});shadowOf(Looper.getMainLooper()).idle()}
  fun result(text:String){shadowOf(ShadowSpeechRecognizer.getLatestSpeechRecognizer()).triggerOnResults(Bundle().apply{putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION,arrayListOf(text))})}
  start();val first=ShadowSpeechRecognizer.getLatestSpeechRecognizer()
  result("Milo can you hear me")
  start();assertSame(first,ShadowSpeechRecognizer.getLatestSpeechRecognizer())
  result("look at my laptop on the right")
  assertEquals(listOf("Milo can you hear me","look at my laptop on the right"),heard)
  mic.close()
 }
}

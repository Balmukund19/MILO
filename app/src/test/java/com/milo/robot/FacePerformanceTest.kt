package com.milo.robot

import org.junit.Assert.*
import org.junit.Test

class FacePerformanceTest {
    @Test fun sentenceTagsSelectAllDesignEmotionsWithoutBeingSpoken() {
        val beats=SpeechScript.parse("What is there? <curious> Wait. <suspense> A bunny! <amazed> Time to rest. <sleepy-idle>")
        assertEquals(listOf(FaceEmotion.CURIOUS,FaceEmotion.SUSPENSE,FaceEmotion.AMAZED,FaceEmotion.SLEEPY),beats.map{it.emotion})
        assertTrue(beats.none{it.text.contains('<')||it.text.contains('>')})
        assertEquals("What is there?",beats.first().text)
        FaceEmotion.entries.forEach { assertEquals(it,SpeechScript.parse("Hello. <${it.key}>").single().emotion) }
    }
    @Test fun legacyFinalTagAndUntaggedSpeechRemainSupported() {
        assertTrue(SpeechScript.parse("Hello. Welcome back! <happy>").all{it.emotion==FaceEmotion.HAPPY})
        assertEquals(FaceEmotion.NEUTRAL,SpeechScript.parse("Hello [wave].").single().emotion)
    }
    @Test fun pcmTracksPlaybackAndClosesAtSilence() {
        val a=SpeechAnimation()
        a.prepare("one","Hello Milo.",.86f);a.beginAudio("one",1000,2,1)
        val loud=ByteArray(40){if(it%2==0)0 else 32}
        a.audio("one",loud+ByteArray(40)+loud)
        assertEquals(0f,a.pose(500).open,0f) // Synthesis alone must not move the face.
        a.start("one",1000)
        assertTrue(a.pose(1000).open>.9f)
        assertEquals(0f,a.pose(1020).open,0f)
        assertTrue(a.pose(1040).open>.9f)
        assertEquals(0f,a.pose(2000).open,0f)
        a.stop();assertEquals(MouthPose(),a.pose(1040))
    }
    @Test fun splitPcmSamplesAndWordClockAreHandled() {
        val a=SpeechAnimation()
        a.prepare("one","Hello Milo.",.86f);a.beginAudio("one",1000,2,1)
        val bytes=ByteArray(40){if(it%2==0)0 else 32}
        a.audio("one",bytes.copyOfRange(0,3));a.audio("one",bytes.copyOfRange(3,40)+ByteArray(40))
        a.start("one",1000)
        a.range("one",6,11,20,2000)
        assertEquals(0f,a.pose(2000).open,0f)
        a.range("one",0,5,0,2010)
        assertTrue(a.pose(2010).open>.9f)
    }
    @Test fun callbacksFromStoppedSpeechCannotAnimateNewSpeech() {
        val a=SpeechAnimation()
        a.prepare("old","Hello",.86f);a.start("old",0);a.stop()
        a.prepare("new","Hello",.86f);a.start("new",1000)
        a.stop("old");a.beginAudio("old",1000,2,1);a.audio("old",ByteArray(4000))
        assertTrue(a.isSpeaking());assertTrue(a.pose(1050).open>0f)
        a.stop("new");assertEquals(0f,a.pose(1050).open,0f)
    }
    @Test fun fallbackHasClosuresAndEndsInsteadOfHoldingOpen() {
        val a=SpeechAnimation();a.prepare("one","Hi, Milo!",.86f);a.start("one",0)
        val openings=(0L..1500L step 20).map{a.pose(it).open}
        assertTrue(openings.any{it>.4f});assertTrue(openings.any{it==0f})
        assertEquals(0f,a.pose(2000).open,0f)
    }
}

package com.milo.core
import org.junit.Assert.*
import org.junit.Test
class AudioTest {
    @Test fun noiseSpikeDoesNotStartButSustainedSpeechEndsAfterSilence() {
        val vad=EnergyVad(); val silence=FloatArray(320); val voice=FloatArray(320){.1f}
        repeat(50){assertNull(vad.accept(silence).utterance)}
        assertFalse(vad.accept(voice).speechStarted); vad.accept(silence)
        repeat(5){assertFalse(vad.accept(voice).speechStarted)}
        assertTrue(vad.accept(voice).speechStarted)
        repeat(29){assertNull(vad.accept(silence).utterance)}
        assertNotNull(vad.accept(silence).utterance)
    }
    @Test fun continuousNoiseCannotCreateAnUnboundedBuffer() {
        val vad=EnergyVad(); var ended=false
        repeat(760) { if(vad.accept(FloatArray(320){.1f}).utterance!=null) ended=true }
        assertTrue(ended)
    }
    @Test fun lipEnvelopeUsesPcmWithBoundedJawAndSilenceRelease() {
        assertTrue(AudioLipSyncEngine.envelope(FloatArray(1000),16000).all { it==0f })
        val pcm=FloatArray(16000){if(it<8000) 1f else 0f}
        val envelope=AudioLipSyncEngine.envelope(pcm,16000)
        assertTrue(envelope.all{it in 0f..1f}); assertTrue(envelope[20]>.8f)
        assertTrue(envelope.last()<.01f)
    }
}

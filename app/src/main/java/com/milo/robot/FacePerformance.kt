package com.milo.robot

import kotlin.math.*

enum class FaceEmotion(val key: String, val label: String, val rate: Float, val pitch: Float) {
    NEUTRAL("neutral", "Neutral", .86f, 1.04f), HAPPY("happy", "Happy", .91f, 1.10f),
    EXCITED("excited", "Excited", .97f, 1.15f), CURIOUS("curious", "Curious", .85f, 1.10f),
    THINKING("thinking", "Thinking", .80f, 1.02f), SAD("sad", "Sad", .77f, .97f),
    SURPRISED("surprised", "Surprised", .91f, 1.14f), AMAZED("amazed", "Amazed", .83f, 1.12f),
    CALM("calm", "Calm", .79f, 1.02f), CONFUSED("confused", "Confused", .82f, 1.06f),
    GIGGLING("giggling", "Giggling", .94f, 1.14f), SUSPENSE("suspense", "Suspense", .74f, .99f),
    SLEEPY("sleepy-idle", "Sleepy", .72f, .98f), WINK("wink", "Wink", .88f, 1.08f),
    DROWSY("drowsy","Drowsy",.76f,1.02f), DOZING("dozing","Dozing",.72f,.98f),
    WAKING("waking-looking-around","Waking",.9f,1.1f), CALM_NEW("calm-new","Soft calm",.79f,1.02f),
    THINK_UP("thinking-up","Thinking up",.84f,1.08f), THINK_LEFT("thinking-up-left","Thinking left",.84f,1.08f),
    THINK_RIGHT("thinking-up-right-squint","Thinking right",.84f,1.08f),
    THINK_BROWS("thinking-up-brows-up","Thinking brows",.84f,1.08f),
    THINK_RIGHT_BROWS("thinking-up-right-brows-up","Thinking right brows",.84f,1.08f),
    THINK_SIDE("thinking-side-glance","Thinking sideways",.84f,1.08f);
    companion object {
        fun from(value: String) = entries.firstOrNull { it.key.equals(value, true) || it.label.equals(value, true) } ?: NEUTRAL
    }
}

data class SpeechBeat(val text: String, val emotion: FaceEmotion)

object SpeechScript {
    private val tags = Regex("<\\s*(${FaceEmotion.entries.joinToString("|") { it.key }})\\s*>", RegexOption.IGNORE_CASE)
    /** Tags follow the sentence they colour; a single final tag also works. */
    fun parse(reply: String): List<SpeechBeat> {
        val beats = mutableListOf<SpeechBeat>()
        var cursor = 0
        var lastEmotion = FaceEmotion.NEUTRAL
        tags.findAll(reply).forEach { match ->
            lastEmotion = FaceEmotion.from(match.groupValues[1])
            beats += plain(reply.substring(cursor, match.range.first), lastEmotion)
            cursor = match.range.last + 1
        }
        beats += plain(reply.substring(cursor), lastEmotion)
        return beats
    }
    fun plain(text: String, emotion: FaceEmotion): List<SpeechBeat> =
        SpeechText.forTts(text).split(Regex("(?<=[.!?])\\s+"))
            .filter { it.isNotBlank() }.map { SpeechBeat(it, emotion) }
}

data class MouthPose(val open: Float = 0f, val round: Float = 0f, val emphasis: Float = 0f)

/** PCM envelope follows playback time, re-anchored by word callbacks. No raw audio is retained.
 * Engines without PCM use a bounded syllabic fallback with closures and punctuation pauses.
 * Android may deliver callbacks on binder threads, so all entry points are synchronized. */
class SpeechAnimation {
    private var id = ""
    private var text = ""
    private var rate = .86f
    private var playing = false
    private var started = 0L
    private var sampleRate = 0
    private var format = 2
    private var channels = 1
    private var sampleCount = 0
    private var squareSum = 0.0
    private var carry = byteArrayOf()
    private val levels = ArrayList<Float>()
    private var word = ""
    private var wordAt = 0L
    private var rangeReceived = false
    @Synchronized fun prepare(utterance: String, value: String, speed: Float) {
        id=utterance; text=value; rate=speed; playing=false; sampleRate=0; sampleCount=0
        squareSum=0.0; carry=byteArrayOf(); levels.clear(); word=""; rangeReceived=false
    }
    @Synchronized fun beginAudio(utterance: String, hz: Int, encoding: Int, channelCount: Int) {
        if (utterance != id) return
        sampleRate=hz.coerceAtLeast(1); format=encoding; channels=channelCount.coerceAtLeast(1)
    }
    @Synchronized fun audio(utterance: String, bytes: ByteArray) {
        if (utterance != id || sampleRate == 0 || format !in listOf(2,3,4)) return
        val width=when(format) { 3->1; 4->4; else->2 }
        val input=carry+bytes
        val end=input.size-input.size%width
        val windowSamples=(sampleRate*channels/50).coerceAtLeast(1)
        for(i in 0 until end step width) {
            val value=when(format) {
                3->((input[i].toInt() and 255)-128)/128.0
                4->Float.fromBits((input[i].toInt() and 255) or ((input[i+1].toInt() and 255) shl 8) or
                    ((input[i+2].toInt() and 255) shl 16) or (input[i+3].toInt() shl 24)).toDouble()
                else->(((input[i].toInt() and 255) or (input[i+1].toInt() shl 8)).toShort()/32768.0)
            }.let { if(it.isFinite()) it.coerceIn(-1.0,1.0) else 0.0 }
            squareSum+=value*value; sampleCount++
            if(sampleCount>=windowSamples) {
                if(levels.size<9000) levels.add(((sqrt(squareSum/sampleCount)-.008)*5.5).coerceIn(0.0,1.0).toFloat())
                sampleCount=0; squareSum=0.0
            }
        }
        carry=input.copyOfRange(end,input.size)
    }
    @Synchronized fun start(utterance: String, now: Long) {
        if(utterance!=id)return
        playing=true; started=now; wordAt=now
    }
    @Synchronized fun range(utterance: String, start: Int, end: Int, frame: Int, now: Long) {
        if(utterance!=id)return
        val from=start.coerceIn(0,text.length)
        word=text.substring(from,end.coerceIn(from,text.length)); wordAt=now; rangeReceived=true
        if(sampleRate>0 && frame>=0)started=now-frame*1000L/sampleRate
    }
    @Synchronized fun stop(utterance: String?=null) {
        if(utterance!=null && utterance!=id)return
        playing=false; id=""; levels.clear(); carry=byteArrayOf()
    }
    @Synchronized fun isSpeaking()=playing
    @Synchronized fun pose(now: Long): MouthPose {
        if(!playing)return MouthPose()
        val elapsed=(now-started).coerceAtLeast(0)
        val localElapsed=if(rangeReceived)now-wordAt else elapsed
        val content=if(rangeReceived)word else text
        val character=content.getOrNull((localElapsed/(72f/rate).coerceIn(55f,130f)).toInt())?.lowercaseChar()
        val round=if(character in listOf('o','u','w','q')) .9f else .08f
        val open=if(levels.isNotEmpty())levels.getOrElse((elapsed/20).toInt()){0f}
        else if(character==null || character.isWhitespace() || character in ".,!?;:mbp")0f
        else sin((localElapsed%210L)/210f*PI).toFloat().coerceAtLeast(0f).pow(1.5f)*.78f
        return MouthPose(open,round,open*.65f)
    }
}

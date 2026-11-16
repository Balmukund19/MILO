package com.milo.robot

import android.content.Context
import com.milo.core.Drive
import org.json.JSONObject

/** Keeps three captured destination poses per clip and eases directly between them. */
internal class CapturedMotionLibrary(context: Context) {
    private data class Key(val time: Float, val pan: Float, val tilt: Float)
    private data class Clip(val duration: Float, val keys: List<Key>)
    private val clips: Map<String, Clip>

    init {
        val root = JSONObject(context.assets.open("milo-animations.json").bufferedReader().use { it.readText() })
        val result = mutableMapOf<String, Clip>()
        val array = root.getJSONArray("clips")
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val keys = item.getJSONArray("keys")
            val frames = (0 until keys.length()).map { index ->
                val key = keys.getJSONObject(index)
                val pose = key.getJSONObject("pose")
                Key(key.optDouble("time").toFloat(), pose.optDouble("pan").toFloat(), pose.optDouble("tilt").toFloat())
            }.sortedBy { it.time }
            if (frames.size > 1) {
                val originalDuration = item.getDouble("duration").toFloat().coerceAtLeast(.1f)
                val duration = originalDuration * 1.5f
                val captured = Clip(originalDuration, frames)
                val start = poseAt(captured, 0f)
                val middle = poseAt(captured, originalDuration * .5f)
                val end = poseAt(captured, originalDuration)
                // Close every path around its start pose. Captured end offsets can
                // be a few degrees low; replaying that residue every time caused drift.
                val middlePan = middle.first - (end.first - start.first) * .5f
                val middleTilt = middle.second - (end.second - start.second) * .5f
                val destinations = listOf(
                    Key(0f, start.first, start.second),
                    Key(duration * .5f, start.first + (middlePan-start.first)*1.5f, start.second + (middleTilt-start.second)*1.5f),
                    Key(duration, start.first, start.second)
                )
                result[item.getString("name")] = Clip(duration, destinations)
            }
        }
        clips = result
    }

    fun has(name: String) = clips.containsKey(name)

    fun sample(name: String, elapsedMs: Long, looping: Boolean): Drive? {
        val clip = clips[name] ?: return null
        val durationMs = (clip.duration * 1000f).toLong().coerceAtLeast(1L)
        if (!looping && elapsedMs >= durationMs) return null
        val time = ((elapsedMs.coerceAtLeast(0) % durationMs).toFloat() / 1000f)
        val before = poseAt(clip, time - .04f)
        val after = poseAt(clip, time)
        // Export angles are in degrees. Normalize to the Osmo rate range and cap
        // replay to the same gentle command limit used by face following.
        val yaw = ((after.first - before.first) / 40f).coerceIn(-.2f, .2f)
        val pitch = ((after.second - before.second) / 40f).coerceIn(-.2f, .2f)
        return Drive(yaw, pitch).safe(.2f)
    }

    private fun poseAt(clip: Clip, time: Float): Pair<Float, Float> {
        val keys = clip.keys
        if (time <= keys.first().time) return keys.first().pan to keys.first().tilt
        if (time >= keys.last().time) return keys.last().pan to keys.last().tilt
        val right = keys.binarySearch { it.time.compareTo(time) }.let { if (it >= 0) it else -it - 1 }
        val a = keys[right - 1]; val b = keys[right]
        val span = (b.time - a.time).coerceAtLeast(.001f)
        val linear = ((time - a.time) / span).coerceIn(0f, 1f)
        val t = linear * linear * (3f - 2f * linear)
        return (a.pan + (b.pan - a.pan) * t) to (a.tilt + (b.tilt - a.tilt) * t)
    }
}

internal class CapturedMotionPlayer(private val library: CapturedMotionLibrary) {
    private var clip: String? = null
    private var startedAt = 0L
    private var looping = false

    fun play(name: String, now: Long, loop: Boolean = false) {
        if (!library.has(name)) { stop(); return }
        clip = name; startedAt = now; looping = loop
    }

    fun stop() { clip = null; looping = false }
    val active get() = clip != null
    fun drive(now: Long): Drive? {
        val current = clip ?: return null
        val value = library.sample(current, now - startedAt, looping)
        if (value == null) stop()
        return value
    }
}

/** Sentence level movement cues; soft uncertainty gets the lighter captured nod. */
internal fun capturedReplyMotion(text: String): String? {
    val line = text.lowercase()
    val clearOpeningNo = Regex("^\\s*(no|never)\\b")
    if (clearOpeningNo.containsMatchIn(line)) return "No"
    val softNo = Regex("\\b(not sure|not certain|maybe not|probably not|perhaps not|not really|i doubt|i don't think|i do not think|i'm unsure|i am unsure)\\b")
    if (softNo.containsMatchIn(line)) return "Light no"
    val definiteNo = Regex("\\b(no|never|can't|cannot|won't|will not|not at all|definitely not|do not want|don't want|do not need|don't need|do not like|don't like|i refuse)\\b")
    if (definiteNo.containsMatchIn(line)) return "No"
    val yes = Regex("\\b(yes|yeah|yep|sure|absolutely|certainly|of course|that's right|that is right)\\b")
    if (yes.containsMatchIn(line)) return "Yes"
    return null
}

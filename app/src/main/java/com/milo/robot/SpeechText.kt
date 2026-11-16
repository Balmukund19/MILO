package com.milo.robot

/** Shared cleanup for generated replies and Android text-to-speech. */
internal object SpeechText {
    // Escape literal closing brackets/braces explicitly for Android's ICU engine.
    private val controlTags = Regex("""<[^>]{0,100}>|\[[^\]]{0,100}\]|\{[^}]{0,100}\}""")

    fun withoutControlTags(value: String): String = value.replace(controlTags, " ")

    fun forTts(value: String): String = withoutControlTags(value)
        .replace(Regex("""[^\x20-\x7E]"""), " ")
        .replace(Regex("""[*_`#|]"""), " ")
        .replace(Regex("""\s+"""), " ").trim()
}

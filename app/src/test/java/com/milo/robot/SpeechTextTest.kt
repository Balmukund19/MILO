package com.milo.robot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SpeechTextTest {
    @Test fun conversationCanBeConstructedBeforeActivityLaunch() {
        assertNotNull(OpenAiConversation())
    }

    @Test fun allControlTagDelimitersAreRemovedBeforeSpeech() {
        assertEquals("Hello world!", SpeechText.forTts("<happy>Hello [waves]world!{nod}"))
        assertEquals("One two three", SpeechText.forTts("One<curious>two[look]three{still}"))
    }

    @Test fun ordinaryTextAndUnclosedDelimitersSurviveCleanup() {
        assertEquals("Hello, Milo!", SpeechText.forTts("Hello, Milo!"))
        assertEquals("Wait [unfinished", SpeechText.forTts("Wait [unfinished"))
    }

    @Test fun speechFormattingIsRemovedAndWhitespaceCollapsed() {
        assertEquals("Hello Milo", SpeechText.forTts("**Hello**\n_Milo_ <happy>"))
        assertEquals("", SpeechText.forTts("<happy>[wave]{nod}"))
    }
}

package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class VisualIntentTest {
 @Test fun audioAndConversationDoNotAuthorizeTheCamera(){
  listOf("can you hear me","can you here me","hi my love can you hear me","are you listening","are you sleeping","hello Milo","tell me a story about a rabbit looking at the moon","what happens next","I see what you mean","see you later","what can you do").forEach{assertFalse(it,VisualIntent.freshView(it))}
  assertTrue(VisualIntent.hearingCheck("Milo can you here me now"));assertFalse(VisualIntent.hearingCheck("can you hear me and look at the table"))
 }
 @Test fun actualVisualRequestsRemainAvailableAndSeeingMeIsDistinctFromPointing(){
  listOf("Milo look here","look at the table","look who is on the right","look at my laptop on the left side of the table","look at what I am pointing at","what is this","what can you see","take a picture","find my laptop","can you see me").forEach{assertTrue(it,VisualIntent.freshView(it))}
  assertTrue(VisualIntent.seeingCheck("hi Milo can you see me now"));assertTrue(VisualIntent.seeingCheck("can you see my face"))
  assertFalse(VisualIntent.seeingCheck("can you see me holding a drawing"))
  assertTrue(VisualIntent.previousView("What color is it?"));assertFalse(VisualIntent.previousView("can you hear me"))
 }
 @Test fun speechEchoDoesNotTurnIntoANewRequestAndStopStillWorks(){
  val e=SpeechEchoGuard();e.remember("I can't see it clearly.",1000);e.remember("Can you point it out?",2000);e.finished(3000)
  assertTrue(e.matches("can you point it out",4000));assertFalse(e.matches("can you hear me",4000));assertFalse(e.matches("Milo stop",4000))
  assertFalse(e.matches("look at my new laptop",4000));assertFalse(e.matches("can you point it out",10_000))
 }
}

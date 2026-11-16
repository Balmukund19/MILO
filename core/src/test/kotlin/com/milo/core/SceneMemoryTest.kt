package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class SceneMemoryTest {
 @Test fun roomAndTableFollowUpsReuseFactsEvenAfterTimePasses(){
  val m=SceneMemory();m.remember("look around","left/right/front","A book is left of a tablet on the table. The tablet shows a weather forecast.",1000)
  for(s in listOf("what's on my table","whats on the tablet","what is on the tablet","what color is it","what did you see","tell me more","what does it look like","do you remember what is on the tablet","do not look again just tell me what is on the tablet"))assertTrue(s,m.contextFor(s,600_000)!!.contains("weather forecast"))
 }
 @Test fun explicitRefreshOrANewSceneStillRequestsANewLook(){
  val m=SceneMemory();m.remember("look on the table","down70","A tablet is on the table.",0)
  for(s in listOf("look again at the tablet","look closer","take another picture","look around","what is on a different table","what is behind you","can you hear me","can you see me","are you sleeping"))assertNull(s,m.contextFor(s,1000))
 }
 @Test fun memoryIsBoundedAndOlderTableNotesSurviveADifferentFrontObservation(){
  val m=SceneMemory();m.remember("look at the table","down70","A tablet is blue.",0)
  m.remember("look at my hands","front","You hold a red ball.",10)
  assertTrue(m.contextFor("what is on the tablet",20)!!.contains("tablet is blue"))
  m.remember("look here","front","A shoe.",30);m.remember("look here","front","A bag.",40)
  assertNull(m.contextFor("what is on the tablet",50))
  m.clear();assertNull(m.contextFor("what is this",60))
 }
 @Test fun aCloserLookOnlyFollowsAnExplicitOfferAndUserConfirmation(){
  val m=SceneMemory();assertNull(m.confirmedRefresh("yes"))
  m.offerRefresh("what is on the tablet","The screen wasn't readable. Would you like me to look closer?")
  assertTrue(m.confirmedRefresh("yes please")!!.contains("on the table"));assertNull(m.confirmedRefresh("yes"))
  m.offerRefresh("what is on the tablet","Would you like me to look closer?")
  assertNull(m.confirmedRefresh("hello"));assertNull(m.confirmedRefresh("yes"))
 }
}

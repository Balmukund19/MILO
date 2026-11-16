package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class VoiceTableTest {
    @Test fun vagueRequestNeedsYesAndDoesNotReuseIt() {
        val d=TableDialogue()
        assertEquals(TableAction.ASK,d.accept("here you can see",1000))
        assertEquals(TableAction.LOOK,d.accept("yes please",2000))
        assertEquals("here you can see",d.request)
        assertEquals(TableAction.NONE,d.accept("yes",3000))
    }
    @Test fun noUnrelatedReplyTimeoutAndNegativeCommandsNeverAuthorizeMovement() {
        for(reply in listOf("no thanks","tell me a story","yes but not now")) {
            val d=TableDialogue();d.accept("I have this thing what is it",1000)
            assertNotEquals(TableAction.LOOK,d.accept(reply,2000))
            assertEquals(TableAction.NONE,d.accept("yes",3000))
        }
        val d=TableDialogue();d.accept("here you can see",1000)
        assertEquals(TableAction.NONE,d.accept("yes",92000))
        assertEquals(TableAction.NONE,d.accept("don't look at my drawing",93000))
    }
    @Test fun drawingAliasesAreDirectButVagueShowingRequestsAsk() {
        listOf("see what I have drawn","look what I have drown","review my drawing").forEach { assertEquals(TableAction.LOOK,TableDialogue().accept(it,1000)) }
        listOf("here you can see","see what I have made","what is this").forEach { assertEquals(TableAction.ASK,TableDialogue().accept(it,1000)) }
    }
    @Test fun quietSpeechSurvivesPausesAndSingleNoiseSpikeIsNotSpeech() {
        val endpoint=SpeechEndpoint()
        repeat(20){assertFalse(endpoint.accept(.01f))}
        assertFalse(endpoint.accept(.95f));repeat(10){assertFalse(endpoint.accept(.01f))}
        assertFalse(endpoint.speaking)
        repeat(8){assertFalse(endpoint.accept(.8f))};assertTrue(endpoint.speaking)
        repeat(25){assertFalse(endpoint.accept(.01f))}
        repeat(8){assertFalse(endpoint.accept(.8f))}
        repeat(37){assertFalse(endpoint.accept(.01f))}
        assertTrue(endpoint.accept(.01f))
    }
    @Test fun fastTravelUsesSameBoundedProfileBothWaysAndBrakesNearTarget() {
        val s=SketchSequence();s.start(0f,-37.5f,70f,1000)
        assertEquals(120f/280f,s.update(0f,true,false,true,true,1100).pitch,.0001f)
        assertTrue(s.update(67f,true,false,true,true,1200).pitch in 0f.. .04f)
        s.recover(1300)
        assertEquals(-120f/280f,s.update(70f,true,false,true,true,1400).pitch,.0001f)
        assertEquals(Drive(),s.update(70f,false,false,true,true,1500))
    }
    @Test fun fastMotorGuardStillLocksStaleDisconnectedAndUncalibratedCommands() {
        val guard=MotorGuard()
        fun drive(armed:Boolean=true,connected:Boolean=true,time:Long=1000,pitch:Float=0f)=guard.apply(Drive(0f,1f),armed,connected,0f,pitch,time,1000,1000,.1f,pitchLimit=70f,fastTravel=true)
        repeat(5){drive()};assertEquals(120f/280f,drive().pitch,.0001f)
        assertEquals(Drive(),drive(armed=false));assertEquals(Drive(),drive(connected=false))
        assertEquals(Drive(),drive(time=0));assertEquals(Drive(),drive(pitch=70f))
    }
}

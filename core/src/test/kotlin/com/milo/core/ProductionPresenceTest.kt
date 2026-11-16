package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class ProductionPresenceTest {
 @Test fun addressCorrectionDoesNotRewriteOrdinaryDiscussionOfLove(){
  mapOf("hi my love" to "hi Milo","my love look here" to "Milo look here","bye my love" to "bye Milo","What can you do, my love?" to "What can you do, Milo?").forEach{(a,b)->assertEquals(b,ProductionPresence.address(a))}
  assertEquals("My love of puzzles is growing",ProductionPresence.address("My love of puzzles is growing"))
  assertTrue(ProductionPresence.goodbye("bye my love"));assertFalse(ProductionPresence.goodbye("tell me a story about saying bye"))
 }
 @Test fun standbyIsMostlyAsleepAndAnInteractionWakesItImmediately(){
  val p=ProductionPresence();p.sleep(1000,true);assertEquals(ProductionPresence.Phase.SLEEP,p.phase(1000))
  val asleep=(1000L until 49_000L step 1000L).count{p.phase(it)==ProductionPresence.Phase.SLEEP}
  assertTrue(asleep>30)
  p.engage(50_000);assertEquals(ProductionPresence.Phase.WAKING,p.phase(50_000));assertEquals(ProductionPresence.Phase.AWAKE,p.phase(51_000))
  p.keepAwake(60_000);assertEquals(ProductionPresence.Phase.AWAKE,p.phase(80_000))
  p.sleep(90_000);assertEquals(ProductionPresence.Phase.BORED,p.phase(90_000));assertEquals(ProductionPresence.Phase.DROWSY,p.phase(93_000));assertEquals(ProductionPresence.Phase.SLEEP,p.phase(99_000))
 }
 @Test fun fastYesAndNoHaveTwoCyclesReturnHomeAndRemainSensorGuarded(){
  for(act in listOf(HeadAct.NOD,HeadAct.SHAKE)){
   val p=HeadPerformance();assertTrue(p.start(act,0f,0f,1000,fast=true))
   var yaw=0f;var pitch=0f;var now=1000L;var reversals=0;var oldSign=0
   while(p.active&&now<5000){
    val d=p.update(yaw,pitch,true,true,true,true,now)
    val value=if(act==HeadAct.NOD)d.pitch else d.yaw
    val sign=if(value>0f)1 else if(value<0f)-1 else 0
    if(sign!=0){if(oldSign!=0&&oldSign!=sign)reversals++;oldSign=sign}
    yaw+=d.yaw*280*.02f;pitch+=d.pitch*280*.02f;now+=20
   }
   assertFalse(p.active);assertFalse(p.failed);assertTrue("$act reversals=$reversals",reversals>=3)
   assertTrue("$act took ${now-1000}ms",now-1000<2400);assertEquals(0f,yaw,1.1f);assertEquals(0f,pitch,1.1f)
   p.start(act,0f,0f,now,fast=true);assertEquals(Drive(),p.update(0f,0f,false,true,true,false,now+20));assertTrue(p.failed)
  }
 }
 @Test fun aHeldNapDoesNotWakeByItselfButSpeechAndFeedbackLossStillInterruptIt(){
  val s=SleepyIdle();assertTrue(s.start(0f,0f,20f,1000,hold=true))
  s.update(20f,0f,true,true,true,false,2000);s.update(20f,0f,true,true,true,false,2300)
  s.update(20f,0f,true,true,true,false,120_000);assertEquals(SleepyIdle.Phase.NAP,s.phase)
  s.wake(120_100);assertTrue(s.update(20f,0f,true,true,true,false,120_200).pitch<0f)
  assertEquals(Drive(),s.update(20f,0f,false,true,true,false,120_300));assertEquals(SleepyIdle.Phase.FAILED,s.phase)
 }
}

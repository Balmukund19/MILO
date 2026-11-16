package com.milo.robot

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class TalkingMouthArtworkTest {
 @Test fun concernedSpeechNeverFallsBackToTheHappyRendererEvenForRoundedSounds(){
  for(mood in listOf("sad","confused","suspense"))for(i in 0..100)for(j in 0..100){
   val c=TalkingMouthArtwork.contour(mood,i/100f,j/100f)!!
   assertTrue(c.topLift>=0f);assertTrue(c.topLift>=c.bottomLift)
   assertTrue(c.halfWidth>0f);assertTrue(c.baseline.isFinite())
  }
  assertNull(TalkingMouthArtwork.contour("happy",.8f,0f))
 }
 @Test fun formerFrameBoundariesNowHaveContinuousGeometry(){
  fun points(o:Float,r:Float)=TalkingMouthArtwork.contour("sad",o,r)!!.let{listOf(it.halfWidth,it.controlWidth,it.baseline,it.topLift,it.bottomLift,it.lip)}
  for(edge in listOf(.04f,.55f)){
   val before=points(edge-.0001f,.1f);val after=points(edge+.0001f,.1f)
   before.zip(after).forEach{assertTrue(abs(it.first-it.second)<.1f)}
  }
  points(.7f,.4999f).zip(points(.7f,.5001f)).forEach{assertTrue(abs(it.first-it.second)<.1f)}
 }
 @Test fun closedMouthHasNoOpeningAndRoundVowelsHaveAnOvalWithoutFlipping(){
  val closed=TalkingMouthArtwork.contour("sad",0f,0f)!!
  assertEquals(closed.topLift,closed.bottomLift,0f);assertEquals(1f,closed.lip,0f)
  val rounded=TalkingMouthArtwork.contour("sad",.8f,1f)!!
  assertEquals(rounded.topLift,-rounded.bottomLift,.001f)
  assertEquals(0f,rounded.lip,0f)
 }
}

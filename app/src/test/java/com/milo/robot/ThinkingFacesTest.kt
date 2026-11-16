package com.milo.robot

import org.junit.Assert.*
import org.junit.Test

class ThinkingFacesTest {
 @Test fun shuffledCyclesUseEveryFaceWithoutAdjacentRepeats(){
  val f=ThinkingFaces();val expected=FaceEmotion.entries.filter{it.key.startsWith("thinking")}.map{it.label}.toSet()
  val faces=(0 until expected.size*3).map{f.next(it*3000L)}
  faces.chunked(expected.size).forEach{assertEquals(expected,it.toSet())}
  assertTrue(faces.zipWithNext().none{it.first==it.second})
  val last=faces.last();assertEquals(last,f.current((faces.size-1)*3000L+500))
 }
}

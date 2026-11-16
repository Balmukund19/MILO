package com.milo.robot

import com.milo.core.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class SceneMemoryLiveTest {
 @Test fun providerSummarizesThreeViewsThenAnswersFromTextWithoutResendingImages(){
  assumeTrue(BuildConfig.PRODUCTION&&System.getenv("MILO_VIDEO_LIVE_TESTS")=="1")
  val transport=OpenAiConversation()
  val request=OpenAiConversation::class.java.getDeclaredMethod("request",JSONObject::class.java).apply{isAccessible=true}
  val counts=mutableListOf<Int>()
  val api=OpenAiConversation{body->
   val input=body.getJSONArray("input").getJSONObject(0).getJSONArray("content")
   counts+=(0 until input.length()).count{input.getJSONObject(it).optString("type")=="input_image"}
   val result=request.invoke(transport,body) as String
   println("SCENE MEMORY LIVE provider: "+JSONObject(result).optJSONArray("output"))
   result
  }
  val photos=listOf("left","right","front").map{javaClass.getResourceAsStream("/scene-memory/$it.jpg")!!.use{stream->stream.readBytes()}}
  val observed=api.reply("Look around this tabletop and tell me what is there.",emptyList(),photos=photos,demo=DemoTurn(production=true),observationActive=true,observationContext="Three supplied views in left/right/front order. Additional views allowed: 0. Requested subject: visible tabletop objects; preserve legible tablet screen details in scene memory.")
  assertFalse(observed.speech+" memory="+observed.sceneMemory,observed.subjectMissing);assertTrue(observed.sceneMemory.lowercase().contains("tablet"))
  val memory=SceneMemory();memory.remember("look around","left/right/front",observed.sceneMemory,0)
  val facts=memory.contextFor("what is on the tablet",1000)!!
  val followup=api.reply("what is on the tablet",emptyList(),demo=DemoTurn(production=true),sceneContext=facts)
  assertNull(followup.look);assertEquals(TableAction.NONE,followup.visualAction)
  assertTrue(followup.speech,Regex("(?i)weather|sunny|forecast|23").containsMatchIn(followup.speech))
  assertEquals(3,counts.sum());assertTrue(counts.drop(1).all{it==0})
  println("SCENE MEMORY LIVE facts: ${observed.sceneMemory}")
  println("SCENE MEMORY LIVE follow-up: ${followup.speech}; image input counts=$counts")
 }
}

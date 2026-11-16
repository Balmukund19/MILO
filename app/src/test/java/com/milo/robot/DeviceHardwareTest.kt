package com.milo.robot

import android.os.Build
import com.milo.core.DemoTurn
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class) @Config(sdk=[34])
class DeviceHardwareTest {
 @Test fun conversationRefreshesTheInstalledModelRatherThanUsingTheOldPhone(){
  val requests=mutableListOf<String>()
  val api=OpenAiConversation{body->requests+=body.getString("instructions");"""{"output":[{"content":[{"type":"output_text","text":"My head is this phone! <curious>"}]}]}"""}
  api.deviceInfo={DeviceHardware.describe(RuntimeEnvironment.getApplication())}
  ReflectionHelpers.setStaticField(Build::class.java,"MANUFACTURER","Test Brand")
  ReflectionHelpers.setStaticField(Build::class.java,"MODEL","First Model")
  api.reply("What phone are you?",emptyList(),demo=DemoTurn(production=true))
  ReflectionHelpers.setStaticField(Build::class.java,"MODEL","Second Model")
  api.reply("What phone are you?",emptyList(),demo=DemoTurn(production=true))
  assertTrue(requests[0].contains("First Model"));assertFalse(requests[1].contains("First Model"))
  assertTrue(requests[1].contains("Second Model"));assertTrue(requests[1].contains("Test Brand"))
  assertFalse(requests.any{it.contains("Motorola Edge 2024")||it.contains("32 MP front camera")})
 }
 @Test @Config(sdk=[28]) fun olderAndroidCollectsAvailableFactsWithoutGuessingASoc(){
  val text=DeviceHardware.describe(RuntimeEnvironment.getApplication())
  val facts=JSONObject(text.substringAfterLast('\n'))
  assertEquals(28,facts.getInt("android_api"));assertEquals("not reported",facts.getString("soc_model"))
  assertTrue(facts.has("current_display_pixels"));assertTrue(text.contains("not advertised storage capacity"))
 }
 @Test fun UnknownModelStaysUnknownAndHardwareFactsExcludeUniqueIdentifiers(){
  ReflectionHelpers.setStaticField(Build::class.java,"MODEL",Build.UNKNOWN)
  val text=DeviceHardware.describe();val facts=JSONObject(text.substringAfterLast('\n'))
  assertEquals("not reported",facts.getString("model"))
  assertFalse(facts.has("serial"));assertFalse(facts.has("imei"));assertFalse(facts.has("android_id"))
  assertTrue(text.contains("do not guess from the model name"))
 }
}

package com.milo.robot

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class VisualPhotoTest {
    @Test fun allThreeLabeledViewsAreInOneMessageInCaptureOrder() {
        val photos=listOf(byteArrayOf(1),byteArrayOf(2),byteArrayOf(3))
        val content=OpenAiConversation().photoContent("look around",photos)
        assertEquals(7,content.length())
        listOf("left","right","front").forEachIndexed{index,name->
            assertTrue(content.getJSONObject(1+index*2).getString("text").contains(name))
            val image=content.getJSONObject(2+index*2)
            assertEquals("input_image",image.getString("type"))
            assertArrayEquals(photos[index],android.util.Base64.decode(image.getString("image_url").substringAfter(','),android.util.Base64.NO_WRAP))
        }
    }
    @Test fun emptyAndExcessPhotosAreRejectedBeforeTransmission() {
        for(photos in listOf(listOf(byteArrayOf()),List(4){byteArrayOf(1)})) {
            try{OpenAiConversation().photoContent("look",photos);fail("invalid photo input accepted")}catch(expected:IllegalStateException){}
        }
    }
}

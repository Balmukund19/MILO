package com.milo.core

import org.junit.Assert.*
import org.junit.Test

class FacePrivacyTest {
    @Test fun allFacesLoseFineDetailAndOutsideHairAndObjectsArePreserved() {
        val width=160;val height=120
        val pixels=IntArray(width*height){index->if((index%width+index/width)%2==0)0xff000000.toInt() else 0xffffffff.toInt()}
        val result=FacePrivacy.anonymize(pixels,width,height,listOf(FaceRegion(20,30,60,90),FaceRegion(95,30,135,90)))
        assertNotEquals(pixels[50*width+40],result[50*width+40])
        assertNotEquals(pixels[50*width+115],result[50*width+115])
        assertEquals(result[50*width+40],result[50*width+41])
        assertEquals(pixels[10*width+40],result[10*width+40]) // Above the face: hair.
        assertEquals(pixels[50*width+80],result[50*width+80]) // Between faces: objects.
        assertEquals(0xff000000.toInt(),pixels[50*width+40]) // Source is not mutated.
    }
    @Test fun clippedFacesAreProtectedAndNoFacesPreserveTheScene() {
        val pixels=IntArray(32*32){if(it%2==0)0xff000000.toInt()else 0xffffffff.toInt()}
        assertArrayEquals(pixels,FacePrivacy.anonymize(pixels,32,32,emptyList()))
        val result=FacePrivacy.anonymize(pixels,32,32,listOf(FaceRegion(-10,-10,20,20)))
        assertNotEquals(pixels[0],result[0]);assertEquals(pixels.last(),result.last())
    }
    @Test fun invalidDetectionDataIsRejectedInsteadOfPassingRawPixels() {
        try{FacePrivacy.anonymize(IntArray(100),10,10,listOf(FaceRegion(5,5,2,2)));fail("Invalid detector bounds accepted")}catch(expected:IllegalArgumentException){}
    }
}

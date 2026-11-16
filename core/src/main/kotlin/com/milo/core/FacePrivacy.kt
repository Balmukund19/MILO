package com.milo.core

import kotlin.math.floor

data class FaceRegion(val left:Int,val top:Int,val right:Int,val bottom:Int)

/** Coarse averaging followed by bilinear smoothing removes facial fine detail.
 * Detection and blur reduce identification risk; they cannot guarantee anonymity.
 */
object FacePrivacy {
    fun anonymize(pixels:IntArray,width:Int,height:Int,faces:List<FaceRegion>):IntArray {
        require(width>0&&height>0&&pixels.size.toLong()==width.toLong()*height)
        val result=pixels.copyOf()
        for(face in faces){
            require(face.right>face.left&&face.bottom>face.top){"Invalid face region"}
            val padX=((face.right-face.left)*.08f).toInt()
            val padY=((face.bottom-face.top)*.04f).toInt()
            val left=(face.left-padX).coerceIn(0,width);val right=(face.right+padX).coerceIn(0,width)
            val top=(face.top-padY).coerceIn(0,height);val bottom=(face.bottom+padY).coerceIn(0,height)
            val w=right-left;val h=bottom-top
            if(w<=0||h<=0)continue
            val cols=(w/16).coerceIn(1,8);val rows=(h/16).coerceIn(1,10)
            val coarse=IntArray(cols*rows)
            for(cy in 0 until rows)for(cx in 0 until cols){
                var r=0L;var g=0L;var b=0L;var count=0
                for(y in cy*h/rows until (cy+1)*h/rows)for(x in cx*w/cols until (cx+1)*w/cols){
                    val color=pixels[(top+y)*width+left+x]
                    r+=(color ushr 16)and 255;g+=(color ushr 8)and 255;b+=color and 255;count++
                }
                coarse[cy*cols+cx]=(255 shl 24)or((r/count).toInt() shl 16)or((g/count).toInt() shl 8)or(b/count).toInt()
            }
            for(y in 0 until h)for(x in 0 until w){
                val fx=((x+.5f)*cols/w-.5f).coerceIn(0f,(cols-1).toFloat())
                val fy=((y+.5f)*rows/h-.5f).coerceIn(0f,(rows-1).toFloat())
                val x0=floor(fx).toInt();val y0=floor(fy).toInt()
                val x1=(x0+1).coerceAtMost(cols-1);val y1=(y0+1).coerceAtMost(rows-1)
                fun channel(shift:Int):Int {
                    fun value(cx:Int,cy:Int)=(coarse[cy*cols+cx] ushr shift)and 255
                    val a=value(x0,y0)+(value(x1,y0)-value(x0,y0))*(fx-x0)
                    val b=value(x0,y1)+(value(x1,y1)-value(x0,y1))*(fx-x0)
                    return (a+(b-a)*(fy-y0)).toInt().coerceIn(0,255)
                }
                result[(top+y)*width+left+x]=(255 shl 24)or(channel(16) shl 16)or(channel(8) shl 8)or channel(0)
            }
        }
        return result
    }
}

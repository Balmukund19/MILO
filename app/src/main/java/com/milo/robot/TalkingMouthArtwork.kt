package com.milo.robot

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import org.json.JSONObject

/** One contour blends the supplied frown mouths into rounded speech shapes. */
internal class TalkingMouthArtwork(context:Context) {
 private val frames=JSONObject(context.assets.open("talking-mouths.json").bufferedReader().use{it.readText()}).getJSONObject("frames")
 private val closed=frames.getJSONObject("closed")
 private val opened=frames.getJSONObject("small")
 private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeCap=Paint.Cap.ROUND}
 private val path=Path()
 fun draw(canvas:Canvas,state:String,open:Float,round:Float,alpha:Float):Boolean {
  val shape=contour(state,open,round)?:return false
  val cx=1300.7f;val y=shape.baseline;val w=shape.halfWidth;val control=shape.controlWidth
  path.reset();path.moveTo(cx-w,y)
  path.cubicTo(cx-control,y-shape.topLift,cx+control,y-shape.topLift,cx+w,y)
  // The upper edge always arches upward; rounding never selects a smile renderer.
  paint.style=Paint.Style.STROKE;paint.color=Color.parseColor(closed.getString("stroke"))
  paint.strokeWidth=closed.getDouble("stroke-width").toFloat()*shape.lip
  paint.alpha=(255*alpha*shape.lip).toInt().coerceIn(0,255)
  if(shape.lip>0f)canvas.drawPath(path,paint)
  path.cubicTo(cx+control,y-shape.bottomLift,cx-control,y-shape.bottomLift,cx-w,y);path.close()
  paint.style=Paint.Style.FILL;paint.color=Color.parseColor(opened.getString("fill"))
  paint.alpha=(255*alpha*opened.optDouble("fill-opacity",1.0)).toInt().coerceIn(0,255)
  canvas.drawPath(path,paint);return true
 }
 data class Contour(val halfWidth:Float,val controlWidth:Float,val baseline:Float,val topLift:Float,val bottomLift:Float,val lip:Float)
 companion object {
  fun contour(state:String,open:Float,round:Float):Contour? {
   if(state !in setOf("sad","confused","suspense"))return null
   val o=if(open.isFinite())open.coerceIn(0f,1f)else 0f
   val r=if(round.isFinite())round.coerceIn(0f,1f)else 0f
   val height=124f*o
   val arch=30f*(1f-o)*(1f-r)
   val t=(o/.12f).coerceIn(0f,1f)
   val width=(100f+40f*o)*(1f-.52f*r)
   return Contour(width,width*(.5f+.5f*r),1484f+height*.5f*(1f-r),
    arch+height*(1.333333f*(1f-r)+.666667f*r),
    arch+height*(.12f*(1f-r)-.666667f*r),1f-t*t*(3f-2f*t))
  }
 }
}

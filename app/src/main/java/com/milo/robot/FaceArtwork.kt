package com.milo.robot

import android.content.Context
import android.graphics.*
import androidx.core.graphics.PathParser
import org.json.JSONObject

/** Original SVG geometry cached as independent Canvas layers. */
internal class FaceArtwork(context: Context) {
    private data class Shape(val path: Path, val fill: Int?, val stroke: Int?, val width: Float, val alpha: Float)
    private val states: Map<String,Map<String,List<Shape>>>
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap=Paint.Cap.ROUND; strokeJoin=Paint.Join.ROUND }
    init {
        val json=JSONObject(context.assets.open("face-design.json").bufferedReader().use{it.readText()}).getJSONObject("states")
        states=json.keys().asSequence().associateWith { state ->
            val list=json.getJSONArray(state)
            (0 until list.length()).map { i ->
                val s=list.getJSONObject(i)
                fun f(key:String,default:Float=0f)=s.optDouble(key,default.toDouble()).toFloat()
                val path=when(s.getString("type")) {
                    "path"->PathParser.createPathFromPathData(s.getString("d")) ?: Path()
                    "circle","ellipse"->Path().apply {
                        val rx=f("rx",f("r")); val ry=f("ry",f("r"))
                        addOval(f("cx")-rx,f("cy")-ry,f("cx")+rx,f("cy")+ry,Path.Direction.CW)
                    }
                    else->Path().apply { addRoundRect(f("x"),f("y"),f("x")+f("width"),f("y")+f("height"),f("rx"),f("ry"),Path.Direction.CW) }
                }
                fun colour(key:String):Int?=s.optString(key).takeIf{it.isNotEmpty()&&it!="none"}?.let(Color::parseColor)
                s.getString("layer") to Shape(path,colour("fill"),colour("stroke"),f("stroke-width",1f),f("alpha",1f)*f("fill-opacity",1f))
            }.groupBy({it.first},{it.second})
        }
        check(FaceEmotion.entries.all{states.containsKey(it.key)}){"Face design is missing an expression"}
    }
    fun has(state:String,layer:String)=states[state]?.containsKey(layer)==true
    fun draw(canvas:Canvas,state:String,layer:String,alpha:Float=1f) {
        states[state]?.get(layer)?.forEach { shape ->
            shape.fill?.let {
                paint.style=Paint.Style.FILL; paint.color=it; paint.alpha=(255*shape.alpha*alpha).toInt().coerceIn(0,255)
                canvas.drawPath(shape.path,paint)
            }
            shape.stroke?.let {
                paint.style=Paint.Style.STROKE; paint.color=it; paint.strokeWidth=shape.width
                paint.alpha=(255*shape.alpha*alpha).toInt().coerceIn(0,255); canvas.drawPath(shape.path,paint)
            }
        }
    }
}

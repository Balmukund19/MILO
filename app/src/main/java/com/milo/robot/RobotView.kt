package com.milo.robot

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import com.milo.core.Drive
import com.milo.core.FaceTarget
import com.milo.core.GimbalState
import kotlin.math.*
import kotlin.random.Random

class RobotView(context:Context):View(context) {
    var expression:String="Neutral"
        set(value) {
            val next=FaceEmotion.from(value).label
            if(field==next)return
            previous=FaceEmotion.from(field).key; field=next
            expressionAt=SystemClock.uptimeMillis()
            blinkAt=expressionAt;nextBlink=expressionAt+Random.nextLong(3100,5600)
            invalidate()
        }
    var gimbal=GimbalState()
    var target:FaceTarget?=null
    var gaze=Drive()
    var sleepiness=0f
    val speechAnimation=SpeechAnimation()
    private val art=FaceArtwork(context)
    private val talkingMouths=TalkingMouthArtwork(context)
    private var previous="neutral"
    private var expressionAt=0L
    private var lastFrame=0L
    private var nextBlink=SystemClock.uptimeMillis()+3200L
    private var blinkAt=-1000L
    private var eyeX=0f
    private var eyeY=0f
    private var mouth=0f
    private var rounding=0f
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val path=Path()
    private val background=Color.rgb(245,212,181)
    init { contentDescription="Milo face"; isFocusable=true }

    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        val now=SystemClock.uptimeMillis()
        val dt=if(lastFrame==0L).016f else ((now-lastFrame)/1000f).coerceIn(.001f,.05f)
        lastFrame=now
        val ease=1f-exp(-dt*12f)
        eyeX+=((if(gaze.yaw.isFinite())gaze.yaw.coerceIn(-1f,1f) else 0f)*88f-eyeX)*ease
        eyeY+=((if(gaze.pitch.isFinite())gaze.pitch.coerceIn(-1f,1f) else 0f)*72f-eyeY)*ease
        if(now>=nextBlink){blinkAt=now;nextBlink=now+Random.nextLong(3100,5600)}
        val blinkMs=now-blinkAt
        val blink=maxOf(sleepiness.coerceIn(0f,1f),when {
            blinkMs<80->smooth(blinkMs/80f)
            blinkMs<115->1f
            blinkMs<260->1f-smooth((blinkMs-115)/145f)
            else->0f
        })
        val voice=speechAnimation.pose(now)
        mouth+=(voice.open-mouth)*(1f-exp(-dt*(if(voice.open>mouth)25f else 32f)))
        rounding+=(voice.round-rounding)*(1f-exp(-dt*18f))
        canvas.drawColor(background)
        canvas.save()
        // Fit the actual face, omitting the square artboard and screen guide.
        val scale=min(width/1640f,height/1010f)*.94f
        canvas.translate(width*.5f,height*.5f);canvas.scale(scale,scale);canvas.translate(-1300.5f,-1220f)
        val key=FaceEmotion.from(expression).key
        // Change the artwork at the fully closed point of a blink. Cross-fading
        // complete eyes produces doubled, translucent pupils during transitions.
        val state=if(now-expressionAt<95L)previous else key
        drawFace(canvas,state,1f,blink,voice.emphasis)
        drawMouth(canvas,state,1f)
        canvas.restore()
        if(isAttachedToWindow&&visibility==VISIBLE)postInvalidateOnAnimation()
    }

    private fun drawFace(c:Canvas,state:String,alpha:Float,blink:Float,emphasis:Float) {
        art.draw(c,state,"decoration",alpha)
        for((side,cx) in listOf("left" to 890f,"right" to 1711f)) {
            if(art.has(state,side+"Closed")){art.draw(c,state,side+"Closed",alpha);continue}
            c.save()
            // Crop both layers with eyelids. Never scale or translate the whites.
            val top=903f+395f*blink;val bottom=1440f-138f*blink
            path.reset();path.moveTo(cx-300f,top);path.quadTo(cx,top+26f*blink,cx+300f,top)
            path.lineTo(cx+300f,bottom);path.quadTo(cx,bottom-18f*blink,cx-300f,bottom);path.close()
            c.clipPath(path)
            if(blink>.93f)c.clipRect(0f,0f,0f,0f)
            art.draw(c,state,side+"White",alpha)
            c.save();path.reset();path.addOval(cx-284.1f,910.06f,cx+284.1f,1431.94f,Path.Direction.CW);c.clipPath(path)
            c.translate(eyeX,eyeY);art.draw(c,state,side+"Pupil",alpha);c.restore()
            art.draw(c,state,side+"Lid",alpha);c.restore()
            if(blink>.93f) {
                paint.color=Color.rgb(59,41,33);paint.alpha=(alpha*255).toInt()
                paint.style=Paint.Style.STROKE;paint.strokeWidth=13f;paint.strokeCap=Paint.Cap.ROUND
                path.reset();path.moveTo(cx-238f,1300f);path.quadTo(cx,1322f,cx+238f,1300f);c.drawPath(path,paint)
            }
        }
        c.save();c.translate(0f,-emphasis*12f);art.draw(c,state,"brow",alpha);c.restore()
    }

    private fun drawMouth(c:Canvas,state:String,alpha:Float) {
        if(alpha<=0f)return
        if(!speechAnimation.isSpeaking()&&mouth<.015f){art.draw(c,state,"mouth",alpha);return}
        if(talkingMouths.draw(c,state,mouth,rounding,alpha))return
        // Silence closes the mouth even when the underlying mood has an open smile.
        val smile=when(state){"sad"->-30f;"thinking","suspense","confused"->0f;else->36f}
        val halfWidth=(110f+65f*mouth)*(1f-rounding*.52f)
        val top=1452f;val cx=1300.7f
        paint.color=Color.rgb(158,64,56);paint.alpha=(255*alpha).toInt();paint.strokeCap=Paint.Cap.ROUND
        if(mouth<.04f) {
            paint.style=Paint.Style.STROKE;paint.strokeWidth=24f
            path.reset();path.moveTo(cx-halfWidth,top);path.cubicTo(1250f,top+smile,1350f,top+smile,cx+halfWidth,top)
            c.drawPath(path,paint);return
        }
        val depth=20f+172f*mouth
        path.reset();path.moveTo(cx-halfWidth,top)
        path.cubicTo(cx-halfWidth*.55f,top+rounding*25f,cx+halfWidth*.55f,top+rounding*25f,cx+halfWidth,top)
        path.cubicTo(cx+halfWidth*1.05f,top+depth*.62f,cx+halfWidth*.55f,top+depth,cx,top+depth)
        path.cubicTo(cx-halfWidth*.55f,top+depth,cx-halfWidth*1.05f,top+depth*.62f,cx-halfWidth,top);path.close()
        paint.style=Paint.Style.FILL;paint.color=Color.rgb(224,126,115);paint.alpha=(alpha*255).toInt();c.drawPath(path,paint)
        c.save();c.clipPath(path);paint.color=Color.rgb(245,190,178);paint.alpha=(alpha*255).toInt()
        c.drawOval(cx-halfWidth*.45f,top+depth*.72f,cx+halfWidth*.45f,top+depth*1.05f,paint)
        if(rounding<.5f&&mouth>.18f){paint.color=Color.WHITE;paint.alpha=(alpha*255).toInt();c.drawRect(cx-halfWidth*.34f,top,cx+halfWidth*.34f,top+min(42f,depth*.28f),paint)}
        c.restore()
    }
    private fun smooth(value:Float)=value.coerceIn(0f,1f).let{it*it*(3f-2f*it)}
}

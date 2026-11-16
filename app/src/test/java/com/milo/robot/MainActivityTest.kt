package com.milo.robot

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import android.widget.ScrollView
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class MainActivityTest {
    private fun field(name:String)=MainActivity::class.java.getDeclaredField(name).apply{isAccessible=true}
    private fun arm(activity:MainActivity) {
        (field("motionSession").get(activity) as com.milo.core.MotionSession).finishCalibration(true)
        field("gimbal").set(activity,object:com.milo.core.GimbalController {
            override val state=com.milo.core.GimbalState(connected=true,session=7L)
            override fun connect(){};override fun disconnect(){};override fun stop(){}
            override fun center(){};override fun drive(command:com.milo.core.Drive){}
        })
        val gyro=field("gyro").get(activity)
        fun sensorField(name:String)=GyroMotionMonitor::class.java.getDeclaredField(name).apply{isAccessible=true}
        sensorField("gyro").set(gyro,org.robolectric.shadows.ShadowSensor.newInstance(android.hardware.Sensor.TYPE_GYROSCOPE))
        sensorField("yawAxis").set(gyro,floatArrayOf(1f,0f,0f));sensorField("pitchAxis").set(gyro,floatArrayOf(0f,1f,0f))
        sensorField("lastSampleMs").setLong(gyro,SystemClock.elapsedRealtime())
    }
    @Test fun everyDirectionRestoresEnabledOrDisabledFollowImmediately() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup();val activity=controller.get()
        val follow=children(activity.window.decorView).filterIsInstance<Switch>().first{it.text=="Follow face"}
        val start=MainActivity::class.java.getDeclaredMethod("startSketch",String::class.java,Int::class.javaObjectType,Boolean::class.javaPrimitiveType,com.milo.core.TableAction::class.java).apply{isAccessible=true}
        val finish=MainActivity::class.java.getDeclaredMethod("finishSketch",Boolean::class.javaPrimitiveType).apply{isAccessible=true}
        for(previous in listOf(true,false))for(action in listOf(com.milo.core.TableAction.LEFT,com.milo.core.TableAction.RIGHT,com.milo.core.TableAction.UP,com.milo.core.TableAction.DOWN)) {
            arm(activity);follow.isChecked=previous
            start.invoke(activity,"turn",null,false,action)
            assertTrue((field("sketch").get(activity) as com.milo.core.SketchSequence).active)
            assertFalse(follow.isChecked)
            finish.invoke(activity,true)
            assertEquals("$action must restore $previous",previous,follow.isChecked)
            if(previous)assertEquals(0L,field("liveHoldUntil").getLong(activity))
        }
        controller.pause().stop().destroy()
    }
    @Test fun repeatedManualButtonsRestoreTheOriginalFollowOnlyAfterCompletion() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup();val activity=controller.get()
        val views=children(activity.window.decorView);val follow=views.filterIsInstance<Switch>().first{it.text=="Follow face"}
        val finish=MainActivity::class.java.getDeclaredMethod("finishManualMovement",Long::class.javaPrimitiveType).apply{isAccessible=true}
        for(previous in listOf(true,false)) {
            arm(activity);follow.isChecked=previous
            for(label in listOf("Left","Right","Up","Down"))views.filterIsInstance<Button>().first{it.text==label}.performClick()
            val deadline=field("manualUntil").getLong(activity)
            finish.invoke(activity,deadline-1);assertFalse(follow.isChecked)
            finish.invoke(activity,deadline);assertEquals(previous,follow.isChecked)
            assertNull(field("manualRestoreFollow").get(activity))
        }
        arm(activity);follow.isChecked=true
        views.filterIsInstance<Button>().first{it.text=="Left"}.performClick()
        views.filterIsInstance<Button>().first{it.text=="Stop"}.performClick()
        finish.invoke(activity,Long.MAX_VALUE);assertFalse(follow.isChecked)
        assertNull(field("manualRestoreFollow").get(activity))
        controller.pause().stop().destroy()
    }
    @Test fun interactionQueuesReturnAndStopCancelsTheQueuedAction() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup();val activity=controller.get()
        val live=MainActivity::class.java.getDeclaredField("liveAttention").apply{isAccessible=true}.get(activity) as com.milo.core.LiveAttention
        live.update(0f,0f,1000,com.milo.core.Drive(),false,true,true,true,true,1000)
        live.update(0f,0f,14000,com.milo.core.Drive(),false,true,true,true,true,14000)
        assertTrue(live.active)
        var called=false
        val hold=MainActivity::class.java.getDeclaredField("liveHoldUntil").apply{isAccessible=true};hold.setLong(activity,50000L)
        val wake=MainActivity::class.java.getDeclaredMethod("wakeForInteraction",Function0::class.java).apply{isAccessible=true}
        assertEquals(true,wake.invoke(activity,{called=true}))
        assertEquals(0L,hold.getLong(activity))
        assertEquals(com.milo.core.LiveAttention.Phase.RETURN,live.phase);assertFalse(called)
        children(activity.window.decorView).filterIsInstance<Button>().first{it.text.toString()=="Stop"}.performClick()
        assertFalse(live.active);assertFalse(called)
        assertNull(MainActivity::class.java.getDeclaredField("afterWake").apply{isAccessible=true}.get(activity))
        controller.pause().stop().destroy()
    }
    @Test fun completedExplicitTurnHoldsItsPoseBeforeLiveResumes() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup();val activity=controller.get()
        val sketch=MainActivity::class.java.getDeclaredField("sketch").apply{isAccessible=true}.get(activity) as com.milo.core.SketchSequence
        sketch.startDirection(com.milo.core.TableAction.LEFT,0f,0f,1000)
        sketch.update(0f,true,false,true,true,2000,-30f);sketch.update(0f,true,false,true,true,2400,-30f)
        MainActivity::class.java.getDeclaredMethod("finishSketch",Boolean::class.javaPrimitiveType!!).apply{isAccessible=true}.invoke(activity,true)
        val hold=MainActivity::class.java.getDeclaredField("liveHoldUntil").apply{isAccessible=true}.getLong(activity)
        assertTrue(hold>=SystemClock.elapsedRealtime()+29000L)
        controller.pause().stop().destroy()
    }
    @Test fun explicitFaceFollowKeepsCameraFastBeyondIdleWindow() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=controller.get()
        fun field(name:String)=MainActivity::class.java.getDeclaredField(name).apply{isAccessible=true}
        field("cameraOn").setBoolean(activity,true)
        val follow=children(activity.window.decorView).filterIsInstance<Switch>().first{it.text.toString()=="Follow face"}
        follow.isChecked=true
        field("idleFaceCheckUntil").setLong(activity,SystemClock.elapsedRealtime()+500L)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        val camera=field("camera").get(activity) as CameraController
        assertEquals(50L,camera.intervalMs)
        assertEquals(0L,field("idleFaceCheckUntil").getLong(activity))
        controller.pause().stop().destroy()
    }
    @Test fun typedVagueRequestAsksAndYesStillRequiresCalibration() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=controller.get()
        if(BuildConfig.VIDEO_DEMO||BuildConfig.PRODUCTION)MainActivity::class.java.getDeclaredField("openAi").apply{isAccessible=true}.set(activity,
            OpenAiConversation { """{"output":[{"content":[{"type":"output_text","text":"<where_check> Are you showing something on the table? <curious>"}]}]}""" })
        val submit=MainActivity::class.java.getDeclaredMethod("answer",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}
        submit.invoke(activity,"here you can see",null)
        if(BuildConfig.VIDEO_DEMO||BuildConfig.PRODUCTION){
            val worker=MainActivity::class.java.getDeclaredField("worker").apply{isAccessible=true}.get(activity) as java.util.concurrent.ExecutorService
            worker.submit{}.get(5,java.util.concurrent.TimeUnit.SECONDS)
            shadowOf(Looper.getMainLooper()).idle()
        }
        val views=children(activity.window.decorView)
        if(BuildConfig.PRODUCTION){
            val dialogue=field("tableDialogue").get(activity) as com.milo.core.TableDialogue
            assertFalse(dialogue.awaitingConfirmation)
            assertFalse(views.filterIsInstance<TextView>().any{it.text.toString()==com.milo.core.TableDialogue.QUESTION})
            controller.pause().stop().destroy();return
        }
        assertTrue(views.filterIsInstance<TextView>().any{it.text.toString()==com.milo.core.TableDialogue.QUESTION})
        submit.invoke(activity,"yes",null)
        assertTrue(views.filterIsInstance<TextView>().any{it.text.toString()=="Connect, mark rest, and calibrate before taking a sketch photo"})
        controller.pause().stop().destroy()
    }
    @Test fun productionTableRequestsStartOneDownwardViewAndRestoreFollowingWithoutAnApiRoundTrip(){
        org.junit.Assume.assumeTrue(BuildConfig.PRODUCTION)
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get();var calls=0
        shadowOf(org.robolectric.RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.CAMERA)
        field("openAi").set(a,OpenAiConversation{calls++;error("Clear commands must route locally")})
        val submit=MainActivity::class.java.getDeclaredMethod("answer",String::class.java,Int::class.javaObjectType).apply{isAccessible=true}
        val finish=MainActivity::class.java.getDeclaredMethod("finishSketch",Boolean::class.javaPrimitiveType).apply{isAccessible=true}
        val follow=field("follow").get(a) as Switch
        for((index,words) in listOf("look on the table","look at the right side of my desk","look down","look at my sketch").withIndex()){
            arm(a);field("connectedSession").setLong(a,7L)
            val wasFollowing=index%2==0;follow.isChecked=wasFollowing
            submit.invoke(a,words,null)
            (field("worker").get(a) as java.util.concurrent.ExecutorService).submit{}.get(5,java.util.concurrent.TimeUnit.SECONDS)
            shadowOf(Looper.getMainLooper()).idle()
            val sequence=field("sketch").get(a) as com.milo.core.SketchSequence
            assertTrue(sequence.active);assertFalse(field("adaptiveLook").getBoolean(a))
            assertEquals(70f,sequence.targetPitch,0f);assertEquals(0f,sequence.targetYaw,0f)
            assertEquals(1,sequence.photoCount);assertFalse(follow.isChecked)
            finish.invoke(a,true)
            assertEquals(wasFollowing,follow.isChecked)
        }
        assertEquals(0,calls);c.pause().stop().destroy()
    }
    @Test fun tableCaptureKeepsExclusiveMotionAndFrontCameraPausedUntilHomeThenReacquiresFace(){
        org.junit.Assume.assumeTrue(BuildConfig.PRODUCTION)
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        shadowOf(org.robolectric.RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.CAMERA)
        arm(a);field("connectedSession").setLong(a,7L)
        val tracking=field("tracking").get(a) as com.milo.core.TrackingController
        tracking.setRestMarker(com.milo.core.FaceTarget(1,0f,0f,.2f,SystemClock.elapsedRealtime()))
        assertTrue(tracking.setCameraResponse(.2f,0f,0f,.2f))
        val follow=field("follow").get(a) as Switch;follow.isChecked=true
        field("cameraOn").setBoolean(a,true)
        val camera=field("camera").get(a) as CameraController
        val generation=CameraController::class.java.getDeclaredField("generation").apply{isAccessible=true}
        val start=MainActivity::class.java.getDeclaredMethod("startSketch",String::class.java,Int::class.javaObjectType,Boolean::class.javaPrimitiveType,com.milo.core.TableAction::class.java).apply{isAccessible=true}
        val restore=MainActivity::class.java.getDeclaredMethod("restoreSketchCamera").apply{isAccessible=true}
        start.invoke(a,"look down at my sketch",null,false,com.milo.core.TableAction.LOOK)
        assertTrue(field("observationOwnsMotion").getBoolean(a));assertFalse(follow.isChecked)
        assertFalse(field("cameraOn").getBoolean(a))
        assertFalse((field("sketchRear").get(a) as Switch).isChecked)
        val pausedGeneration=generation.getInt(camera)
        fun strayFace(){camera.onFaces(listOf(com.milo.core.FaceTarget(1,.8f,-.8f,.2f,SystemClock.elapsedRealtime())))}
        strayFace();assertNull(field("target").get(a))
        MainActivity::class.java.getDeclaredMethod("productionActivity").apply{isAccessible=true}.invoke(a)
        follow.isChecked=true;assertFalse(follow.isChecked)
        val sequence=field("sketch").get(a) as com.milo.core.SketchSequence
        val now=SystemClock.elapsedRealtime()
        sequence.update(70f,true,false,true,true,now+100)
        sequence.update(70f,true,false,true,true,now+600)
        sequence.update(70f,true,false,true,true,now+700)
        sequence.update(70f,true,false,true,true,now+1500)
        sequence.photoReady(now+1600)
        assertEquals(com.milo.core.SketchSequence.Phase.WAIT_REPLY,sequence.phase)
        restore.invoke(a);assertEquals(pausedGeneration,generation.getInt(camera))
        var commanded=com.milo.core.Drive(1f,1f)
        field("gimbal").set(a,object:com.milo.core.GimbalController{
            override val state=com.milo.core.GimbalState(connected=true,session=7L)
            override fun connect(){};override fun disconnect(){};override fun stop(){}
            override fun center(){};override fun drive(command:com.milo.core.Drive){commanded=command}
        })
        val gyro=field("gyro").get(a)
        GyroMotionMonitor::class.java.getDeclaredField("pitchDegrees").apply{isAccessible=true}.setFloat(gyro,70f)
        GyroMotionMonitor::class.java.getDeclaredField("lastSampleMs").apply{isAccessible=true}.setLong(gyro,SystemClock.elapsedRealtime())
        val head=field("headPerformance").get(a) as com.milo.core.HeadPerformance
        assertTrue(head.start(com.milo.core.HeadAct.SHAKE,0f,70f,SystemClock.elapsedRealtime(),fast=true,maxPitch=70f))
        (field("loop").get(a) as Runnable).run()
        assertEquals("A competing gesture must not drive away from the table",com.milo.core.Drive(),commanded)
        head.cancel()
        sequence.replyReady(now+1700);restore.invoke(a);strayFace()
        assertFalse(field("cameraOn").getBoolean(a));assertNull(field("target").get(a))
        sequence.speechFinished(now+2000);restore.invoke(a)
        assertEquals(com.milo.core.SketchSequence.Phase.RETURN,sequence.phase)
        assertEquals(pausedGeneration,generation.getInt(camera));assertFalse(follow.isChecked)
        sequence.update(0f,true,false,true,true,now+2100)
        sequence.update(0f,true,false,true,true,now+2600)
        assertEquals(com.milo.core.SketchSequence.Phase.DONE,sequence.phase)
        MainActivity::class.java.getDeclaredMethod("finishSketch",Boolean::class.javaPrimitiveType).apply{isAccessible=true}.invoke(a,true)
        assertFalse(field("observationOwnsMotion").getBoolean(a));assertTrue(follow.isChecked)
        assertTrue(field("cameraOn").getBoolean(a));assertTrue(generation.getInt(camera)>pausedGeneration)
        strayFace();assertNotNull(field("target").get(a))
        c.pause().stop().destroy()
    }
    @Test fun connectedButUncalibratedBlocksButtonsEmotionsAndAutomaticMovement() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=controller.get()
        var driveCommands=0;var centers=0
        val fake=object:com.milo.core.GimbalController {
            override val state=com.milo.core.GimbalState(connected=true,session=7L)
            override fun connect(){}
            override fun disconnect(){}
            override fun stop(){}
            override fun center(){centers++}
            override fun drive(command:com.milo.core.Drive){driveCommands++}
        }
        MainActivity::class.java.getDeclaredField("gimbal").apply{isAccessible=true}.set(activity,fake)
        val views=children(activity.window.decorView)
        listOf("Center","Left","Right","Up","Down","Happy","Excited","Sad").forEach { label ->
            views.filterIsInstance<Button>().first{it.text.toString()==label}.performClick()
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3))
        assertEquals(0,centers);assertEquals(0,driveCommands)
        controller.pause().stop().destroy()
    }
    private fun children(v: View): List<View> = listOf(v) + if(v is ViewGroup) (0 until v.childCount).flatMap { children(v.getChildAt(it)) } else emptyList()
    @Test fun simulatorLaunchesAndStopsWithoutCameraPermission() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=controller.get()
        val views=children(activity.window.decorView)
        val face=views.filterIsInstance<RobotView>().single()
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT,face.layoutParams.width)
        assertEquals(ViewGroup.LayoutParams.MATCH_PARENT,face.layoutParams.height)
        val controls=views.filterIsInstance<ScrollView>().single { it.tag=="milo-controls" }
        assertEquals(View.GONE,controls.visibility)
        views.filterIsInstance<Button>().first{it.contentDescription=="Milo controls"}.performClick()
        assertEquals(View.VISIBLE,controls.visibility)
        fun tap(text: String) = views.filterIsInstance<Button>().first { it.text.toString()==text }.performClick()
        assertTrue(views.filterIsInstance<TextView>().any { it.text.toString()=="Ready" })
        tap("Left")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2000))
        tap("Stop")
        assertTrue(views.filterIsInstance<TextView>().any { it.text.toString()=="Motion stopped" })
        assertTrue(views.filterIsInstance<Switch>().filter{it.text.toString()=="Follow face"}.none { it.isChecked })
        controller.pause().stop().destroy()
    }
    @Test fun leavingAppDisconnectsAndDoesNotAutoResumeMotion() {
        val c=Robolectric.buildActivity(MainActivity::class.java).setup()
        val views=children(c.get().window.decorView)
        views.filterIsInstance<Button>().first { it.text=="Connect" }.performClick()
        c.pause().stop().restart().start().resume()
        assertTrue(views.filterIsInstance<Button>().any { it.text=="Connect" })
        assertTrue(views.filterIsInstance<Switch>().filter{it.text.toString()=="Follow face"}.none { it.isChecked })
        c.pause().stop().destroy()
    }
}

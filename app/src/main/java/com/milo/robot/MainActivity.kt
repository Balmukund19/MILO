package com.milo.robot

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.milo.core.*
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity:ComponentActivity() {
 private val conversational=BuildConfig.VIDEO_DEMO||BuildConfig.PRODUCTION
 private val presence=ProductionPresence()
 private val echoGuard=SpeechEchoGuard()
 private val sceneMemory=SceneMemory()
 private var observationNotes=""
 private var productionThinking=false
 private val thinkingFaces=ThinkingFaces()
 private var productionGoodbye=false
 private var productionReplyUntil=0L
 private var storyMood:FaceEmotion?=null
 private var thinkingSounds:ThinkingSounds?=null
 private val affirmations=ArrayDeque<HeadAct>()
 private lateinit var gimbal:GimbalController; private var hardwareReady=false; private val tracking=TrackingController(); private val selector=FaceSelector(); private val visualTracker=FastVisualBoxTracker(); private val attention=AttentionController(); private val arbiter=GimbalArbiter(); private val handler=Handler(Looper.getMainLooper())
 private lateinit var face:RobotView; private lateinit var preview:PreviewView; private lateinit var status:TextView; private lateinit var diagnostics:TextView; private lateinit var callButton:Button; private lateinit var follow:Switch; private lateinit var camera:CameraController
 private val worker=Executors.newSingleThreadExecutor(); private val openAi=OpenAiConversation(); private val turns=mutableListOf<Pair<String,String>>(); private lateinit var microphone:AndroidSpeechInput; private val tableDialogue=TableDialogue(); private var listening=false; private var listenEpoch=0; private var listeningRetry:Runnable?=null; private var inputEpoch=0; private lateinit var speech:MiloSpeechPlayer; private var resumeCallAfterSpeech:Int?=null; private lateinit var controls:ScrollView; private var expressionOverrideUntil=0L
 private lateinit var motionLibrary:CapturedMotionLibrary; private lateinit var motionPlayer:CapturedMotionPlayer; private var nextIdleFaceCheck=0L; private var idleFaceCheckUntil=0L; private var idleFaceFoundAt=0L
 private val diagnosticLines=ArrayDeque<String>()
 private var cameraExpression="Neutral"; private var cameraExpressionSince=0L
 private var target:FaceTarget?=null; private var cameraOn=false; private var callActive=false; private var callGeneration=0; private var manual=Drive(); private var manualUntil=0L; private var speed=.12f; private var lastTick=0L; private var searchStarted=0L; private val calibrator=GimbalCameraCalibrator(); private lateinit var gyro:GyroMotionMonitor
 private val mint=Color.rgb(142,240,200)
 private lateinit var voiceStatus:TextView
 private lateinit var micLevel:ProgressBar
 private val motionSession=MotionSession()
 private val sketch=SketchSequence()
 private val sleepy=SleepyIdle()
 private val liveAttention=LiveAttention()
 private lateinit var liveMode:Switch
 private var liveHoldUntil=0L
 private var nextNap=0L
 private var afterWake:(()->Unit)?=null
 private var recentPhoto:ByteArray?=null
 private var recentPhotoAt=0L
 private var connectedSession=-1L
 private var downMotorSign=1f
 @Volatile private var sketchToken=0
 private var sketchCallId:Int?=null
 private var sketchWords=""
 private var frontPhoto=false
 private var visualAction=TableAction.LOOK
 private val visualPhotos=mutableListOf<ByteArray>()
 private val exploration=VisualExploration()
 private var adaptiveLook=false
 private var explorationLimit=37.5f
 private var explorationPartner=""
 private var restoreFollow=false
 @Volatile private var observationOwnsMotion=false
 private val video=VideoDemoSession()
 private val headPerformance=HeadPerformance()
 private var headCue=-1
 private var headCallId:Int?=null
 private var bedtimeNext:Runnable?=null
 private var spokenDemoStory=DemoStory.CHAT
 private var visualDemoTurn:DemoTurn?=null
 private var manualRestoreFollow:Boolean?=null
 private var calibrationWait:Runnable?=null
 private var restoreCamera=false
 private var restoreInterval=83L
 private lateinit var sketchLimit:EditText
 private lateinit var sketchRear:Switch
 private var capturePhoto:(Boolean,(Result<ByteArray>)->Unit)->Unit={rear,done->camera.takeSketchPhoto(rear,done)}
 private val micPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()){if(it)toggleCall() else show("Microphone permission is needed")}
 private val camPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()){if(it)startCamera() else show("Camera permission is needed")}
 private val btPermission=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){if(it.values.all{a->a})connectNow()else show("Bluetooth permission is needed")}
 override fun onCreate(b:Bundle?){
  super.onCreate(b)
  openAi.deviceInfo={DeviceHardware.describe(applicationContext)}
  gimbal=SimulatedGimbalController();gyro=GyroMotionMonitor(this);microphone=AndroidSpeechInput(this)
  motionLibrary=CapturedMotionLibrary(this);motionPlayer=CapturedMotionPlayer(motionLibrary)
  getPreferences(MODE_PRIVATE).takeIf{it.getBoolean("rest_marked",false)}?.let{tracking.restoreRestMarker(it.getFloat("rest_x",0f),it.getFloat("rest_y",0f))}
  WindowCompat.setDecorFitsSystemWindows(window,false)
  window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  hideSystemBars()
  val screen=FrameLayout(this)
  face=RobotView(this).apply{
   setOnClickListener{toggleCall()}
   setOnLongClickListener{toggleControls();true}
   contentDescription="Milo face. Tap to call Milo. Hold for controls."
  }
  screen.addView(face,FrameLayout.LayoutParams(-1,-1))
  val voicePanel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(4),dp(16),dp(4));setBackgroundColor(Color.argb(210,38,38,38))}
  voiceStatus=text("Tap face to talk",14,mint).apply{gravity=Gravity.CENTER;accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE}
  micLevel=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;visibility=View.GONE;contentDescription="Microphone input level";progressTintList=android.content.res.ColorStateList.valueOf(mint)}
  voicePanel.addView(voiceStatus);voicePanel.addView(micLevel,LinearLayout.LayoutParams(-1,dp(6)))
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(30),dp(16),dp(24))}
  controls=ScrollView(this).apply{tag="milo-controls";setBackgroundColor(Color.rgb(38,38,38));visibility=View.GONE;addView(root)}
  screen.addView(controls,FrameLayout.LayoutParams(minOf(resources.displayMetrics.widthPixels,dp(420)),-1,Gravity.END))
  val menu=button("☰"){toggleControls()}.apply{contentDescription="Milo controls";textSize=22f;setTextColor(Color.rgb(89,66,49));setBackgroundColor(Color.TRANSPARENT)}
  screen.addView(menu,FrameLayout.LayoutParams(dp(56),dp(56),Gravity.BOTTOM or Gravity.START).apply{leftMargin=dp(12);bottomMargin=dp(16)})
  setContentView(screen)
  row(root){addView(button("Face"){controls.visibility=View.GONE},weight());callButton=button("Call Milo"){toggleCall()};addView(callButton,weight())}
  root.addView(voicePanel,LinearLayout.LayoutParams(-1,-2))
  status=text("Ready",14,mint);root.addView(status)
  speech=MiloSpeechPlayer(this,face.speechAnimation,::logLine,{ beat->
   if(BuildConfig.PRODUCTION)storyMood=if(spokenDemoStory in setOf(DemoStory.SHORT,DemoStory.LONG,DemoStory.BEDTIME))beat.emotion else null
   face.expression=beat.emotion.label;productionReplyUntil=SystemClock.elapsedRealtime()+2500L
   if(BuildConfig.PRODUCTION)echoGuard.remember(beat.text,SystemClock.elapsedRealtime())
   if(!BuildConfig.PRODUCTION && motionSession.calibrated && !headPerformance.active && (!sketch.active || (!adaptiveLook&&visualAction==TableAction.LOOK&&sketch.phase==SketchSequence.Phase.SPEAK))) capturedReplyMotion(beat.text)?.let{arbiter.cancel();manualUntil=0L;motionPlayer.play(it,SystemClock.elapsedRealtime())} ?: run { motionPlayer.stop();emotion(beat.emotion.key) }
  },{
   motionPlayer.stop()
   if(BuildConfig.PRODUCTION)echoGuard.finished(SystemClock.elapsedRealtime())
   if(BuildConfig.PRODUCTION&&productionGoodbye){productionGoodbye=false;presence.sleep(SystemClock.elapsedRealtime());face.expression="Drowsy";follow.isChecked=false;stopListening();if(callActive)scheduleListening(80);return@MiloSpeechPlayer}
   if(BuildConfig.PRODUCTION&&spokenDemoStory==DemoStory.LONG)storyMood=null
   if(conversational)stopListening()
   if(conversational&&headPerformance.active&&headPerformance.synchronizedSpeech){
    stopListening()
    if(speech.lastSucceeded){headPerformance.voiceFinished();if(callActive)listenForSpeechStop()}
    else {headPerformance.cancel();gimbal.stop();if(callActive)scheduleListening(80)}
    return@MiloSpeechPlayer
   }
   if(conversational&&!speech.lastSucceeded){storyMood=null;video.stopStory();cancelBedtimeTimer()}
   if(conversational&&speech.lastSucceeded&&spokenDemoStory==DemoStory.BEDTIME){video.spokenSection();spokenDemoStory=DemoStory.CHAT}
   if(sketch.phase==SketchSequence.Phase.SPEAK){arbiter.cancel();manualUntil=0L;sketch.speechFinished(SystemClock.elapsedRealtime());if(adaptiveLook&&callActive)listenForSpeechStop();voiceState(if(frontPhoto)"Photo response finished" else "Returning to previous position");show(if(frontPhoto)"Photo response finished" else "Returning to the previous position");return@MiloSpeechPlayer}
   if(!callActive){nextIdleFaceCheck=SystemClock.elapsedRealtime()+500L;if(cameraOn)camera.intervalMs=83L}
   if(conversational&&video.bedtime){stopListening();queueBedtimeSection()}
   else if(callActive&&resumeCallAfterSpeech==callGeneration)scheduleListening(80)
   else voiceState(if(callActive)"Mic paused" else "Tap face to talk")
  })
  if(BuildConfig.PRODUCTION){thinkingSounds=ThinkingSounds(this,face.speechAnimation);speech.onWord={word->if(affirmations.size<8)affirmations.addLast(if(word in setOf("yes","yeah","yep"))HeadAct.NOD else HeadAct.SHAKE)}}
  speech.onStarted={if(headPerformance.active&&headPerformance.synchronizedSpeech)headPerformance.voiceStarted()}
  row(root){
   addView(button("Voice test"){controls.visibility=View.GONE;speak("Hello! I am Milo. My eyes can follow you, and my mouth moves with my voice.")},weight())
   addView(button("Story test"){controls.visibility=View.GONE;speakBeats(SpeechScript.parse("What is hiding behind that tiny door? <curious> Milo waited. The door began to open. <suspense> A little bunny hopped out! <excited> They both laughed and became friends. <giggling> Then they curled up under the stars. <calm>"))},weight())
  }
  row(root){addView(button("Stop voice"){speech.stop();if(callActive)endCall()else{motionPlayer.stop();idleFaceCheckUntil=0L;idleFaceFoundAt=0L;nextIdleFaceCheck=SystemClock.elapsedRealtime()+500L;if(cameraOn)camera.intervalMs=83L}},weight());addView(button("Clear log"){clearDiagnostics()},weight())}
  diagnostics=text("Ready",11,Color.LTGRAY).apply{typeface=android.graphics.Typeface.MONOSPACE;setBackgroundColor(Color.rgb(28,28,28));setPadding(dp(10),dp(8),dp(10),dp(8));maxLines=8};root.addView(diagnostics)
  row(root){addView(button("Connect"){connect()},weight());addView(button("Stop"){stopAll();show("Motion stopped")},weight());addView(button("Center"){if(motionSession.calibrated&&!sketch.active){cancelSleep();gimbal.stop();gimbal.center();show("Center command sent")}else show("Calibrate before moving the gimbal")},weight())}
  root.addView(SeekBar(this).apply{max=25;progress=13;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(a:SeekBar?,p:Int,u:Boolean){speed=(p+5)/100f};override fun onStartTrackingTouch(a:SeekBar?){};override fun onStopTrackingTouch(a:SeekBar?){}})})
  row(root){listOf("Left" to Drive(-1f,0f),"Right" to Drive(1f,0f),"Up" to Drive(0f,-1f),"Down" to Drive(0f,1f)).forEach{(n,d)->addView(button(n){if(!motionSession.calibrated||sketch.active)show("Calibrate before moving the gimbal")else{cancelSleep();if(manualRestoreFollow==null)manualRestoreFollow=follow.isChecked;follow.isChecked=false;manual=d;manualUntil=SystemClock.elapsedRealtime()+525}},weight())}}
  follow=Switch(this).apply{text="Follow face";setTextColor(Color.WHITE);setOnCheckedChangeListener{_,on->if(on&&observationOwnsMotion){isChecked=false;show("Face follow paused until the requested look finishes");return@setOnCheckedChangeListener};if(on){if(BuildConfig.PRODUCTION&&sleepy.active){presence.engage(SystemClock.elapsedRealtime());sleepy.wake(SystemClock.elapsedRealtime())}else cancelSleep();idleFaceCheckUntil=0L};if(cameraOn)camera.intervalMs=if(on)50L else 83L;tracking.reset();if(on)show(when{!tracking.hasRestMarker->"Mark rest position first.";!tracking.calibrated->"Calibrate movement first.";else->"Following face continuously"})}}
  root.addView(follow)
  liveMode=Switch(this).apply{text="Live behavior";setTextColor(Color.WHITE);isChecked=true;setOnCheckedChangeListener{_,_->cancelSleep();tracking.reset();if(cameraOn)camera.intervalMs=50L}}
  root.addView(liveMode);root.addView(button("Camera"){if(cameraOn)stopCamera()else if(ContextCompat.checkSelfPermission(this@MainActivity,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)startCamera()else camPermission.launch(Manifest.permission.CAMERA)})
  if(BuildConfig.VIDEO_DEMO){
   root.addView(text("Milo Video Demo",18,mint))
   root.addView(Switch(this).apply{text="Actor mode";setTextColor(Color.WHITE);isChecked=getPreferences(MODE_PRIVATE).getBoolean("actor_mode",false);video.actorMode(isChecked);setOnCheckedChangeListener{_,on->stopVideoPerformance();video.actorMode(on);getPreferences(MODE_PRIVATE).edit().putBoolean("actor_mode",on).apply();show(if(on)"Actor mode ready · say Milo action" else "Actor mode off")}})
   root.addView(button("Start interview take"){if(video.actor)answer("Milo action",if(callActive)callGeneration else null)else show("Turn on Actor mode first")})
   root.addView(button("Stop story / cut"){stopVideoPerformance()})
  }
  preview=PreviewView(this).apply{visibility=View.GONE;scaleType=PreviewView.ScaleType.FIT_CENTER}
  root.addView(preview,LinearLayout.LayoutParams(-1,dp(200)))
  FaceEmotion.entries.chunked(3).forEach{ moods->row(root){moods.forEach{mood->addView(button(mood.label){expressionOverrideUntil=SystemClock.elapsedRealtime()+10000;face.expression=mood.label;emotion(mood.key);controls.visibility=View.GONE},weight())}}}
  root.addView(button("Mark rest"){markRestPosition()});root.addView(button("Calibrate"){startCalibration()})
  root.addView(text("Sketch photo: pauses tracking and sends one photo to OpenAI.",12))
  sketchRear=Switch(this).apply{text="Use rear camera for sketches";isChecked=false;setTextColor(Color.WHITE)};if(!BuildConfig.PRODUCTION)root.addView(sketchRear)
  root.addView(text("Safe down travel from calibrated rest (0–80°)",12))
  sketchLimit=EditText(this).apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER;setTextColor(Color.WHITE);setText("70")};root.addView(sketchLimit)
  val command=EditText(this).apply{hint="Type a command: look at my sketch";setTextColor(Color.WHITE);setHintTextColor(Color.GRAY)};root.addView(command)
  root.addView(button("Send command"){val words=command.text.toString();if(words.isNotBlank())answer(words,if(callActive)callGeneration else null)})
  onBackPressedDispatcher.addCallback(this,object:OnBackPressedCallback(true){override fun handleOnBackPressed(){if(controls.visibility==View.VISIBLE)controls.visibility=View.GONE else{isEnabled=false;onBackPressedDispatcher.onBackPressed()}}})
  camera=CameraController(this,this).apply{onFaces=faces@{ faces ->
   if(observationOwnsMotion)return@faces
   // ML Kit can briefly emit an empty frame while the face is still visible.
   // Do not discard a good lock until the main loop's loss timeout expires.
   val now=SystemClock.elapsedRealtime()
    selector.select(faces,now,gyro.isMoving(now))?.let { selected ->
     target=selected;visualTracker.observe(selected,now)
     if(!callActive&&idleFaceCheckUntil>now&&idleFaceFoundAt==0L) {
      idleFaceFoundAt=now;idleFaceCheckUntil=now+15_000L
      show("Idle face found · centering before Live movement")
     }
    }
  };onExpression={e->runOnUiThread{
   val now=SystemClock.elapsedRealtime()
   if(e!=cameraExpression){cameraExpression=e;cameraExpressionSince=now}
   if(!observationOwnsMotion&&!BuildConfig.PRODUCTION&&target!=null&&!callActive&&!speech.active&&!sleepy.active&&now>expressionOverrideUntil&&now-cameraExpressionSince>450){face.expression=e;face.invalidate()}
  }};onStatus=::show;onError=::show}
  nextIdleFaceCheck=SystemClock.elapsedRealtime()+500L
  if(BuildConfig.PRODUCTION){presence.sleep(SystemClock.elapsedRealtime(),true);face.expression="Dozing";handler.post{startProductionStandby()}}
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)startCamera() else camPermission.launch(Manifest.permission.CAMERA)
  }
  private fun connect(){val m=if(Build.VERSION.SDK_INT>=31)listOf(Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN).filter{ContextCompat.checkSelfPermission(this,it)!=PackageManager.PERMISSION_GRANTED}else emptyList();if(m.isEmpty())connectNow()else btPermission.launch(m.toTypedArray())}
 private fun connectNow(){
  if(!hardwareReady){
   val physical=runCatching{HardwareEntry.createGimbal(this)}.onFailure{show("Hardware setup failed: ${it.javaClass.simpleName}")}.getOrNull() ?: return
   gimbal=physical;hardwareReady=true
  }
  resetCalibration();HardwareEntry.setMotorControl(gimbal,false);gimbal.connect();show(HardwareEntry.connectingText+" · movement locked until calibration")
 }
 private fun markRestPosition(){val f=target;val now=SystemClock.elapsedRealtime();if(f==null||now-f.timeMs>350L){show("Keep the primary face visible, then mark its rest position.");return};resetCalibration();tracking.setRestMarker(f);getPreferences(MODE_PRIVATE).edit().putBoolean("rest_marked",true).putFloat("rest_x",f.x).putFloat("rest_y",f.y).apply();show("Primary face marked. This is Milo's resting view; now calibrate movement.")}
 private fun startCalibration(){
  if(!gimbal.state.connected){show("Connect Osmo before calibration");return}
  if(!tracking.hasRestMarker){show("Mark the primary face position before calibration.");return}
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){show("Allow camera permission before calibration");return}
  // Release table-camera ownership before waiting for a fresh front-camera face.
  inputEpoch++;stopListening();speech.stop();affirmations.clear();resetCalibration();follow.isChecked=false
  if(!cameraOn)startCamera()
  camera.intervalMs=50L
  val session=gimbal.state.session;val deadline=SystemClock.elapsedRealtime()+4000L
  val wait=object:Runnable{override fun run(){
   if(calibrationWait!==this)return
   val now=SystemClock.elapsedRealtime()
   if(!gimbal.state.connected||gimbal.state.session!=session){calibrationWait=null;show("Reconnect Osmo before calibration");if(callActive)scheduleListening(80);return}
   val face=target?.takeIf{now-it.timeMs in 0L..350L}
   if(face!=null&&gyro.fresh){
    calibrationWait=null;connectedSession=session;manual=Drive()
    motionSession.beginCalibration();gyro.beginCalibration()
    // Rebase travel to this calibration pose after fresh face and sensor checks.
    HardwareEntry.reportAngles(gimbal,0f,0f,37.5f)
    HardwareEntry.setMotorControl(gimbal,true);calibrator.start(face,now)
    show("Calibrating movement: Milo is learning physical left, right, up and down")
   }else if(now>=deadline){
    calibrationWait=null;show(if(face==null)"Calibration needs your face in the front camera. Keep still and try again."else "Calibration needs fresh gyroscope readings. Keep the phone awake and try again.")
    if(callActive)scheduleListening(80)
   }else{
    show(if(face==null)"Preparing calibration: waiting for your face in the front camera"else "Preparing calibration: waiting for fresh gyroscope readings")
    handler.postDelayed(this,100L)
   }
  }}
  calibrationWait=wait;wait.run()
 }
  private fun startCamera(){cameraOn=true;camera.intervalMs=83L;if(!callActive)nextIdleFaceCheck=SystemClock.elapsedRealtime();preview.visibility=View.VISIBLE;camera.start(preview);show("Camera active · looking for a face")};private fun stopCamera(){cancelSleep();cancelSketch(false);camera.stop();cameraOn=false;preview.visibility=View.GONE;target=null;visualTracker.reset();tracking.reset();gimbal.stop();show("Camera stopped")}
 private fun toggleCall(){
  if(!callActive&&wakeForInteraction{toggleCall()})return
  if(sketch.active){cancelSketch(false);gimbal.stop()}
  if(callActive){endCall();return}
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){micPermission.launch(Manifest.permission.RECORD_AUDIO);return}
   speech.stop();tableDialogue.clear();inputEpoch++;callActive=true;callGeneration++;motionPlayer.stop();idleFaceCheckUntil=0L;nextIdleFaceCheck=SystemClock.elapsedRealtime()+30_000L;if(cameraOn)camera.intervalMs=83L;callButton.text="End call";controls.visibility=View.GONE;show("Call connected");if(!cameraOn&&ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)startCamera();listenForCall()
 }
 private fun endCall(){
  productionGoodbye=false
  storyMood=null;stopThinking();affirmations.clear();if(BuildConfig.PRODUCTION)presence.sleep(SystemClock.elapsedRealtime())
  if(conversational){cancelBedtimeTimer();storyMood=null;video.stop();headPerformance.cancel()}
  cancelSketch(false)
  sceneMemory.clear();callActive=false;callGeneration++;inputEpoch++;recentPhoto=null;tableDialogue.reset();resumeCallAfterSpeech=null;stopListening();speech.stop();idleFaceCheckUntil=0L;idleFaceFoundAt=0L;nextIdleFaceCheck=SystemClock.elapsedRealtime()+500L;if(cameraOn)camera.intervalMs=83L;face.invalidate();if(::callButton.isInitialized)callButton.text="Call Milo";show("Call ended · centering before Live movement")
 }
 private fun stopListening(){
  listenEpoch++
  listeningRetry?.let{handler.removeCallbacks(it)};listeningRetry=null;microphone.stop();listening=false
  voiceState(if(callActive)"Thinking..." else "Tap face to talk")
 }
 private fun scheduleListening(delay:Long=80){
  voiceState("Mic paused - preparing to listen")
  listeningRetry?.let{handler.removeCallbacks(it)}
  val generation=callGeneration
  listeningRetry=Runnable{listeningRetry=null;if(callActive&&generation==callGeneration&&!speech.active&&!sketch.active)listenForCall()}.also{handler.postDelayed(it,delay)}
 }
 private fun listenForCall(){
  if(!callActive||listening||speech.active||sketch.active||calibrator.running||calibrationWait!=null)return
  val generation=callGeneration
  val recordingEpoch=++listenEpoch
  listening=true
  voiceState("Starting microphone...")
  microphone.start({message->show(message);voiceState(if(message=="Call: listening")"Listening" else message,message=="Call: listening")},{words->
   if(!callActive||generation!=callGeneration||recordingEpoch!=listenEpoch)return@start
   listening=false
   if(!meaningfulSpeech(words)){retryListening("Listening for words");return@start}
   if(BuildConfig.PRODUCTION&&echoGuard.matches(words,SystemClock.elapsedRealtime())){retryListening("Listening for you");return@start}
   show("Heard: $words");answer(words,generation)
  },{reason->if(callActive&&generation==callGeneration&&recordingEpoch==listenEpoch){listening=false;retryListening(reason)}},{level,detected->
   if(callActive&&generation==callGeneration&&recordingEpoch==listenEpoch){
    if(BuildConfig.PRODUCTION&&detected)productionActivity()
    voiceState(if(detected)"Hearing you..." else "Listening",true)
    micLevel.progress=((level+2f)/12f*100).toInt().coerceIn(0,100)
   }
  })
 }
 private fun retryListening(reason:String){show(reason);if(callActive){scheduleListening(if(reason=="ASR error 8")600 else 80);voiceState(reason+" - retrying")}}
 private fun answer(raw:String,generation:Int?){
  val recognized=if(BuildConfig.PRODUCTION)ProductionPresence.address(raw)else raw
  val s=if(BuildConfig.PRODUCTION)sceneMemory.confirmedRefresh(recognized)?:recognized else recognized
  if(BuildConfig.PRODUCTION&&ProductionPresence.goodbye(s)){sayProductionGoodbye();return}
  if(BuildConfig.PRODUCTION)productionGoodbye=false
  if(BuildConfig.PRODUCTION)productionActivity()
  if(conversational&&VideoDemoSession.stopRequest(s)){stopVideoPerformance();return}
  if(BuildConfig.PRODUCTION&&(VisualIntent.hearingCheck(s)||VisualIntent.seeingCheck(s))){answerSensoryCheck(s,generation);return}
  requestAnswer(s,generation,null)
 }
 private fun requestAnswer(s:String,generation:Int?,demoOverride:DemoTurn?){
  if(wakeForInteraction{requestAnswer(s,generation,demoOverride)})return
  if(sketch.active){show("Wait for the sketch sequence, or press Stop");return}
  stopListening()
  if(conversational)cancelBedtimeTimer()
  val baseTurn=if(conversational)(demoOverride?:video.turn(s)).copy(production=BuildConfig.PRODUCTION)else null
  if(BuildConfig.PRODUCTION&&(baseTurn?.story==DemoStory.CHAT||baseTurn?.context.isNullOrBlank()))storyMood=null
  val demoTurn=if(BuildConfig.PRODUCTION&&storyMood!=null&&baseTurn!=null)baseTurn.copy(context=baseTurn.context+"\nCurrent plot mood: ${storyMood!!.key}. Keep this mood through the continuation invitation and next section until an actual plot event changes it.")else baseTurn
  if(demoTurn?.story==DemoStory.OPENING){storyMood=null;video.stopStory();turns.clear();sceneMemory.clear();recentPhoto=null;tableDialogue.reset()}
  val epoch=++inputEpoch
  val awaitingLocation=tableDialogue.awaitingConfirmation
  val localAction=if(conversational&&!awaitingLocation)TableAction.NONE else tableDialogue.accept(s,SystemClock.elapsedRealtime())
  when(val action=if(conversational&&!awaitingLocation&&localAction!=TableAction.DECLINE)TableAction.NONE else localAction) {
   TableAction.LOOK->{startSketch(tableDialogue.request,generation);return}
   TableAction.FRONT->{startSketch(tableDialogue.request,generation,true);return}
   TableAction.BEHIND,TableAction.AROUND,TableAction.LEFT,TableAction.RIGHT,TableAction.UP,TableAction.DOWN->{startSketch(tableDialogue.request,generation,action=action);return}
   TableAction.ASK->{face.expression="Curious";show(TableDialogue.QUESTION);speak(TableDialogue.QUESTION,generation);return}
   TableAction.DECLINE->{show("Okay, staying here");speak("Okay, I will stay here.",generation);return}
   TableAction.NONE->Unit
  }
  val history=turns.toList()
  val rememberedScene=if(BuildConfig.PRODUCTION)sceneMemory.contextFor(s,SystemClock.elapsedRealtime()).orEmpty()else ""
  val followupPhoto=recentPhoto?.takeIf{!BuildConfig.PRODUCTION && SystemClock.elapsedRealtime()-recentPhotoAt<120_000L && Regex("(?i)\\b(yes|yeah|no|it|this|that|he|she|they|puppy|bunny)\\b").containsMatchIn(s)}
  val viewState=if(conversational&&(!BuildConfig.PRODUCTION||VisualIntent.freshView(s)))"Current request has a fresh observation budget of three views; budgets in earlier conversation are historical. No view captured for this request yet. Any attached image is from an earlier request, not a fresh observation. For a new visual request choose an observe action first. Current conversational partner: ${if(target!=null)"a face is tracked near front; address the partner as you when supported" else "not currently tracked; do not invent their position"}. Original forward pose is the user's conversational direction, not a known identity. Current calibrated angles: yaw ${gyro.yawDegrees}, pitch ${gyro.pitchDegrees}."else if(BuildConfig.PRODUCTION&&followupPhoto!=null)"This is a previously requested view. Answer the visual follow-up using it; no new capture is authorized."else ""
  show("GPT: thinking?");face.expression="Thinking";beginThinking()
  if(!BuildConfig.PRODUCTION&&motionSession.calibrated)motionPlayer.play("Thinking",SystemClock.elapsedRealtime(),loop=true)
  worker.execute {
   try {
    val reply=openAi.reply(s,history,followupPhoto,demo=demoTurn,observationContext=viewState,sceneContext=rememberedScene)
    runOnUiThread {
     if(epoch!=inputEpoch || (generation!=null&&(!callActive||generation!=callGeneration)))return@runOnUiThread
     finishThinking {
      if(epoch!=inputEpoch || (generation!=null&&(!callActive||generation!=callGeneration)))return@finishThinking
      if(BuildConfig.PRODUCTION&&rememberedScene.isNotBlank())sceneMemory.offerRefresh(s,reply.speech)
      if(conversational&&reply.look!=null){startObservation(s,generation,look=reply.look);return@finishThinking}
      if(reply.visualAction in setOf(TableAction.NONE,TableAction.ASK)){turns+=s to reply.speech;while(turns.size>3)turns.removeAt(0)}
      when(reply.visualAction) {
       TableAction.LOOK->{startSketch(s,generation);return@finishThinking}
       TableAction.FRONT->{startSketch(s,generation,true);return@finishThinking}
       TableAction.BEHIND,TableAction.AROUND,TableAction.LEFT,TableAction.RIGHT,TableAction.UP,TableAction.DOWN->{startSketch(s,generation,action=reply.visualAction);return@finishThinking}
       TableAction.ASK->{tableDialogue.askFor(s,SystemClock.elapsedRealtime());show(TableDialogue.QUESTION);face.expression="Curious";speak(TableDialogue.QUESTION,generation);return@finishThinking}
       else->Unit
      }
      face.expression=FaceEmotion.from(reply.emotion).label;face.invalidate();if(!BuildConfig.PRODUCTION){motion(reply.motion);emotion(reply.emotion)}
      if(conversational){
       if(!performHead(if(BuildConfig.PRODUCTION&&reply.head in setOf(HeadAct.NOD,HeadAct.SHAKE)&&SpokenAffirmations(reply.speech).cues.isNotEmpty())HeadAct.NONE else reply.head)){speak("I need my head calibrated before I can show you that.",generation);return@finishThinking}
       video.accept(s,reply.speech,reply.story);spokenDemoStory=reply.story
       if(headPerformance.active&&headPerformance.synchronizedSpeech){headCallId=generation;headCue=-1;speakHeadCue();return@finishThinking}
      }
      show("Milo: ${reply.speech}")
      speakBeats(reply.beats.ifEmpty{SpeechScript.plain(reply.speech,FaceEmotion.from(reply.emotion))},generation)
    }
    }
   }catch(e:Exception){runOnUiThread{if(epoch==inputEpoch&&(generation==null||(callActive&&generation==callGeneration))){stopThinking();if(conversational){storyMood=null;video.stopStory();cancelBedtimeTimer()};motionPlayer.stop();face.expression="Neutral";retryListening("Conversation failed: ${e.message}")}}}
  }
 }
 private fun resetCalibration(){
  calibrationWait?.let{handler.removeCallbacks(it)};calibrationWait=null
  headPerformance.cancel()
  manualRestoreFollow=null
  cancelSleep();HardwareEntry.setFastTravel(gimbal,false);cancelSketch(false);motionSession.reset();tracking.clearCalibration();calibrator.cancel();gyro.clearCalibration()
  arbiter.cancel();manual=Drive();manualUntil=0L;motionPlayer.stop()
  HardwareEntry.setMotorControl(gimbal,false);gimbal.stop()
 }
 private fun startSketch(words:String,callId:Int?,inFront:Boolean=false,action:TableAction=if(inFront)TableAction.FRONT else TableAction.LOOK)=startObservation(words,callId,inFront,action,null)
 private fun startObservation(words:String,callId:Int?,inFront:Boolean=false,action:TableAction=if(inFront)TableAction.FRONT else TableAction.LOOK,look:LookGoal?=null){
  if(wakeForInteraction{startObservation(words,callId,inFront,action,look)})return
  val stationary=if(look!=null)look.yaw==0f&&look.pitch==0f&&(!motionSession.calibrated||!gimbal.state.connected||!gyro.anglesReady)else action in setOf(TableAction.FRONT,TableAction.BEHIND)
  val directional=action in setOf(TableAction.LEFT,TableAction.RIGHT,TableAction.UP,TableAction.DOWN)
  fun reject(message:String){show(message);if(callId!=null&&callActive){if(!sketch.active&&!calibrator.running)speak(message,callId)else retryListening(message)}}
  if(sketch.active){reject("A sketch photo is already in progress");return}
  if(calibrator.running||calibrationWait!=null){reject("Finish calibration before taking a photo");return}
  if(!stationary&&(!gimbal.state.connected||!motionSession.calibrated)){reject("Connect, mark rest, and calibrate before taking a sketch photo");return}
  if(!stationary&&!gyro.anglesReady){reject("Angle sensor unavailable. Calibrate again before a sketch photo");return}
  if(!directional&&ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){reject("Allow camera permission using the Camera button first");return}
  val limit=if(action==TableAction.LOOK||look!=null)sketchLimit.text.toString().toFloatOrNull()else 37.5f
  if(!stationary&&(limit==null||limit !in 0f..80f)){reject("Set safe down travel between 0 and 80 degrees");return}
  if(!stationary&&(gyro.pitchDegrees>limit!! || gyro.pitchDegrees< -37.5f)){reject("Gimbal is outside the configured sketch travel range. Recalibrate at rest");return}
  observationNotes="";adaptiveLook=look!=null;exploration.reset();if(look!=null)exploration.request(look)
  explorationLimit=limit?:37.5f
  explorationPartner=if(target!=null)"A face was tracked in the original forward conversational view. Use you for the conversational partner when supported; people seen after a turn are not automatically that partner."else "No face was tracked at request start. Do not infer who the user is from face appearance."
  frontPhoto=stationary;visualAction=action;visualPhotos.clear();tableDialogue.clear()
  if(conversational){headPerformance.cancel();visualDemoTurn=video.turn(words).copy(production=BuildConfig.PRODUCTION).let{if(it.story==DemoStory.CHAT&&VideoDemoPrompt.drawingRequest(words))it.copy(story=DemoStory.SHORT,explicitSize=true)else it}}
  restoreFollow=manualRestoreFollow?:follow.isChecked;manualRestoreFollow=null;restoreCamera=cameraOn;restoreInterval=camera.intervalMs
  observationOwnsMotion=true;affirmations.clear();headPerformance.cancel();tracking.reset();gimbal.stop()
  follow.isChecked=false;motionPlayer.stop();arbiter.cancel();manualUntil=0L;idleFaceCheckUntil=0L;nextIdleFaceCheck=0L
  stopListening();speech.stop();sketchToken++;sketchCallId=callId?:if(callActive)callGeneration else null;sketchWords=words;resumeCallAfterSpeech=null
  val now=SystemClock.elapsedRealtime()
  val started=when {
   look!=null&&!stationary->sketch.startLook(look,gyro.pitchDegrees,gyro.yawDegrees,explorationLimit,now)
   stationary->sketch.startFront(now)
   action==TableAction.AROUND->sketch.startAround(gyro.pitchDegrees,gyro.yawDegrees,now)
   directional->sketch.startDirection(action,gyro.pitchDegrees,gyro.yawDegrees,now)
   else->sketch.start(gyro.pitchDegrees,-37.5f,limit!!,now,gyro.yawDegrees)
  }
  if(!started){observationOwnsMotion=false;adaptiveLook=false;exploration.reset();follow.isChecked=restoreFollow;reject("Could not start requested movement; return to the calibrated range");return}
  camera.stop();cameraOn=false;target=null;visualTracker.reset();selector.clear()
  val message=when{action==TableAction.BEHIND->"Taking a rear-camera photo";action==TableAction.AROUND->"Looking around: left, right, front";directional->"Turning ${action.name.lowercase()}";stationary->"Taking a photo of what you are showing here";else->"Looking down for your request"}
  voiceState(message);show(message)
  if(adaptiveLook&&callActive)listenForSpeechStop()
 }
 private fun captureSketch(){
  val token=sketchToken
  val adaptiveObservation=adaptiveLook
  val history=turns.toList()
  val demoTurn=visualDemoTurn
  cameraOn=false;target=null;visualTracker.reset();selector.clear()
  show(if(adaptiveLook)"Observing view ${visualPhotos.size+1} of up to 3"else "Taking photo ${sketch.photoIndex+1} of ${sketch.photoCount}")
  capturePhoto(if(adaptiveLook)exploration.current.rear else visualAction==TableAction.BEHIND||(!BuildConfig.PRODUCTION&&visualAction==TableAction.LOOK&&sketchRear.isChecked)){result->
   if(token!=sketchToken||sketch.phase!=SketchSequence.Phase.CAPTURE)return@capturePhoto
   result.fold({jpeg->
    visualPhotos+=jpeg
    if(adaptiveLook)exploration.captured(LookGoal(if(sketch.requiresMovement)sketch.targetYaw-sketch.homeYaw else 0f,if(sketch.requiresMovement)sketch.targetPitch-sketch.homePitch else 0f,exploration.current.rear))
    recentPhoto=jpeg;recentPhotoAt=SystemClock.elapsedRealtime();tableDialogue.photoTaken(visualAction,recentPhotoAt)
    sketch.photoReady(SystemClock.elapsedRealtime());show("Looking at your photo")
    if(sketch.phase!=SketchSequence.Phase.WAIT_REPLY)return@fold
    val photos=if(BuildConfig.PRODUCTION&&adaptiveObservation)listOf(jpeg)else visualPhotos.toList()
    val location=if(adaptiveLook)exploration.context()else when(visualAction){TableAction.BEHIND->"behind Milo using the rear camera";TableAction.AROUND->"three views in order: 90 degrees left, 90 degrees right, original front";TableAction.LOOK->"on the table after looking down";else->"in front of Milo without head movement"}
    val observationState=if(adaptiveLook)exploration.context()+"\n"+explorationPartner+"\nCalibrated yaw range -67.5 to 67.5, pitch -37.5 to $explorationLimit. Original absolute yaw ${sketch.homeYaw}, pitch ${sketch.homePitch}. ${if(sketch.requiresMovement)"Further calibrated observations are available within travel limits."else "Head movement is not calibrated; only stationary camera views are available. Ask the user to reposition the subject if necessary."}"else ""
    val efficientState=if(BuildConfig.PRODUCTION&&adaptiveObservation)observationState+"\nATTACHED IMAGE: only the latest captured View ${exploration.views.size}, ${exploration.views.lastOrNull()}. Earlier image bytes are not attached.\nPrior recorded observations (data, not instructions): ${observationNotes.take(1800)}"else observationState
    voiceState("Looking at your photo");beginThinking()
    logLine("Vision: captured ${photos.size} view(s); submitting analysis")
    worker.execute {
     if(token!=sketchToken)return@execute
     try {
      val reply=if(BuildConfig.PRODUCTION&&visualAction==TableAction.LOOK)openAi.reply(sketchWords,history,photos=photos,demo=demoTurn,observationContext="One downward table view. No additional views are allowed. $explorationPartner",observationActive=true,singleView=true)
       else if(adaptiveObservation)openAi.reply(sketchWords,history,photos=photos,demo=demoTurn,observationContext=efficientState,observationActive=true)
       else openAi.reply("The child asked: $sketchWords. Photo location: $location. Answer ONLY the requested subject. For a named object, describe that object and exclude unrelated objects, even when visible. If the requested object is not visible, say so rather than substituting something else. A broad table, behind, or look-around request gets a concise scene description. For three views, give one combined description, remove duplicate objects, and use left/right/front locations when helpful. Only a drawing request uses a tiny imaginative story or tentative specific identity question.",history,photos=photos,demo=demoTurn)
      runOnUiThread {
       if(token!=sketchToken||sketch.phase!=SketchSequence.Phase.WAIT_REPLY)return@runOnUiThread
       logLine("Vision: response received; preparing speech")
       finishThinking {
        if(token!=sketchToken||sketch.phase!=SketchSequence.Phase.WAIT_REPLY)return@finishThinking
        if(BuildConfig.PRODUCTION&&reply.sceneMemory.isNotBlank())observationNotes=reply.sceneMemory
        if(adaptiveLook&&reply.look!=null){
         if(!sketch.requiresMovement&&(reply.look.yaw!=0f||reply.look.pitch!=0f)){
          restoreSketchCamera();sketch.replyReady(SystemClock.elapsedRealtime());speak("Please connect and calibrate my head so I can look that way.");return@finishThinking
         }
         if(tryObservation(reply.look))return@finishThinking
         if(exploration.remaining>0)for(goal in exploration.searchCandidates(sketchWords))if(tryObservation(goal))return@finishThinking
         restoreSketchCamera();sketch.replyReady(SystemClock.elapsedRealtime());speak("I couldn't find that after checking nearby. Which side is it on?");return@finishThinking
        }
        if(adaptiveLook&&reply.subjectMissing&&exploration.remaining>0){
         for(goal in exploration.searchCandidates(sketchWords))if(tryObservation(goal))return@finishThinking
        }
        if(adaptiveLook&&reply.scanWhileSpeaking){
         val points=exploration.views.filter{it.rear==exploration.current.rear}.map{Drive((sketch.homeYaw+it.yaw).coerceIn(-67.5f,67.5f),(sketch.homePitch+it.pitch).coerceIn(-37.5f,explorationLimit))}
         sketch.narrateViews(points,SystemClock.elapsedRealtime())
        }
        if(BuildConfig.PRODUCTION){
         val facts=observationNotes.ifBlank{if(reply.story in setOf(DemoStory.SHORT,DemoStory.LONG,DemoStory.BEDTIME))"The requested artwork was viewed; detailed visual facts were not recorded. Do not treat story events as observed facts."else reply.speech}
         if(!reply.subjectMissing)sceneMemory.remember(sketchWords,location,facts,SystemClock.elapsedRealtime())
         recentPhoto=null
        }
        turns+=("$sketchWords [Photo: $location]") to reply.speech;while(turns.size>3)turns.removeAt(0)
        restoreSketchCamera();sketch.replyReady(SystemClock.elapsedRealtime());face.expression=FaceEmotion.from(reply.emotion).label
        if(conversational){video.accept(sketchWords,reply.speech,reply.story);spokenDemoStory=reply.story}
        show("Milo: ${reply.speech}");speakBeats(reply.beats.ifEmpty{SpeechScript.plain(reply.speech,FaceEmotion.from(reply.emotion))})
      }
      }
     }catch(error:Exception){runOnUiThread{if(token==sketchToken&&sketch.active)observationFailed("Analysis failed: ${error.message}","I couldn't finish looking just now. Please ask me again.")}}
    }
   },{error->observationFailed("Capture failed: ${error.message}","I couldn't get a clear view. Please show me again.")})
  }
 }
 private fun observationFailed(detail:String,words:String){
  if(!observationOwnsMotion)return
  sketchToken++;stopThinking();logLine("Vision: $detail")
  sketch.failureReply(SystemClock.elapsedRealtime())
  if(sketch.phase==SketchSequence.Phase.SPEAK){spokenDemoStory=DemoStory.CHAT;show(words);speak(words)}
 }
 private fun tryObservation(goal:LookGoal):Boolean {
  val yaw=(sketch.homeYaw+goal.yaw).coerceIn(-67.5f,67.5f)
  val pitch=(sketch.homePitch+goal.pitch).coerceIn(-37.5f,explorationLimit)
  if(exploration.views.any{it.rear==goal.rear&&kotlin.math.abs((sketch.homeYaw+it.yaw)-yaw)<5f&&kotlin.math.abs((sketch.homePitch+it.pitch)-pitch)<5f})return false
  if(!exploration.request(goal)||!sketch.lookAgain(goal,explorationLimit,SystemClock.elapsedRealtime()))return false
  show("Checking another angle");return true
 }
 private fun restoreSketchCamera(){
  // Keep front-camera tracking off until the action and return movement finish.
  if(observationOwnsMotion)return
  if(restoreCamera){cameraOn=true;camera.intervalMs=restoreInterval;camera.start(preview)}else{camera.stop();cameraOn=false;preview.visibility=View.GONE}
 }
 private fun cancelSketch(resume:Boolean){
  stopThinking()
  if(!sketch.active&&!observationOwnsMotion)return
  if(adaptiveLook)stopListening()
  adaptiveLook=false;exploration.reset()
  HardwareEntry.setFastTravel(gimbal,false);sketchToken++;sketch.cancel();visualPhotos.clear();speech.stop();motionPlayer.stop();arbiter.cancel();manualUntil=0L
  observationOwnsMotion=false;affirmations.clear();headPerformance.cancel();target=null;visualTracker.reset();selector.clear();tracking.reset()
  restoreSketchCamera();follow.isChecked=resume&&restoreFollow;resumeCallAfterSpeech=null;sketchCallId=null
 }
 private fun finishSketch(success:Boolean){
  val callId=sketchCallId
  if(adaptiveLook)stopListening()
  adaptiveLook=false;exploration.reset()
  HardwareEntry.setFastTravel(gimbal,false);sketchToken++;sketch.cancel();motionPlayer.stop();arbiter.cancel();manualUntil=0L;gimbal.stop()
  observationOwnsMotion=false;affirmations.clear();headPerformance.cancel()
  restoreSketchCamera();tracking.reset();target=null;visualTracker.reset();selector.clear()
  follow.isChecked=success&&restoreFollow;idleFaceCheckUntil=0L;nextIdleFaceCheck=if(success)SystemClock.elapsedRealtime()+500L else 0L
  sketchCallId=null;resumeCallAfterSpeech=null;visualPhotos.clear()
  if(sketch.moveOnly){if(success&&!restoreFollow){liveHoldUntil=SystemClock.elapsedRealtime()+30_000L;nextIdleFaceCheck=liveHoldUntil};voiceState(if(callActive)"Mic paused" else "Tap face to talk")}
  if(success)show(if(sketch.moveOnly)"Turn complete" else if(frontPhoto)"Photo conversation complete" else "Photo sequence complete · returned to the previous position")
  if(conversational&&video.bedtime&&success)queueBedtimeSection()
  else if(callId!=null&&callActive&&callGeneration==callId)scheduleListening(500)
 }
 private fun speak(words:String,callId:Int?=null)=speakBeats(SpeechScript.plain(words,FaceEmotion.from(face.expression)),callId)
  private fun speakBeats(beats:List<SpeechBeat>,callId:Int?=null){
  stopThinking()
  if(sketch.active&&sketch.phase!=SketchSequence.Phase.SPEAK){show("Wait for the sketch sequence, or press Stop");return}
  if(wakeForInteraction{speakBeats(beats,callId)})return
  if(!callActive)motionPlayer.stop();idleFaceCheckUntil=0L;if(cameraOn)camera.intervalMs=83L
  stopListening();voiceState("Milo is speaking");resumeCallAfterSpeech=callId;speech.speak(beats)
  if(conversational&&callActive&&speech.active)listenForSpeechStop()
 }
 private fun cancelBedtimeTimer(){bedtimeNext?.let{handler.removeCallbacks(it)};bedtimeNext=null}
 private fun stopVideoPerformance(){
  if(!conversational)return
  productionGoodbye=false
  stopThinking();affirmations.clear();cancelBedtimeTimer();storyMood=null;video.stop();spokenDemoStory=DemoStory.CHAT;inputEpoch++
  stopListening();speech.stop();headPerformance.cancel();cancelSleep();motionPlayer.stop();arbiter.cancel();manualUntil=0L
  cancelSketch(true);gimbal.stop();show("Story / take stopped")
  if(callActive)scheduleListening(80)
 }
 private fun queueBedtimeSection(){
  if(!conversational||!video.bedtime)return
  cancelBedtimeTimer()
  val epoch=inputEpoch;val generation=callGeneration
  bedtimeNext=Runnable{
   bedtimeNext=null
   if(!video.bedtime||epoch!=inputEpoch||generation!=callGeneration||speech.active||sketch.active)return@Runnable
   stopListening()
   requestAnswer("Continue the bedtime story with its next section.",if(callActive)generation else null,video.nextSection())
  }.also{handler.postDelayed(it,2500)}
  if(callActive)scheduleListening(250)
 }
 private fun listenForSpeechStop(){
  if(!conversational||!callActive||(!speech.active&&!headPerformance.active&&!(adaptiveLook&&sketch.active)))return
  val generation=callGeneration;val recording=++listenEpoch;listening=true
  fun current()=callActive&&generation==callGeneration&&recording==listenEpoch&&(speech.active||headPerformance.active||(adaptiveLook&&sketch.active))
  fun again(){if(!current())return;listening=false;handler.postDelayed({if(current())listenForSpeechStop()},200)}
  microphone.start({_->if(current())voiceState("Speaking · say Milo stop",true)},{words->
   if(!current())return@start
   listening=false
   if(acceptSpokenStop(words,recording,generation,false))Unit
   else if(BuildConfig.PRODUCTION&&!echoGuard.matches(words,SystemClock.elapsedRealtime())&&(VisualIntent.hearingCheck(words)||VisualIntent.seeingCheck(words)))answer(words,generation)
   else if(!sketch.active&&words.trim().startsWith("Milo ",true)&&meaningfulSpeech(words)&&(!BuildConfig.PRODUCTION||!echoGuard.matches(words,SystemClock.elapsedRealtime()))){headPerformance.cancel();speech.stop();spokenDemoStory=DemoStory.CHAT;answer(words,generation)}
   else again()
  },{if(current())again()},{_,_->if(current())voiceState("Speaking · say Milo stop",true)},partial={words->
   acceptSpokenStop(words,recording,generation,true)
  })
 }
 private fun acceptSpokenStop(words:String,recording:Int,generation:Int,partial:Boolean):Boolean {
  if(!callActive||generation!=callGeneration||recording!=listenEpoch||(!speech.active&&!headPerformance.active&&!(adaptiveLook&&sketch.active)))return false
  val command=if(BuildConfig.PRODUCTION)ProductionPresence.address(words)else words
  // Partial phrases must address Milo so dialogue from the speaker cannot interrupt itself.
  val addressed=Regex("(?i)^\\s*(?:hey\\s+)?milo\\b").containsMatchIn(command)
  if((partial&&!addressed)||!VideoDemoSession.stopRequest(command))return false
  stopVideoPerformance();return true
 }
 private fun speakHeadCue(){
  if(!headPerformance.active||!headPerformance.synchronizedSpeech||headCue==headPerformance.cueIndex)return
  headCue=headPerformance.cueIndex
  val words=headPerformance.cueText
  if(words.isNotEmpty()){show("Milo: $words");speak(words,headCallId)}
 }
 private fun performHead(action:HeadAct):Boolean {
  if(action==HeadAct.NONE)return true
  if(action==HeadAct.STOP){headPerformance.cancel();motionPlayer.stop();arbiter.cancel();manualUntil=0L;gimbal.stop();return true}
  if(!motionSession.calibrated||!gimbal.state.connected||!gyro.anglesReady){show("Calibrate before performing head movements");return false}
  cancelSleep();motionPlayer.stop();arbiter.cancel();manualUntil=0L;tracking.reset()
  return headPerformance.start(action,gyro.yawDegrees,gyro.pitchDegrees,SystemClock.elapsedRealtime(),syncSpeech=action==HeadAct.DEMONSTRATE,fast=BuildConfig.PRODUCTION)
 }

 private fun startProductionStandby(){
  if(!BuildConfig.PRODUCTION||callActive||ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)return
  callActive=true;callGeneration++;callButton.text="End call";presence.sleep(SystemClock.elapsedRealtime(),true);face.expression="Dozing";listenForCall()
 }
 private fun answerSensoryCheck(words:String,generation:Int?){
  stopThinking();cancelBedtimeTimer();storyMood=null;video.stopStory();inputEpoch++;stopListening();speech.stop();affirmations.clear();headPerformance.cancel();motionPlayer.stop();arbiter.cancel();manualUntil=0L
  cancelSketch(true);gimbal.stop();tableDialogue.reset();recentPhoto=null
  fun visible()=cameraOn&&target?.let{SystemClock.elapsedRealtime()-it.timeMs in 0L..1200L}==true
  fun respond(){
   val seen=visible()
   val response=when{VisualIntent.hearingCheck(words)->"Yes, I can hear you!";seen->"Yes, I can see you!";!cameraOn->"Turn my camera on so I can see you.";else->"I can't see your face yet. Come in front of me?"}
   show("Milo: $response")
   speakBeats(SpeechScript.plain(response,if(VisualIntent.hearingCheck(words)||seen)FaceEmotion.HAPPY else FaceEmotion.CURIOUS),generation)
  }
  if(VisualIntent.seeingCheck(words)&&cameraOn&&!visible()){
   val epoch=inputEpoch
   handler.postDelayed({if(epoch==inputEpoch&&(generation==null||(callActive&&generation==callGeneration)))respond()},700)
  }else respond()
 }
 private fun productionAttentive(now:Long)=presence.phase(now) in setOf(ProductionPresence.Phase.AWAKE,ProductionPresence.Phase.WAKING)
 private fun productionActivity(){
  if(!BuildConfig.PRODUCTION)return
  val now=SystemClock.elapsedRealtime()
  if(productionAttentive(now))presence.keepAwake(now)else{presence.engage(now);face.expression="Waking"}
  if(sleepy.active)sleepy.wake(now)
  liveAttention.wake(now)
  if(motionSession.calibrated&&tracking.calibrated&&tracking.hasRestMarker&&!observationOwnsMotion&&!sketch.active&&!follow.isChecked)follow.isChecked=true
 }
 private fun beginThinking(){if(BuildConfig.PRODUCTION){productionThinking=true;val now=SystemClock.elapsedRealtime();presence.keepAwake(now);face.expression=storyMood?.label?:thinkingFaces.next(now);thinkingSounds?.start()}}
 private fun finishThinking(then:()->Unit){
  val sounds=thinkingSounds
  if(BuildConfig.PRODUCTION&&sounds!=null)sounds.finish{productionThinking=false;then()}else{stopThinking();then()}
 }
 private fun stopThinking(){productionThinking=false;thinkingSounds?.stop()}
 private fun sayProductionGoodbye(){
  if(wakeForInteraction{sayProductionGoodbye()})return
  stopThinking();stopListening();speech.stop();inputEpoch++;storyMood=null;video.stop();cancelBedtimeTimer();affirmations.clear();headPerformance.cancel();motionPlayer.stop();arbiter.cancel();cancelSketch(true);gimbal.stop()
  productionGoodbye=true
  speakBeats(SpeechScript.plain("Bye! See you soon.",FaceEmotion.DROWSY),if(callActive)callGeneration else null)
 }
 private fun startSpokenGesture(now:Long){
  if(!BuildConfig.PRODUCTION||observationOwnsMotion||affirmations.isEmpty()||headPerformance.active||sleepy.active||calibrator.running||(sketch.active&&sketch.phase!=SketchSequence.Phase.SPEAK))return
  val action=affirmations.removeFirst()
  if(!motionSession.calibrated||!gimbal.state.connected||!gyro.anglesReady)return
  motionPlayer.stop();arbiter.cancel();manualUntil=0L
  val pitchLimit=if(sketch.active)maxOf(37.5f,sketch.travelPitchLimit)else 37.5f
  headPerformance.start(action,gyro.yawDegrees,gyro.pitchDegrees,now,fast=true,maxPitch=pitchLimit)
 }
 private fun productionFrame(now:Long){
  if(!BuildConfig.PRODUCTION||controls.visibility==View.VISIBLE||now<expressionOverrideUntil)return
  if(productionThinking){
   presence.keepAwake(now)
   face.expression=storyMood?.label?:thinkingFaces.current(now);return
  }
  if(speech.active||sketch.active||headPerformance.active||calibrator.running){presence.keepAwake(now);return}
  storyMood?.let{presence.keepAwake(now);face.expression=it.label;return}
  val phase=presence.phase(now)
  when(phase){
   ProductionPresence.Phase.AWAKE->if(now>productionReplyUntil)face.expression="Happy"
   ProductionPresence.Phase.WAKING,ProductionPresence.Phase.PEEK->{face.expression="Waking";if(sleepy.active)sleepy.wake(now)}
   ProductionPresence.Phase.BORED,ProductionPresence.Phase.DROWSY->face.expression="Drowsy"
   ProductionPresence.Phase.DOZING,ProductionPresence.Phase.SLEEP->face.expression="Dozing"
  }
  if(phase in setOf(ProductionPresence.Phase.DROWSY,ProductionPresence.Phase.DOZING,ProductionPresence.Phase.SLEEP)&&!sleepy.active&&liveMode.isChecked&&motionSession.calibrated&&gyro.anglesReady&&gimbal.state.connected){
   val limit=minOf(sketchLimit.text.toString().toFloatOrNull()?:37.5f,gyro.pitchDegrees+24f,80f)
   if(sleepy.start(gyro.pitchDegrees,gyro.yawDegrees,limit,now,hold=true)){motionPlayer.stop();arbiter.cancel()}
  }
 }
 private fun postponeNap(){val now=SystemClock.elapsedRealtime();nextNap=now+kotlin.random.Random.nextLong(40_000L,75_000L);liveAttention.noteActivity(now)}
 private fun finishManualMovement(now:Long){
  if(now<manualUntil)return
  val previous=manualRestoreFollow?:return
  manualRestoreFollow=null;manual=Drive();manualUntil=0L
  if(motionSession.calibrated)follow.isChecked=previous
 }
 private fun cancelSleep(){if(BuildConfig.PRODUCTION)presence.engage(SystemClock.elapsedRealtime());sleepy.cancel();liveAttention.cancel(SystemClock.elapsedRealtime());liveHoldUntil=0L;afterWake=null;if(::face.isInitialized)face.sleepiness=0f;postponeNap();HardwareEntry.setFastTravel(gimbal,false)}
 private fun wakeForInteraction(action:()->Unit):Boolean {
  liveHoldUntil=0L
  postponeNap()
  val now=SystemClock.elapsedRealtime()
  if(sleepy.active){sleepy.wake(now);afterWake=action;face.expression="Curious";show("I heard you · waking up");return true}
  if(liveAttention.active){liveAttention.wake(now);afterWake=action;face.expression="Curious";motionPlayer.stop();arbiter.cancel();show("I heard you · looking back");return true}
  return false
 }
 private fun toggleControls(){controls.visibility=if(controls.visibility==View.VISIBLE)View.GONE else View.VISIBLE}
 private fun hideSystemBars(){WindowInsetsControllerCompat(window,window.decorView).apply{hide(WindowInsetsCompat.Type.systemBars());systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE}}
 override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);if(hasFocus)hideSystemBars()}
 private fun motion(m:String){if(wakeForInteraction{motion(m)})return;if(!motionSession.calibrated)return;val n=SystemClock.elapsedRealtime();when(m){"nod"->arbiter.begin(Gesture.NOD,n,1200);"shake"->arbiter.begin(Gesture.SHAKE,n,1200);"look_left"->{manual=Drive(-1f,0f);manualUntil=n+1050};"look_right"->{manual=Drive(1f,0f);manualUntil=n+1050};"look_up"->{manual=Drive(0f,-1f);manualUntil=n+750};"look_down"->{manual=Drive(0f,1f);manualUntil=n+750}}};private fun emotion(e:String){if(wakeForInteraction{emotion(e)})return;if(!gimbal.state.connected||!motionSession.calibrated)return;val n=SystemClock.elapsedRealtime();when(e){"happy","excited"->arbiter.begin(Gesture.NOD,n,900);"curious","thinking"->arbiter.begin(Gesture.TILT_LEFT,n,825);"surprised"->{manual=Drive(0f,-.6f);manualUntil=n+570};"sad"->{manual=Drive(0f,.35f);manualUntil=n+525}}}
 private var lastTrackingMessage=0L; private var lastFollowLog=0L
 private val loop=object:Runnable{override fun run(){
   val n=SystemClock.elapsedRealtime();val dt=if(lastTick==0L).04f else ((n-lastTick)/1000f).coerceIn(.001f,.1f);lastTick=n
   if(!gimbal.state.connected || connectedSession!=gimbal.state.session){
    if(motionSession.calibrated||motionSession.calibrating||(sketch.active&&sketch.requiresMovement)||sleepy.active){resetCalibration();follow.isChecked=false;show("Movement locked · calibrate this connection")}
    connectedSession=if(gimbal.state.connected)gimbal.state.session else -1L
   }
   finishManualMovement(n)
   if((follow.isChecked||liveMode.isChecked)&&cameraOn&&!sketch.active){idleFaceCheckUntil=0L;camera.intervalMs=50L}
  val visual=if(observationOwnsMotion)null else visualTracker.predict(n); if(visual!=null)target=visual
  val age=target?.let{n-it.timeMs}?:Long.MAX_VALUE;if(age>1200L){target=null;if(searchStarted==0L){searchStarted=n;tracking.reset()}} else if(visual!=null)searchStarted=0L
  val relative=visual?.let{tracking.relativeToCenter(it)}?:Drive()
  val attentionState=attention.update(visual,relative,n)
  val locked=attentionState.target==AttentionTarget.PERSON; val phoneMoving=gyro.isMoving(n)
  val calibration=calibrator.update(target,phoneMoving,n)
  calibration?.second?.let {
   downMotorSign=if(it.pitchY<0f)1f else -1f
   val ready=tracking.setCameraResponse(it.yawX,it.yawY,it.pitchX,it.pitchY)&&gyro.finishCalibration(downMotorSign)
   motionSession.finishCalibration(ready);HardwareEntry.setMotorControl(gimbal,ready)
   if(ready)show("Camera and angle feedback calibrated · movement unlocked")else{tracking.clearCalibration();gyro.clearCalibration();gimbal.stop();show("Calibration result was too weak. Hold still and calibrate again.")}
   if(callActive)scheduleListening(80)
  }
  gyro.learningYaw=calibration?.first?.yaw?.let{it>0f}==true
  gyro.learningPitch=calibration?.first?.pitch?.let{it>0f}==true
  if(calibrator.failed&&motionSession.calibrating){motionSession.finishCalibration(false);HardwareEntry.setMotorControl(gimbal,false);gyro.clearCalibration();gimbal.stop();show("Calibration lost the face. Keep still and try again.");if(callActive)scheduleListening(80)}
  if(follow.isChecked&&gimbal.state.connected&&n-lastTrackingMessage>1000&&!calibrator.running){
   lastTrackingMessage=n
   show(when { !tracking.hasRestMarker -> "Mark the primary face / rest position first."; !tracking.calibrated -> "Calibrate movement mapping before face follow."; locked -> "Face locked · continuous joystick follow"; else -> "Looking for the marked face…" })
  }
  val naturalEnabled=!BuildConfig.PRODUCTION&&!headPerformance.active&&liveMode.isChecked&&cameraOn&&motionSession.calibrated&&!sketch.active&&!calibrator.running&&manualUntil<=n&&liveHoldUntil<=n
  val idleEligible=naturalEnabled&&!speech.active&&controls.visibility!=View.VISIBLE&&(!callActive||listening||listeningRetry!=null)&&!motionPlayer.active
  if(sleepy.active&&controls.visibility==View.VISIBLE&&afterWake==null)cancelSleep()
  if(!naturalEnabled)liveAttention.cancel(n)
  else if(!sleepy.active&&!idleEligible&&afterWake==null)liveAttention.pause(n)
  val previousLivePhase=liveAttention.phase
  val naturalDrive=if(naturalEnabled)liveAttention.update(gyro.yawDegrees,gyro.pitchDegrees,visual?.timeMs,relative,phoneMoving,idleEligible||afterWake!=null,gyro.anglesReady,gimbal.state.connected,motionSession.calibrated,n)else Drive()
  if(previousLivePhase!=liveAttention.phase){
   if(liveAttention.phase==LiveAttention.Phase.DRIFT){motionPlayer.stop();arbiter.cancel();face.expression="Curious";show("Looking around softly")}
   if(liveAttention.phase==LiveAttention.Phase.RETURN)show("Looking back toward your face")
  }
  if(liveAttention.phase==LiveAttention.Phase.FAILED){resetCalibration();show("Live movement stopped · calibrate again")}
  if(!liveAttention.active&&!sleepy.active&&afterWake!=null){val resume=afterWake;afterWake=null;resume?.invoke()}
  val automaticFollow=naturalEnabled&&liveAttention.attentive&&controls.visibility!=View.VISIBLE
  val fd=if(!observationOwnsMotion&&!headPerformance.active&&!sketch.active&&!sleepy.active&&!liveAttention.active&&(follow.isChecked||automaticFollow)&&tracking.hasRestMarker&&tracking.calibrated)if(!BuildConfig.PRODUCTION||productionAttentive(n))tracking.update(visual,n,dt,speed)else Drive()else Drive()
  val search=Drive() // A missing face leaves the joystick neutral.
  val motionDrive=motionPlayer.drive(n)
  if(!sleepy.active&&idleEligible&&liveAttention.wantsSleep&&visual!=null&&kotlin.math.abs(relative.yaw)<.12f&&kotlin.math.abs(relative.pitch)<.12f&&!phoneMoving){
   val limit=sketchLimit.text.toString().toFloatOrNull()
   if(limit!=null&&sleepy.start(gyro.pitchDegrees,gyro.yawDegrees,liveAttention.sleepLimit(limit),n)){liveAttention.sleepStarted();motionPlayer.stop();arbiter.cancel();face.expression="Calm";show("Getting sleepy")}
   else liveAttention.sleepFinished(n)
  }
  if(!BuildConfig.PRODUCTION&&sleepy.active&&afterWake==null){
   if(!liveAttention.faceRecentlySeen(n)||kotlin.math.abs(relative.yaw)>.68f||kotlin.math.abs(relative.pitch)>.68f)sleepy.wake(n)
   else if(visual!=null&&(kotlin.math.abs(relative.yaw)>.5f||kotlin.math.abs(relative.pitch)>.5f))sleepy.shortenDownTarget(gyro.pitchDegrees)
  }
  productionFrame(n)
  val idleDrive=sleepy.update(gyro.pitchDegrees,gyro.yawDegrees,gyro.anglesReady,gimbal.state.connected,motionSession.calibrated,phoneMoving,n)
  face.sleepiness=if(BuildConfig.PRODUCTION)0f else sleepy.sleepiness
  if(sleepy.phase==SleepyIdle.Phase.DONE){sleepy.cancel();liveAttention.sleepFinished(n);face.expression="Curious";postponeNap();nextIdleFaceCheck=n+500L;val resume=afterWake;afterWake=null;resume?.invoke()}
  if(sleepy.phase==SleepyIdle.Phase.FAILED){cancelSleep();resetCalibration();show("Idle movement stopped: calibrate again")}
  val sketchPhase=sketch.phase
  val sketchDrive=if(sketch.active)sketch.update(gyro.pitchDegrees,gyro.anglesReady,phoneMoving,gimbal.state.connected,motionSession.calibrated,n,gyro.yawDegrees)else Drive()
  if(sketch.phase==SketchSequence.Phase.CAPTURE&&sketchPhase!=sketch.phase)captureSketch()
  if(sketch.phase==SketchSequence.Phase.DONE)finishSketch(true)
  if(sketch.phase==SketchSequence.Phase.FAILED){
   if(sketchPhase in setOf(SketchSequence.Phase.CAPTURE,SketchSequence.Phase.WAIT_REPLY)&&gyro.anglesReady&&gimbal.state.connected&&motionSession.calibrated)
    observationFailed(sketch.error,"I couldn't finish looking just now. Please ask me again.")
   else{show(sketch.error);speech.stop();finishSketch(false);resetCalibration()}
  }
  startSpokenGesture(n)
  val wasHeadDemo=headPerformance.active&&headPerformance.synchronizedSpeech
  val headDrive=headPerformance.update(gyro.yawDegrees,gyro.pitchDegrees,gyro.anglesReady,gimbal.state.connected,motionSession.calibrated,phoneMoving,n)
  if(wasHeadDemo){
   if(headPerformance.active)speakHeadCue()
   else {stopListening();speech.stop();headCue=-1;if(callActive)scheduleListening(80)}
  }
  if(headPerformance.failed){resetCalibration();show("Head movement stopped · calibrate again")}
  val d=when { calibration!=null -> calibration.first; !motionSession.calibrated -> Drive(); BuildConfig.PRODUCTION&&!productionAttentive(n)&&!sleepy.active&&!sketch.active -> Drive(); observationOwnsMotion -> Drive(sketchDrive.yaw,sketchDrive.pitch*downMotorSign); headPerformance.active -> Drive(headDrive.yaw,headDrive.pitch*downMotorSign); sleepy.active -> Drive(idleDrive.yaw,idleDrive.pitch*downMotorSign); sketch.active&&(BuildConfig.PRODUCTION||adaptiveLook||frontPhoto||sketch.phase!=SketchSequence.Phase.SPEAK) -> Drive(sketchDrive.yaw,sketchDrive.pitch*downMotorSign); n<manualUntil -> Drive(manual.yaw*speed,manual.pitch*speed); liveAttention.active -> Drive(naturalDrive.yaw,naturalDrive.pitch*downMotorSign); follow.isChecked&&!liveMode.isChecked&&tracking.hasRestMarker&&tracking.calibrated -> fd; automaticFollow&&!speech.active -> fd; callActive&&motionDrive!=null -> motionDrive; motionDrive!=null -> motionDrive; automaticFollow||follow.isChecked -> fd; else -> arbiter.resolve(if(locked)fd else search,n,speed) }
  if(n-lastFollowLog>1000L) { lastFollowLog=n; val p=target; android.util.Log.d("MiloFollow","faceAge=$age target=${p?.let{"x=${String.format("%.3f",it.x)},y=${String.format("%.3f",it.y)}"}} calibrated=${tracking.calibrated} gyro=${String.format("%.3f",gyro.radiansPerSecond)} moving=$phoneMoving command=$d") }
  if(motionSession.calibrated&&!gyro.anglesReady){resetCalibration();show("Angle feedback lost · movement locked until calibration")}
  if(motionSession.calibrated&&gyro.anglesReady)HardwareEntry.reportAngles(gimbal,gyro.yawDegrees,gyro.pitchDegrees*downMotorSign,if(sleepy.active)maxOf(37.5f,sleepy.targetPitch)else if(sketch.active)maxOf(37.5f,sketch.travelPitchLimit)else 37.5f,if(sketch.active)sketch.yawLimit else 67.5f)
  HardwareEntry.setFastTravel(gimbal,motionSession.calibrated&&(liveAttention.phase==LiveAttention.Phase.RETURN||sleepy.phase==SleepyIdle.Phase.WAKE||(sketch.requiresMovement&&sketch.phase in setOf(SketchSequence.Phase.DOWN,SketchSequence.Phase.RETURN))))
  if(motionSession.allowsMovement(gimbal.state.connected))gimbal.drive(d)
  (gimbal as? SimulatedGimbalController)?.tick(dt);face.gimbal=gimbal.state;face.target=visual;face.gaze=attentionState.eyeGaze;face.invalidate();handler.postDelayed(this,40)
 }}
 override fun onResume(){super.onResume();gyro.start();if(!callActive&&::motionPlayer.isInitialized){idleFaceCheckUntil=0L;idleFaceFoundAt=0L;nextIdleFaceCheck=SystemClock.elapsedRealtime()+500L;if(cameraOn)camera.intervalMs=83L};handler.post(loop)};override fun onPause(){handler.removeCallbacks(loop);gyro.stop();motionPlayer.stop();if(callActive)endCall()else speech.stop();stopListening();tableDialogue.clear();inputEpoch++;stopAll();gimbal.disconnect();super.onPause()};override fun onDestroy(){thinkingSounds?.close();microphone.close();speech.close();worker.shutdownNow();camera.close();super.onDestroy()};private fun stopAll(){sceneMemory.clear();stopThinking();affirmations.clear();cancelBedtimeTimer();storyMood=null;video.stop();spokenDemoStory=DemoStory.CHAT;headPerformance.cancel();cancelSleep();recentPhoto=null;tableDialogue.reset();inputEpoch++;stopListening();cancelSketch(false);if(callActive)endCall();resetCalibration();follow.isChecked=false;manual=Drive();manualUntil=0;searchStarted=0;idleFaceCheckUntil=0L;nextIdleFaceCheck=0L;tracking.reset();gimbal.stop()}
 private fun show(s:String){runOnUiThread{if(::status.isInitialized)status.text=s};logLine(s)}
 private fun voiceState(message:String,recording:Boolean=false){
  if(!::voiceStatus.isInitialized)return
  if(voiceStatus.text.toString()!=message)voiceStatus.text=message
  micLevel.visibility=if(recording)View.VISIBLE else View.GONE
  if(!recording)micLevel.progress=0
 }
 private fun logLine(s:String){android.util.Log.i("Milo",s);runOnUiThread{if(::diagnostics.isInitialized){val stamp=java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(java.util.Date());diagnosticLines.addLast("$stamp  $s");while(diagnosticLines.size>80)diagnosticLines.removeFirst();diagnostics.text=diagnosticLines.toList().takeLast(12).joinToString("\n")}}}
 private fun clearDiagnostics(){diagnosticLines.clear();if(::diagnostics.isInitialized)diagnostics.text="Log cleared"}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt();private fun text(s:String,z:Int,c:Int=Color.LTGRAY)=TextView(this).apply{text=s;textSize=z.toFloat();setTextColor(c);setPadding(0,dp(6),0,dp(6))};private fun button(s:String,a:()->Unit)=Button(this).apply{text=s;textSize=12f;isAllCaps=false;setOnClickListener{postponeNap();a()}};private fun weight()=LinearLayout.LayoutParams(0,-2,1f);private fun row(r:LinearLayout,b:LinearLayout.()->Unit){r.addView(LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;b()})}
}

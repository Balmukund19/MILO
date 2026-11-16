package com.milo.robot

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.ImageProxy
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.milo.core.FaceTarget
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.TimeUnit
import com.google.android.gms.tasks.Tasks
import com.milo.core.FacePrivacy
import com.milo.core.FaceRegion

class CameraController(private val context: Context, private val owner: LifecycleOwner) {
    private val executor = Executors.newSingleThreadExecutor()
    private val busy = AtomicBoolean(false)
    private val detectorDelegate = lazy { FaceDetection.getClient(FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).enableTracking().build()) }
    private val detector by detectorDelegate
    private val privacyDetectorDelegate=lazy { FaceDetection.getClient(FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE).setMinFaceSize(.02f).build()) }
    private val privacyDetector by privacyDetectorDelegate
    private val landmarkerDelegate = lazy {
        val options=FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("face_landmarker.task").build())
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumFaces(1)
            .setOutputFaceBlendshapes(true)
            .setResultListener { result, _ ->
                val scores=result.faceBlendshapes().orElse(emptyList()).firstOrNull().orEmpty()
                    .associate { it.categoryName() to it.score() }
                val expression=when {
                    ((scores["mouthSmileLeft"] ?: 0f)+(scores["mouthSmileRight"] ?: 0f))*.5f>.55f -> "Happy"
                    (scores["jawOpen"] ?: 0f)>.60f -> "Surprised"
                    (scores["browDownLeft"] ?: 0f)>.45f -> "Thinking"
                    else -> "Neutral"
                }
                onExpression(expression)
            }
            .setErrorListener { error -> onError("Face Landmarker failed: ${error.message}") }
            .build()
        FaceLandmarker.createFromOptions(context,options)
    }
    private val landmarker by landmarkerDelegate
    private var provider: ProcessCameraProvider? = null
    private var generation = 0
    private var lastFrame = 0L
    private var lastExpressionFrame=0L
    @Volatile private var active = false
    @Volatile var intervalMs = 83L
    var onFaces: (List<FaceTarget>) -> Unit = {}
    var onStatus: (String) -> Unit = {}
    var onError: (String) -> Unit = {}
    var onMeasurement: (Long) -> Unit = {}
    /** MediaPipe blendshapes drive Milo's face when the child changes expression. */
    var onExpression: (String) -> Unit = {}

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    fun start(previewView: PreviewView) {
        val token = ++generation
        active = true
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (!active || generation != token) return@addListener
            try {
                val p = future.get(); provider = p
                val selector = CameraSelector.DEFAULT_FRONT_CAMERA
                if (!p.hasCamera(selector)) { active=false; onError("Front camera unavailable. Use the moving target test."); return@addListener }
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                @Suppress("DEPRECATION")
                val analysis = ImageAnalysis.Builder().setTargetResolution(Size(640,480))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                analysis.setAnalyzer(executor) { proxy ->
                    val now = SystemClock.elapsedRealtime()
                    if (!active || now-lastFrame<intervalMs || !busy.compareAndSet(false,true)) {
                        proxy.close(); return@setAnalyzer
                    }
                    lastFrame=now
                    val media=proxy.image
                    if(media==null) { busy.set(false); proxy.close(); return@setAnalyzer }
                    val rotation=proxy.imageInfo.rotationDegrees
                    val w=if(rotation%180==0) proxy.width else proxy.height
                    val h=if(rotation%180==0) proxy.height else proxy.width
                    try {
                        // MediaPipe runs on an independent bitmap copy, while ML Kit supplies
                        // the stable tracking ID used by the gimbal controller.
                        if(now-lastExpressionFrame>=200L)runCatching {
                            lastExpressionFrame=now
                            val bitmap=proxy.toBitmap()
                            landmarker.detectAsync(BitmapImageBuilder(bitmap).build(), now)
                        }
                        detector.process(InputImage.fromMediaImage(media,rotation))
                            .addOnSuccessListener { faces ->
                                if(active && generation==token) {
                                    Log.d("MiloFace", "ML Kit faces=${faces.size}")
                                    // Front preview is mirrored. Positive X means screen right in this simulator.
                                    onFaces(faces.map {
                                        val r=it.boundingBox
                                        FaceTarget(it.trackingId, -(r.exactCenterX()/w*2f-1f),
                                            r.exactCenterY()/h*2f-1f, r.width().toFloat()*r.height()/(w*h), now)
                                    })
                                    onMeasurement(SystemClock.elapsedRealtime()-now)
                                }
                            }.addOnFailureListener { if(active && generation==token) { Log.e("MiloFace", "ML Kit failure",it); onError("Face detection failed: ${it.localizedMessage}") } }
                            .addOnCompleteListener { proxy.close(); busy.set(false) }
                    } catch(e: Exception) {
                        proxy.close(); busy.set(false)
                        ContextCompat.getMainExecutor(context).execute { if(active && generation==token) onError("Camera analysis failed: ${e.localizedMessage}") }
                    }
                }
                p.unbindAll(); p.bindToLifecycle(owner,selector,preview,analysis)
                onStatus("Front camera active · all processing stays on this phone")
            } catch(e: Exception) { active=false; onError("Camera unavailable: ${e.localizedMessage}") }
        },ContextCompat.getMainExecutor(context))
    }
    fun stop() { active=false; generation++; provider?.unbindAll() }
    /** Capture once, with analysis unbound. The caller restores the front camera afterwards. */
    fun takeSketchPhoto(useRearCamera:Boolean, result:(Result<ByteArray>)->Unit) {
        stop()
        val token=generation
        val main=ContextCompat.getMainExecutor(context)
        val future=ProcessCameraProvider.getInstance(context)
        future.addListener({
            if(generation!=token)return@addListener
            try {
                val p=future.get();provider=p
                val selector=if(useRearCamera)CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                check(p.hasCamera(selector)){"Selected sketch camera is unavailable"}
                val capture=ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                p.unbindAll();p.bindToLifecycle(owner,selector,capture)
                capture.takePicture(executor,object:ImageCapture.OnImageCapturedCallback(){
                    override fun onCaptureSuccess(image:ImageProxy) {
                        val photo=runCatching {
                            val bitmap=image.toBitmap()
                            val matrix=android.graphics.Matrix().apply{postRotate(image.imageInfo.rotationDegrees.toFloat())}
                            val rotated=android.graphics.Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true)
                            val scale=minOf(1f,1280f/maxOf(rotated.width,rotated.height))
                            val resized=android.graphics.Bitmap.createScaledBitmap(rotated,(rotated.width*scale).toInt().coerceAtLeast(1),(rotated.height*scale).toInt().coerceAtLeast(1),true)
                            // Detect every face in the actual still, not only the face
                            // tracked in an earlier preview. Any detector error fails capture.
                            val faces=Tasks.await(privacyDetector.process(InputImage.fromBitmap(resized,0)),6,TimeUnit.SECONDS)
                            val pixels=IntArray(resized.width*resized.height)
                            resized.getPixels(pixels,0,resized.width,0,0,resized.width,resized.height)
                            val protected=FacePrivacy.anonymize(pixels,resized.width,resized.height,faces.map{val box=it.boundingBox;FaceRegion(box.left,box.top,box.right,box.bottom)})
                            val anonymized=android.graphics.Bitmap.createBitmap(protected,resized.width,resized.height,android.graphics.Bitmap.Config.ARGB_8888)
                            val bytes=java.io.ByteArrayOutputStream().use { stream ->
                                check(anonymized.compress(android.graphics.Bitmap.CompressFormat.JPEG,85,stream)){"JPEG encoding failed"};stream.toByteArray()
                            }
                            anonymized.recycle()
                            if(resized!==rotated)resized.recycle()
                            if(rotated!==bitmap)rotated.recycle()
                            bitmap.recycle();bytes
                        }
                        image.close()
                        main.execute{if(generation==token)result(photo)}
                    }
                    override fun onError(error:ImageCaptureException) { main.execute{if(generation==token)result(Result.failure(error))} }
                })
            } catch(error:Exception) { result(Result.failure(error)) }
        },main)
    }
    fun close() {
        stop(); executor.shutdown()
        if(detectorDelegate.isInitialized()) detector.close()
        if(privacyDetectorDelegate.isInitialized()) privacyDetector.close()
        if(landmarkerDelegate.isInitialized()) landmarker.close()
    }
}

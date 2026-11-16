import {readFace,mapFace,smoothPose,projectMarker} from './capture-math.mjs';

const $=id=>document.getElementById(id), editor=window.miloEditor;
let detector=null, loading=null, stream=null, raf=0, generation=0;
let mode='off', wantCapture=false, center=null, base=null, filtered=null;
let latest=null, lastGood=0, lastDetect=0, videoTime=-1, countdownAt=null, recordAt=0, frames=0;
const video=$('capture-video');
const marker=$('face-marker'), markerContext=marker.getContext('2d');
const cameraFrame=document.createElement('canvas'),frameContext=cameraFrame.getContext('2d');
let hasFrame=false;
let ease=Math.max(0,Math.min(100,Number(localStorage.getItem('milo.capture.ease')??35)||0));
$('capture-ease').value=ease;$('ease-value').textContent=ease+'%';
$('capture-ease').oninput=()=>{ease=Number($('capture-ease').value);$('ease-value').textContent=ease+'%';localStorage.setItem('milo.capture.ease',String(ease));};
$('gizmo-toggle').onchange=()=>{document.body.classList.toggle('gizmos-hidden',!$('gizmo-toggle').checked);drawMarker(latest);};
function drawMarker(face){
  const width=marker.clientWidth,height=marker.clientHeight,ratio=devicePixelRatio||1;
  if(marker.width!==Math.round(width*ratio)||marker.height!==Math.round(height*ratio)){marker.width=Math.round(width*ratio);marker.height=Math.round(height*ratio);}
  const ctx=markerContext;ctx.setTransform(ratio,0,0,ratio,0,0);ctx.clearRect(0,0,width,height);
  if(!hasFrame)return;
  const scale=Math.min(width/cameraFrame.width,height/cameraFrame.height),w=cameraFrame.width*scale,h=cameraFrame.height*scale;
  // Draw the exact frame sent to MediaPipe, not a newer independently playing video.
  ctx.save();ctx.translate((width+w)/2,(height-h)/2);ctx.scale(-1,1);ctx.drawImage(cameraFrame,0,0,w,h);ctx.restore();
  if(!face?.marker||!$('gizmo-toggle').checked)return;
  const {x,y,axes}=projectMarker(face.marker,width,height,cameraFrame.width,cameraFrame.height);
  ctx.lineWidth=2;ctx.font='bold 12px Segoe UI';ctx.shadowColor='#000';ctx.shadowBlur=3;
  for(const {name,dx,dy,depth} of axes){
    const ex=x+dx,ey=y+dy;
    ctx.strokeStyle=ctx.fillStyle={X:'#f07d7d',Y:'#83db92',Z:'#79b9ff'}[name];
    // A nearly end-on axis is a dot/cross, not a tiny arrow that flips randomly.
    if(Math.hypot(dx,dy)<8){
      ctx.beginPath();ctx.arc(x,y,8,0,Math.PI*2);ctx.stroke();
      if(depth>=0){ctx.beginPath();ctx.arc(x,y,2,0,Math.PI*2);ctx.fill();}
      else{ctx.beginPath();ctx.moveTo(x-3,y-3);ctx.lineTo(x+3,y+3);ctx.moveTo(x+3,y-3);ctx.lineTo(x-3,y+3);ctx.stroke();}
      ctx.fillText(name,x+11,y+18);continue;
    }
    ctx.setLineDash(depth<-.08?[4,3]:[]);
    ctx.beginPath();ctx.moveTo(x,y);ctx.lineTo(ex,ey);ctx.stroke();ctx.setLineDash([]);
    const a=Math.atan2(dy,dx);ctx.beginPath();ctx.moveTo(ex,ey);ctx.lineTo(ex-7*Math.cos(a-.4),ey-7*Math.sin(a-.4));ctx.moveTo(ex,ey);ctx.lineTo(ex-7*Math.cos(a+.4),ey-7*Math.sin(a+.4));ctx.stroke();
    ctx.fillText(name,ex+5,ey+(name==='Z'?15:-5));
  }
  ctx.strokeStyle=ctx.fillStyle='#fff';ctx.beginPath();ctx.arc(x,y,4,0,Math.PI*2);ctx.stroke();ctx.fillText('0',x-14,y+16);ctx.shadowBlur=0;
}
new ResizeObserver(()=>drawMarker(latest)).observe(marker);
function status(text){$('capture-status').textContent=text;}
function buttons(){
  $('camera-toggle').textContent=mode==='off'?'Camera':'Camera off';
  $('capture-movements').disabled=mode==='loading'||mode==='countdown'||mode==='recording'||wantCapture;
  $('capture-stop').disabled=mode==='off';
  $('capture-center').disabled=mode!=='preview'||!latest;
  $('capture-movements').classList.toggle('recording',mode==='recording');
}
async function loadModel(){
  if(detector)return detector;
  loading??=(async()=>{
    const {FaceLandmarker,FilesetResolver}=await import('./vendor/mediapipe/vision_bundle.mjs');
    const files=await FilesetResolver.forVisionTasks('/vendor/mediapipe/wasm');
    // CPU is supported on integrated GPUs and avoids a GPU permission/driver dependency.
    detector=await FaceLandmarker.createFromOptions(files,{
      baseOptions:{modelAssetPath:'/models/face_landmarker.task',delegate:'CPU'},runningMode:'VIDEO',numFaces:1,
      outputFaceBlendshapes:true,outputFacialTransformationMatrixes:true,
      minFaceDetectionConfidence:.6,minFacePresenceConfidence:.6,minTrackingConfidence:.6
    });return detector;
  })();
  try{return await loading;}catch(e){loading=null;throw e;}
}
function stop(message=''){
  ++generation;cancelAnimationFrame(raf);
  const captured=mode==='recording';
  mode='off';wantCapture=false;countdownAt=null;
  stream?.getTracks().forEach(track=>{track.onended=null;track.stop();});stream=null;
  video.pause();video.srcObject=null;hasFrame=false;$('camera-preview').hidden=true;$('capture-countdown').hidden=true;
  $('scene-split').classList.remove('camera-active');drawMarker(null);
  editor.endPreview();buttons();
  status(message||(captured?frames+' keys · Save to keep':'Camera off'));
}
async function start(capture=false){
  if(window.miloRuntime?.active)return;
  if(mode!=='off'){if(capture&&mode==='preview'){wantCapture=true;countdownAt=null;buttons();}return;}
  const savedPose=editor.beginPreview();if(!savedPose)return;
  const token=++generation;
  base=savedPose;center=filtered=latest=null;wantCapture=capture;frames=0;videoTime=-1;lastGood=lastDetect=0;countdownAt=null;
  mode='loading';status('Loading model');buttons();
  try{
    await loadModel();if(token!==generation)return;
    status('Opening camera');
    const acquired=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'user'},width:{ideal:640},height:{ideal:480},frameRate:{ideal:30,max:30}},audio:false});
    if(token!==generation){acquired.getTracks().forEach(t=>t.stop());return;}
    stream=acquired;stream.getVideoTracks()[0].onended=()=>stop('Camera disconnected');
    video.srcObject=stream;await video.play();if(token!==generation)return;
    $('camera-preview').hidden=false;$('scene-split').classList.add('camera-active');mode='preview';lastGood=performance.now();status('Face not found');buttons();
    raf=requestAnimationFrame(update);
  }catch(e){
    if(token!==generation)return;
    const message={NotAllowedError:'Camera permission denied',NotFoundError:'No camera found',NotReadableError:'Camera is busy'}[e.name]||'Camera: '+e.message;
    stop(message);
  }
}
function update(now){
  if(mode==='off')return;
  if(mode==='recording'&&now-lastGood>700){stop('Face lost · '+frames+' keys kept');return;}
  if(video.readyState>=2&&video.currentTime!==videoTime&&now-lastDetect>=1000/15){
    const dt=lastDetect?now-lastDetect:67;lastDetect=now;videoTime=video.currentTime;
    let current;
    try{
      if(cameraFrame.width!==video.videoWidth||cameraFrame.height!==video.videoHeight){cameraFrame.width=video.videoWidth;cameraFrame.height=video.videoHeight;}
      frameContext.drawImage(video,0,0);hasFrame=true;
      current=readFace(detector.detectForVideo(cameraFrame,now));
    }
    catch(e){stop('Tracking failed: '+e.message);return;}
    if(!current){
      latest=null;drawMarker(null);buttons();
      if(mode!=='recording'){
        mode='preview';countdownAt=null;$('capture-countdown').hidden=true;status('Face not found');
      }else status('Face lost');
    }else{
      latest=current;lastGood=now;
      drawMarker(current);
      if(!center)center=current;
      filtered=smoothPose(filtered,mapFace(current,center,base),dt,ease);
      editor.showPose(filtered);
      if(wantCapture&&mode==='preview'){
        mode='countdown';countdownAt=now;status('Hold center');$('capture-countdown').hidden=false;buttons();
      }
      if(mode==='countdown'){
        const remaining=3-Math.floor((now-countdownAt)/1000);
        $('capture-countdown').textContent=String(Math.max(1,remaining));
        if(now-countdownAt>=3000){
          center=current;filtered=mapFace(current,center,base);
          if(!editor.beginCapture()){stop('Capture could not start');return;}
          mode='recording';wantCapture=false;recordAt=now;frames=0;$('capture-countdown').hidden=true;buttons();
        }
      }
      if(mode==='recording'){
        const elapsed=Math.min((now-recordAt)/1000,editor.duration);
        editor.record(elapsed,filtered);frames++;
        status('REC '+elapsed.toFixed(1)+' / '+editor.duration.toFixed(1)+' s');
        if(elapsed>=editor.duration){stop();return;}
      }else if(mode==='preview')status('Live');
      buttons();
    }
  }
  raf=requestAnimationFrame(update);
}
$('camera-toggle').onclick=()=>mode==='off'?start():stop();
$('capture-movements').onclick=()=>start(true);
$('capture-stop').onclick=()=>stop();
$('capture-center').onclick=()=>{if(latest&&mode==='preview'){center=latest;filtered=null;status('Centered');}};
document.addEventListener('visibilitychange',()=>{if(document.hidden&&mode!=='off')stop('Camera stopped');});
window.addEventListener('pagehide',()=>stop());
window.miloCapture={stop:()=>stop(),get active(){return mode!=='off';}};
buttons();

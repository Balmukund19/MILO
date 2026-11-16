// MediaPipe's face geometry matrix is column-major. Decompose Rz * Ry * Rx
// in camera coordinates, then mirror horizontal motion for the mirrored preview.
export const clamp=(value,min,max)=>Math.max(min,Math.min(max,value));
const degrees=180/Math.PI;
const wrap=angle=>((angle+180)%360+360)%360-180;
export function readFace(result){
  const matrix=result.facialTransformationMatrixes?.[0]?.data;
  const landmarks=result.faceLandmarks?.[0];
  if(!matrix||matrix.length!==16||!landmarks?.[1]||!landmarks?.[33]||!landmarks?.[263]||!Array.from(matrix).every(Number.isFinite))return null;
  const scale=Math.hypot(matrix[0],matrix[1],matrix[2]);
  if(scale<.0001)return null;
  const pan=Math.asin(clamp(-matrix[2]/scale,-1,1))*degrees;
  const tilt=Math.atan2(matrix[6],matrix[10])*degrees;
  const roll=Math.atan2(matrix[1],matrix[0])*degrees;
  const scores=Object.fromEntries((result.faceBlendshapes?.[0]?.categories||[]).map(c=>[c.categoryName,clamp(c.score||0,0,1)]));
  const face={blinkLeft:scores.eyeBlinkLeft||0,blinkRight:scores.eyeBlinkRight||0,jawOpen:scores.jawOpen||0,smile:((scores.mouthSmileLeft||0)+(scores.mouthSmileRight||0))/2,brow:scores.browInnerUp||0};
  const emotion=face.smile>.55?'happy':face.jawOpen>.60?'surprised':(scores.browDownLeft||0)>.45?'thinking':'neutral';
  // Translation is taken from face geometry rather than the nose tip, so head
  // rotation does not create spurious lateral translation.
  const x=matrix[12],y=matrix[13],z=matrix[14];
  const origin=landmarks[168]||landmarks[1]; // Nose bridge: stable centre between the eyes.
  const eyeSpan=Math.hypot(landmarks[33].x-landmarks[263].x,landmarks[33].y-landmarks[263].y);
  return {pan,tilt,roll,x,y,z,face,emotion,marker:{x:origin.x,y:origin.y,eyeSpan,basis:Array.from(matrix)}};
}
// Same contain rectangle and single horizontal reflection as the camera canvas.
export function projectMarker(marker,width,height,videoWidth,videoHeight){
  const scale=Math.min(width/videoWidth,height/videoHeight),w=videoWidth*scale,h=videoHeight*scale;
  const x=(width-w)/2+(1-marker.x)*w,y=(height-h)/2+marker.y*h,m=marker.basis;
  const length=clamp((marker.eyeSpan||.18)*w*.8,28,100);
  const axes=[['X',0,-1],['Y',4,1],['Z',8,1]].map(([name,index,localSign])=>{
    const unit=Math.hypot(m[index],m[index+1],m[index+2])||1;
    // Reflect both camera X and local X: X right, Y up, Z out of the face.
    return {name,dx:-localSign*m[index]/unit*length,dy:-localSign*m[index+1]/unit*length,depth:localSign*m[index+2]/unit};
  });
  return {x,y,axes};
}
export function mapFace(current,center,base){
  // Position is placement only. Mirror yaw, but convert pitch to CSS's downward
  // Y axis separately so looking up tilts the screen upward.
  return {x:base.x,y:base.y,z:base.z,
    pan:clamp(base.pan-wrap(current.pan-center.pan),-180,180),tilt:clamp(base.tilt-wrap(current.tilt-center.tilt),-90,90),roll:clamp(base.roll+wrap(current.roll-center.roll),-90,90),emotion:current.emotion,face:{...current.face}};
}
export function smoothPose(previous,next,dt,ease=35){
  if(!previous||ease<=0)return next;
  const alpha=1-Math.exp(-Math.max(0,dt)/(clamp(ease,0,100)*3)),p={x:next.x,y:next.y,z:next.z,emotion:next.emotion,face:{}};
  for(const key of ['pan','tilt','roll'])p[key]=previous[key]+(next[key]-previous[key])*alpha;
  for(const key of Object.keys(next.face))p.face[key]=(previous.face?.[key]||0)+(next.face[key]-(previous.face?.[key]||0))*alpha;
  return p;
}

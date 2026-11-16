'use strict';
(() => {
  const clean=text=>String(text).replace(/<[^>]*>/g,'').toLowerCase().replace(/[’]/g,"'").trim();
  const bounded=(value,limit)=>Math.max(-limit,Math.min(limit,value));
  const ease=t=>{t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);};
  function speechAction(text){
    const line=clean(text);
    if(/^(no|nope|nah|never)\b/.test(line))return 'shake';
    if(/^(yes|yeah|yep|yup|sure|certainly|absolutely|of course|that's right|that is right)\b/.test(line))return 'nod';
    return null;
  }
  function requestAction(text){
    const line=clean(text).replace(/[?!.,]/g,'').trim();
    if(/\b(don't|do not|stop|cancel|never)\b/.test(line)||/^(no|nope)\b/.test(line))return null;
    if(/\b(show|demonstrate|demo)\b/.test(line)&&/\b(move|moves|moving|movement|movements|head|turn|turns|osmo|gimbal)\b/.test(line))return 'demonstrate';
    const direction=line.match(/^(?:(?:hey|milo|please|can you|could you|would you)\s+)*(?:turn|move|look)(?:\s+your head)?(?:\s+to)?(?:\s+the)?\s+(left|right|up|down)(?:\s+please)?$/);
    return direction?'look_'+direction[1]:null;
  }
  const duration=action=>action==='demonstrate'?8:action==='nod'||action==='shake'?1.2:1.6;
  function pose(action,time,home){
    const target={...home};delete target.face;
    if(action==='nod')target.tilt+=Math.sin(Math.PI*2*Math.min(1,time/1.2))*10;
    else if(action==='shake')target.pan+=Math.sin(Math.PI*2*Math.min(1,time/1.2))*14;
    else if(action==='demonstrate'){
      const steps=[[-25,0],[0,0],[25,0],[0,0],[0,-20],[0,0],[0,20],[0,0]];
      const index=Math.min(7,Math.floor(Math.max(0,time))),fraction=ease(time-index);
      const from=index?steps[index-1]:[0,0],to=steps[index];
      target.pan+=from[0]+(to[0]-from[0])*fraction;
      target.tilt+=from[1]+(to[1]-from[1])*fraction;
    }else{
      const wave=Math.sin(Math.PI*Math.min(1,time/1.6));
      if(action==='look_left')target.pan-=25*wave;
      if(action==='look_right')target.pan+=25*wave;
      if(action==='look_up')target.tilt-=20*wave;
      if(action==='look_down')target.tilt+=20*wave;
    }
    target.pan=bounded(target.pan,90);target.tilt=bounded(target.tilt,90);
    return target;
  }
  window.miloBody={speechAction,requestAction,duration,pose};
})();

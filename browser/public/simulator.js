'use strict';
(() => {
  const el = id => document.getElementById(id);
  const storageKey = 'milo.editor.animations.v1';
  const emotions = ['neutral','happy','curious','excited','surprised','sad','thinking'];
  const axes = {x:['X',-250,250],y:['Y',-200,200],z:['Z',-300,300],pan:['Pan (Y)',-180,180],tilt:['Tilt (X)',-90,90],roll:['Roll (Z)',-90,90]};
  const zero = () => ({x:0,y:0,z:0,pan:0,tilt:0,roll:0,emotion:'neutral'});
  const faceChannels=['blinkLeft','blinkRight','jawOpen','smile','brow'];
  const copy = value => JSON.parse(JSON.stringify(value));
  const clamp = (n,min,max) => Math.max(min,Math.min(max,n));
  const snap = n => Math.round(n*100)/100;
  const blank = () => ({id:crypto.randomUUID(),name:'Untitled',duration:5,easing:'smooth',keys:[{time:0,pose:zero()}]});
  let clips=[], clip=blank(), pose=zero(), time=0, selected=null, playing=false, frame=0, last=0, dirty=false, poseDirty=false;
  let view={x:-10,y:-18,zoom:1};
  function notice(message){el('editor-status').textContent=message;}
  function validateClip(value){
    if(!value || typeof value.name!=='string' || !value.name.trim() || value.name.length>60 || !Number.isFinite(value.duration) || value.duration<.1 || value.duration>60 || !['linear','smooth','step'].includes(value.easing) || !Array.isArray(value.keys) || value.keys.length>2000)throw Error('Invalid animation');
    let previous=-1;
    const keys=value.keys.map(key=>{
      if(!Number.isFinite(key.time)||key.time<0||key.time>value.duration||key.time<=previous||!key.pose||!emotions.includes(key.pose.emotion))throw Error('Invalid keyframe');
      previous=key.time;const p={emotion:key.pose.emotion};
      for(const [axis,[,min,max]] of Object.entries(axes)){const n=key.pose[axis];if(!Number.isFinite(n)||n<min||n>max)throw Error('Invalid '+axis);p[axis]=n;}
      if(key.pose.face){p.face={};for(const channel of faceChannels){const n=key.pose.face[channel];if(!Number.isFinite(n)||n<0||n>1)throw Error('Invalid face channel');p.face[channel]=n;}}
      return {time:key.time,pose:p};
    });
    return {id:typeof value.id==='string'?value.id:crypto.randomUUID(),name:value.name.trim(),duration:value.duration,easing:value.easing,keys};
  }
  function saveStorage(next){try{localStorage.setItem(storageKey,JSON.stringify({version:1,clips:next}));return true;}catch{notice('Storage full. Export animations to keep a copy.');return false;}}
  function markDirty(){dirty=true;el('dirty-indicator').textContent='Unsaved';}
  function paintPose(){
    el('rig').style.transform=`translate3d(${pose.x}px,${-pose.y}px,${pose.z}px)`;
    el('pan-joint').style.transform=`rotateY(${pose.pan}deg)`;
    el('roll-joint').style.transform=`rotateZ(${pose.roll}deg)`;
    el('tilt-joint').style.transform=`rotateX(${pose.tilt}deg)`;
    for(const axis of Object.keys(axes)){el(axis+'-range').value=pose[axis];el(axis+'-number').value=snap(pose[axis]);}
    el('robot').className='robot '+pose.emotion;el('emotion').textContent=pose.emotion;
    el('screen').classList.toggle('tracked-face',!!pose.face);
    if(pose.face){
      el('screen').style.setProperty('--left-open',Math.max(.08,1-pose.face.blinkRight));
      el('screen').style.setProperty('--right-open',Math.max(.08,1-pose.face.blinkLeft));
      el('screen').style.setProperty('--jaw-open',(3+pose.face.jawOpen*35)+'px');
      el('screen').style.setProperty('--smile-width',(57+pose.face.smile*25)+'px');
      el('screen').style.setProperty('--brow-lift',(-pose.face.brow*10)+'px');
    }
    document.querySelectorAll('[data-emotion]').forEach(b=>b.classList.toggle('selected',b.dataset.emotion===pose.emotion));
    el('pose-readout').textContent=`X ${snap(pose.x)}  Y ${snap(pose.y)}  Z ${snap(pose.z)}  |  ${snap(pose.pan)}° / ${snap(pose.tilt)}° / ${snap(pose.roll)}°`;
  }
  function sample(t,source=clip){
    if(!source.keys.length)return zero();
    const placement=source.keys[0].pose;
    const fixed=p=>({...copy(p),x:placement.x,y:placement.y,z:placement.z});
    if(t<=source.keys[0].time)return fixed(source.keys[0].pose);
    const next=source.keys.findIndex(k=>k.time>t);
    if(next<0)return fixed(source.keys.at(-1).pose);
    const a=source.keys[next-1],b=source.keys[next];let u=(t-a.time)/(b.time-a.time);
    if(source.easing==='smooth')u=u*u*(3-2*u);if(source.easing==='step')u=0;
    const result={x:placement.x,y:placement.y,z:placement.z,emotion:a.pose.emotion};
    for(const axis of ['pan','tilt','roll'])result[axis]=a.pose[axis]+(b.pose[axis]-a.pose[axis])*u;
    if(a.pose.face||b.pose.face){result.face={};for(const channel of faceChannels){const av=a.pose.face?.[channel]||0,bv=b.pose.face?.[channel]||0;result.face[channel]=av+(bv-av)*u;}}
    return result;
  }
  function clock(t){return '00:'+t.toFixed(2).padStart(5,'0');}
  function paintTime(){el('time-input').value=snap(time);el('time-display').textContent=clock(time)+' / '+clock(clip.duration);el('playhead').style.left=time/clip.duration*100+'%';}
  function seek(t){time=clamp(Number.isFinite(t)?t:0,0,clip.duration);pose=sample(time);poseDirty=false;paintPose();paintTime();}
  function pause(){playing=false;cancelAnimationFrame(frame);el('play-clip').textContent='Play';el('motion').textContent='Still';}
  function tick(now){if(!playing)return;let next=time+(now-last)/1000;last=now;if(next>=clip.duration){if(el('loop').checked)next%=clip.duration;else{seek(clip.duration);pause();return;}}seek(next);frame=requestAnimationFrame(tick);}
  function selectKey(k){pause();selected=k;seek(k.time);paintKeys();}
  function paintKeys(){
    el('keys').replaceChildren();
    for(const k of clip.keys){const b=document.createElement('button');b.className='key'+(k===selected?' selected':'');b.style.left=k.time/clip.duration*100+'%';b.title=clock(k.time)+' · '+k.pose.emotion;b.setAttribute('aria-label','Key at '+k.time+' seconds');b.onclick=e=>{e.stopPropagation();selectKey(k);};el('keys').append(b);}
    el('remove-key').disabled=el('move-key').disabled=el('key-time').disabled=!selected||!!window.miloEditor?.active;
    el('key-time').value=selected?selected.time:'';
    el('key-detail').textContent=selected?selected.pose.emotion+' · '+clip.keys.length+' keys':clip.keys.length+' keys';
  }
  function paintTimeline(){
    el('ruler').replaceChildren();for(let i=0;i<=5;i++){const mark=document.createElement('span');mark.className='tick';mark.style.left=i*20+'%';mark.textContent=snap(clip.duration*i/5)+'s';el('ruler').append(mark);}
    el('time-input').max=el('key-time').max=clip.duration;paintKeys();paintTime();
  }
  function paintLibrary(){el('clip-list').replaceChildren();for(const saved of clips){const b=document.createElement('button');b.className='clip-row'+(saved.id===clip.id?' selected':'');const name=document.createElement('span'),meta=document.createElement('small');name.textContent=saved.name;meta.textContent=saved.duration+'s · '+saved.keys.length;b.append(name,meta);b.onclick=()=>{if(stash())load(saved);};el('clip-list').append(b);}window.dispatchEvent(new Event('milo:clips-changed'));}
  function save(){
    if(poseDirty){notice('Pose not keyed. Press Set key before saving.');return false;}
    const name=el('clip-name').value.trim();if(!name){notice('Enter an animation name.');el('clip-name').focus();return false;}
    clip.name=name;const next=clips.filter(c=>c.id!==clip.id);next.push(copy(clip));if(!saveStorage(next))return false;clips=next;dirty=false;el('dirty-indicator').textContent='';paintLibrary();notice('Saved '+clip.name);return true;
  }
  function stash(){return (!dirty&&!poseDirty)||save();}
  function load(value){pause();clip=copy(value);selected=null;dirty=poseDirty=false;el('clip-name').value=clip.name;el('duration').value=clip.duration;el('easing').value=clip.easing;el('dirty-indicator').textContent='';seek(0);paintTimeline();paintLibrary();}
  function changePose(axis,value){pause();pose[axis]=clamp(value,axes[axis][1],axes[axis][2]);poseDirty=true;paintPose();notice('Pose changed · Set key to record');}
  for(const [axis,[label,min,max]] of Object.entries(axes)){
    const row=document.createElement('div');row.className='control';const caption=document.createElement('label');caption.textContent=label;caption.htmlFor=axis+'-number';row.append(caption);
    for(const type of ['range','number']){const input=document.createElement('input');input.type=type;input.id=axis+'-'+type;input.min=min;input.max=max;input.step=1;input.value=0;input.setAttribute('aria-label',label+(type==='range'?' slider':''));input.addEventListener(type==='range'?'input':'change',()=>{const n=Number(input.value);if(Number.isFinite(n))changePose(axis,n);});row.append(input);}
    el(['x','y','z'].includes(axis)?'position-controls':'rotation-controls').append(row);
  }
  document.querySelectorAll('[data-emotion]').forEach(b=>b.addEventListener('click',()=>{if(runSession)return;pause();pose.emotion=b.dataset.emotion;delete pose.face;poseDirty=true;paintPose();notice('Expression changed · Set key to record');}));
  el('add-key').onclick=()=>{pause();time=snap(time);const existing=clip.keys.find(k=>Math.abs(k.time-time)<.005);if(existing){existing.pose=copy(pose);selected=existing;}else{selected={time,pose:copy(pose)};clip.keys.push(selected);clip.keys.sort((a,b)=>a.time-b.time);}poseDirty=false;markDirty();paintKeys();paintTime();notice('Key set at '+clock(time));};
  el('remove-key').onclick=()=>{if(!selected)return;pause();clip.keys=clip.keys.filter(k=>k!==selected);selected=null;markDirty();seek(time);paintKeys();};
  el('move-key').onclick=()=>{if(!selected)return;const n=Number(el('key-time').value);if(!Number.isFinite(n)||n<0||n>clip.duration){notice('Key time must be within the clip.');return;}const t=snap(n);if(clip.keys.some(k=>k!==selected&&Math.abs(k.time-t)<.005)){notice('A key already exists at that time.');return;}pause();selected.time=t;clip.keys.sort((a,b)=>a.time-b.time);markDirty();seek(t);paintKeys();};
  el('reset-pose').onclick=()=>{pause();pose=zero();poseDirty=true;paintPose();notice('Pose reset · Set key to record');};
  el('play-clip').onclick=()=>{if(playing){pause();return;}if(poseDirty){notice('Set key before playing to keep this pose.');return;}if(!clip.keys.length){notice('Set a key first.');return;}if(time>=clip.duration)seek(0);playing=true;last=performance.now();el('play-clip').textContent='Pause';el('motion').textContent='Playing';frame=requestAnimationFrame(tick);};
  el('stop-clip').onclick=()=>{pause();seek(0);};el('rewind').onclick=()=>{pause();seek(0);};
  el('time-input').onchange=()=>{pause();selected=null;seek(Number(el('time-input').value));paintKeys();};
  function timelineSeek(e){const bounds=el('key-track').getBoundingClientRect();pause();selected=null;seek(snap(clamp((e.clientX-bounds.left)/bounds.width,0,1)*clip.duration));paintKeys();}
  el('timeline').onpointerdown=e=>{if(e.target.closest('.key'))return;timelineSeek(e);el('timeline').setPointerCapture(e.pointerId);};
  el('timeline').onpointermove=e=>{if(el('timeline').hasPointerCapture(e.pointerId))timelineSeek(e);};
  el('duration').onchange=()=>{pause();const d=snap(clamp(Number(el('duration').value)||.1,.1,60));if(clip.keys.some(k=>k.time>d)){el('duration').value=clip.duration;notice('Move or delete keys beyond the new duration first.');return;}clip.duration=d;el('duration').value=d;markDirty();seek(Math.min(time,d));paintTimeline();};
  el('easing').onchange=()=>{pause();clip.easing=el('easing').value;markDirty();seek(time);};
  el('clip-name').oninput=markDirty;el('save-clip').onclick=save;
  el('new-clip').onclick=()=>{if(!stash())return;load(blank());markDirty();notice('New animation');};
  el('delete-clip').onclick=()=>{const next=clips.filter(c=>c.id!==clip.id);if(!saveStorage(next))return;clips=next;load(clips[0]||blank());notice('Animation deleted');};
  el('export-clips').onclick=()=>{if(poseDirty){notice('Set key before exporting this pose.');return;}const name=el('clip-name').value.trim();if(!name){notice('Enter an animation name.');return;}const exported=[...clips.filter(c=>c.id!==clip.id),{...copy(clip),name}];const url=URL.createObjectURL(new Blob([JSON.stringify({version:1,clips:exported},null,2)],{type:'application/json'}));const a=document.createElement('a');a.href=url;a.download='milo-animations.json';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);notice('Animations exported');};
  el('import-clips').onclick=()=>el('import-file').click();
  el('import-file').onchange=async()=>{try{const file=el('import-file').files[0];if(!file)return;if(file.size>5_000_000)throw Error('File exceeds 5 MB');const data=JSON.parse(await file.text());if(data.version!==1||!Array.isArray(data.clips)||data.clips.length>100)throw Error('Unsupported animation file');const incoming=data.clips.map(validateClip).map(c=>({...c,id:crypto.randomUUID()}));if(!stash())return;const next=[...clips,...incoming];if(!saveStorage(next))return;clips=next;if(incoming.length)load(incoming[0]);else paintLibrary();notice('Imported '+incoming.length+' animations');}catch(e){notice('Import failed: '+e.message);}finally{el('import-file').value='';}};
  function paintCamera(){const scale=Math.min(el('viewport').clientWidth/520,el('viewport').clientHeight/550,1.2)*view.zoom;el('camera').style.transform=`scale(${scale}) rotateX(${view.x}deg) rotateY(${view.y}deg)`;el('view-label').textContent=view.x===0&&view.y===0?'Front':'Perspective';}
  el('front-view').onclick=()=>{view={x:0,y:0,zoom:1};paintCamera();};el('perspective-view').onclick=el('reset-view').onclick=()=>{view={x:-10,y:-18,zoom:1};paintCamera();};
  new ResizeObserver(paintCamera).observe(el('viewport'));
  let drag=null;
  el('viewport').onpointerdown=e=>{if(e.button!==0)return;const moving=!!e.target.closest('#screen');pause();drag={x:e.clientX,y:e.clientY,pose:copy(pose),view:{...view},mode:moving?(e.shiftKey?'rotate':'move'):'orbit'};el('viewport').setPointerCapture(e.pointerId);e.preventDefault();};
  el('viewport').onpointermove=e=>{if(!drag||(window.miloEditor?.active&&drag.mode!=='orbit'))return;const dx=e.clientX-drag.x,dy=e.clientY-drag.y;if(drag.mode==='orbit'){view.y=drag.view.y+dx*.4;view.x=clamp(drag.view.x-dy*.4,-80,80);paintCamera();return;}if(drag.mode==='rotate'){pose.pan=clamp(drag.pose.pan+dx*.5,-180,180);pose.tilt=clamp(drag.pose.tilt-dy*.5,-90,90);}else{const scale=Math.min(el('viewport').clientWidth/520,el('viewport').clientHeight/550,1.2)*view.zoom;const ry=view.y*Math.PI/180,rx=view.x*Math.PI/180;pose.x=clamp(drag.pose.x+dx/scale*Math.cos(ry),-250,250);pose.y=clamp(drag.pose.y-dy/scale*Math.cos(rx),-200,200);pose.z=clamp(drag.pose.z+dx/scale*Math.sin(ry)+dy/scale*Math.sin(rx),-300,300);}poseDirty=true;paintPose();notice('Pose changed · Set key to record');};
  el('viewport').onpointerup=el('viewport').onpointercancel=()=>{drag=null;};
  el('viewport').addEventListener('wheel',e=>{e.preventDefault();view.zoom=clamp(view.zoom*Math.exp(-e.deltaY*.001),.4,2.5);paintCamera();},{passive:false});
  document.addEventListener('keydown',e=>{if(e.target.matches('input,textarea,select'))return;if(e.code==='Space'){e.preventDefault();el('play-clip').click();}if(e.key.toLowerCase()==='k'){e.preventDefault();el('add-key').click();}if(e.key==='Delete'&&el('timeline').contains(document.activeElement))el('remove-key').click();});
  window.addEventListener('beforeunload',e=>{if(dirty||poseDirty){e.preventDefault();e.returnValue='';}});
  document.addEventListener('visibilitychange',()=>{if(document.hidden)pause();});
  try{const saved=JSON.parse(localStorage.getItem(storageKey)||'null');if(saved){if(saved.version!==1||!Array.isArray(saved.clips))throw Error('Invalid library');clips=saved.clips.map(validateClip);}}catch{notice('Saved library could not be loaded. Import a backup.');}
  // Camera recording uses the same pose schema, storage, and playback path.
  // Lock editing while streaming to prevent scrubbing/deleting a take mid-frame.
  let preview=null, runSession=null, captureActive=false, locked=[];
  function lockEditor(on,runtime=false){
    if(on){locked=[...document.querySelectorAll(runtime?'.fields input,.fields select,#position-controls input,#rotation-controls input,#reset-pose,#add-key,.timeline-panel input,.timeline-panel button,#new-clip,#save-clip,#delete-clip,#export-clips,#import-clips':'.inspector input,.inspector select,.inspector button,.timeline-panel input,.timeline-panel button,#new-clip,#save-clip,#delete-clip,#export-clips,#import-clips')].map(node=>[node,node.disabled]);locked.forEach(([node])=>node.disabled=true);}
    else{locked.forEach(([node,disabled])=>node.disabled=disabled);locked=[];paintKeys();}
    el('timeline').inert=el('clip-list').inert=on;
  }
  window.miloEditor={
    beginPreview(){
      if(runSession)return null;
      if(preview)return copy(preview.pose);
      pause();
      if(poseDirty)el('add-key').click();
      if(!stash())return null;
      preview={pose:copy(pose),time};lockEditor(true);return copy(pose);
    },
    showPose(value){if(!preview)return;pose=copy(value);paintPose();},
    beginCapture(){
      if(!preview)return false;
      const duration=clip.duration;clip={...blank(),name:'Capture '+(clips.length+1),duration,easing:'linear',keys:[]};
      selected=null;time=0;poseDirty=false;captureActive=true;markDirty();
      el('clip-name').value=clip.name;el('easing').value=clip.easing;paintTimeline();paintLibrary();return true;
    },
    record(t,value){
      if(!captureActive)return;
      time=snap(clamp(t,0,clip.duration));pose=copy(value);
      const last=clip.keys.at(-1);
      if(last&&last.time===time)last.pose=copy(value);else if(!last||time>last.time)clip.keys.push({time,pose:copy(value)});
      poseDirty=false;paintPose();paintTime();
      if(clip.keys.length%3===0)paintKeys();
    },
    endPreview(){
      if(!preview)return;
      if(captureActive){clip.duration=Math.max(.1,clip.keys.at(-1)?.time||.1);el('duration').value=clip.duration;poseDirty=false;markDirty();paintTimeline();notice(clip.keys.length+' keys captured');}
      else{pose=preview.pose;time=preview.time;paintPose();paintTime();}
      preview=null;captureActive=false;lockEditor(false);
    },
    beginRun(){
      if(preview||runSession)return null;
      pause();if(poseDirty)el('add-key').click();if(!stash())return null;
      runSession={pose:copy(pose),time};lockEditor(true,true);return copy(pose);
    },
    showRunPose(value){if(!runSession)return;pose={...copy(value),x:runSession.pose.x,y:runSession.pose.y,z:runSession.pose.z};paintPose();},
    endRun(){if(!runSession)return;pose=runSession.pose;time=runSession.time;runSession=null;lockEditor(false);paintPose();paintTime();},
    sampleClip(source,t){return sample(t,source);},
    get savedClips(){return copy(clips);},
    get duration(){return clip.duration;},
    get active(){return !!preview||!!runSession;}
  };
  // Inert does not suppress document-wide shortcuts, so capture them first.
  document.addEventListener('keydown',e=>{if((preview||runSession)&&!e.target.matches('input,textarea,select')&&(e.code==='Space'||e.key.toLowerCase()==='k'||e.key==='Delete')){e.preventDefault();e.stopImmediatePropagation();}},true);
  el('viewport').addEventListener('pointerdown',e=>{if((preview||runSession)&&e.target.closest('#screen')){e.preventDefault();e.stopImmediatePropagation();}},true);
  load(clips[0]||blank());paintCamera();
})();

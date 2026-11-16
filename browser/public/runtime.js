'use strict';
(() => {
  const el=id=>document.getElementById(id),editor=window.miloEditor;
  const emotions=['neutral','happy','curious','excited','surprised','sad','thinking'];
  const mappingKey='milo.app.emotion-clips.v1';
  const copy=value=>JSON.parse(JSON.stringify(value));
  let mappings={};try{mappings=JSON.parse(localStorage.getItem(mappingKey)||'{}')||{};}catch{}
  let active=false,home=null,current=null,gesture=null,raf=0,lastEmotion='neutral',controls=[];
  const smooth=t=>{t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);};
  function renderMappings(){
    const clips=editor.savedClips;el('emotion-mappings').replaceChildren();
    for(const name of emotions){
      const label=document.createElement('label');label.className='mapping-row';label.append(name[0].toUpperCase()+name.slice(1));
      const select=document.createElement('select');select.id='movement-'+name;select.setAttribute('aria-label',name+' movement');
      select.add(new Option('Built-in',''));
      for(const clip of clips)if(clip.keys.length)select.add(new Option(clip.name,clip.id));
      select.value=clips.some(c=>c.id===mappings[name])?mappings[name]:'';
      select.onchange=()=>{mappings[name]=select.value;try{localStorage.setItem(mappingKey,JSON.stringify(mappings));}catch{el('run-status').textContent='Mapping not saved';}};
      label.append(select);el('emotion-mappings').append(label);
    }
  }
  function builtin(name,t){
    const p={...home,emotion:name};delete p.face;
    // Mirrors the app's emotion gestures: nod, tilt, look up, and look down.
    const wave=Math.sin(Math.PI*Math.min(1,t/.9));
    if(name==='happy'||name==='excited')p.tilt+=Math.sin(Math.PI*2*Math.min(1,t/.9))*(name==='excited'?14:8);
    if(name==='curious'||name==='thinking')p.roll-=wave*10;
    if(name==='surprised')p.tilt-=wave*14;
    if(name==='sad')p.tilt+=wave*10;
    p.tilt=Math.max(-90,Math.min(90,p.tilt));p.roll=Math.max(-90,Math.min(90,p.roll));
    return p;
  }
  function triggerEmotion(name,force=false){
    if(!active||!emotions.includes(name))return;
    if(gesture?.action&&!force)return;
    if(!force&&gesture&&lastEmotion===name)return;
    lastEmotion=name;
    const clip=editor.savedClips.find(c=>c.id===mappings[name]&&c.keys.length);
    gesture={name,clip,start:performance.now(),from:copy(current),duration:clip?clip.duration:.9};
    el('run-status').textContent=clip?clip.name:name;
  }
  function triggerAction(action,explicit=false){
    if(!['nod','shake','look_left','look_right','look_up','look_down','demonstrate'].includes(action))return;
    if(explicit&&!active)start();
    if(!active)return;
    if(gesture?.action==='demonstrate'&&!explicit)return;
    gesture={action,name:lastEmotion,start:performance.now(),from:copy(current),duration:window.miloBody.duration(action)};
    el('run-status').textContent=action==='demonstrate'?'Showing left, right, up and down':action.replaceAll('_',' ');
  }
  function tick(now){
    if(!active)return;
    let target={...home,emotion:lastEmotion};delete target.face;
    if(gesture){
      const elapsed=(now-gesture.start)/1000;
      target=gesture.action?window.miloBody.pose(gesture.action,elapsed,home):gesture.clip?editor.sampleClip(gesture.clip,Math.min(elapsed,gesture.duration)):builtin(gesture.name,elapsed);
      target.emotion=gesture.name;
      // Keep model placement fixed even for older clips containing translation.
      for(const key of ['x','y','z'])target[key]=home[key];
      const enter=smooth(elapsed/.2);
      for(const key of ['pan','tilt','roll'])target[key]=gesture.from[key]+(target[key]-gesture.from[key])*enter;
      if(elapsed>gesture.duration){
        const leave=smooth((elapsed-gesture.duration)/.35);
        for(const key of ['pan','tilt','roll'])target[key]+=(home[key]-target[key])*leave;
        if(leave===1){gesture=null;delete target.face;el('run-status').textContent='Running';}
      }
    }
    current=target;editor.showRunPose(current);raf=requestAnimationFrame(tick);
  }
  function start(){
    if(active)return;
    window.miloCapture?.stop();
    const base=editor.beginRun();if(!base)return;
    home=copy(base);delete home.face;current=copy(home);lastEmotion='neutral';gesture=null;active=true;
    document.body.classList.add('app-running');el('run-app').textContent='Stop app';el('run-app').setAttribute('aria-pressed','true');el('run-status').textContent='Running';
    controls=['camera-toggle','capture-movements','capture-stop','capture-center','capture-ease'].map(id=>[el(id),el(id).disabled]);controls.forEach(([node])=>node.disabled=true);
    raf=requestAnimationFrame(tick);
  }
  function stop(){
    if(!active)return;
    active=false;cancelAnimationFrame(raf);gesture=null;
    window.miloConversation?.stop();editor.endRun();
    controls.forEach(([node,disabled])=>node.disabled=disabled);controls=[];
    document.body.classList.remove('app-running');el('run-app').textContent='Run the app';el('run-app').setAttribute('aria-pressed','false');el('run-status').textContent='';
  }
  window.miloRuntime={start,stop,triggerEmotion,triggerAction,get active(){return active;},stopMotion(){gesture=null;lastEmotion='neutral';if(active)el('run-status').textContent='Running';}};
  el('run-app').onclick=()=>active?stop():start();
  window.addEventListener('milo:emotion',e=>triggerEmotion(e.detail.name,e.detail.force));
  window.addEventListener('milo:action',e=>triggerAction(e.detail.action,e.detail.explicit));
  window.addEventListener('milo:clips-changed',renderMappings);
  document.addEventListener('visibilitychange',()=>{if(document.hidden)stop();});
  renderMappings();
})();

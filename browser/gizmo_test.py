"""Check real MediaPipe marker projection with an off-centre public portrait."""
from pathlib import Path
from playwright.sync_api import sync_playwright, expect
ROOT=Path(__file__).resolve().parents[1]
with sync_playwright() as p:
    browser=p.chromium.launch(channel='msedge',headless=True)
    page=browser.new_page(viewport={'width':1440,'height':950})
    page.route('**/test-portrait.jpg',lambda r:r.fulfill(content_type='image/jpeg',body=(ROOT/'.tools/browser-logs/mediapipe-test-portrait.jpg').read_bytes()))
    page.add_init_script('''navigator.mediaDevices.getUserMedia=async()=>{
      const img=new Image();img.src='/test-portrait.jpg';await img.decode();
      const c=document.createElement('canvas');c.width=640;c.height=480;
      const ctx=c.getContext('2d');ctx.fillStyle='#555';ctx.fillRect(0,0,640,480);
      const w=480*img.width/img.height;ctx.drawImage(img,370-w/2,0,w,480);
      window.fixtureTimer=setInterval(()=>ctx.drawImage(c,0,0),50);return c.captureStream(20);
    };''')
    page.goto('http://127.0.0.1:8000/')
    page.evaluate('''async()=>{const {FaceLandmarker}=await import('/vendor/mediapipe/vision_bundle.mjs');
      const detect=FaceLandmarker.prototype.detectForVideo;
      FaceLandmarker.prototype.detectForVideo=function(...args){const r=detect.apply(this,args);window.faceResult=r;return r;};}''')
    page.locator('#camera-toggle').click()
    expect(page.locator('#capture-status')).to_have_text('Live',timeout=60000)
    page.evaluate('''async()=>{
      const {readFace,projectMarker}=await import('/capture-math.mjs');
      const assert=(ok,message)=>{if(!ok)throw Error(message)};
      const identity=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,-50,1];
      const marker={x:.7,y:.4,eyeSpan:.2,basis:identity};
      const p=projectMarker(marker,600,400,640,480);
      assert(Math.abs(p.x-193.333333)<.001&&Math.abs(p.y-160)<.001,'Mirrored letterbox origin');
      assert(p.axes[0].dx>0&&p.axes[1].dy<0,'X right and Y up');
      assert(p.axes[2].dx===0&&p.axes[2].dy===0&&p.axes[2].depth>0,'Z out of face');
      const a=.4,c=Math.cos(a),s=Math.sin(a);
      const turned=projectMarker({...marker,basis:[c,0,-s,0,0,1,0,0,s,0,c,0,0,0,-50,1]},600,400,640,480);
      assert(turned.axes[2].dx<0&&turned.axes[0].dx>0,'Mirrored yaw arrows');
      const result=readFace(faceResult),v=document.querySelector('#capture-video'),canvas=document.querySelector('#face-marker');
      assert(result.marker.x===faceResult.faceLandmarks[0][168].x,'Origin on nose bridge');
      const origin=projectMarker(result.marker,canvas.clientWidth,canvas.clientHeight,v.videoWidth,v.videoHeight);
      const r=devicePixelRatio,ctx=canvas.getContext('2d');
      const pixels=ctx.getImageData(Math.round((origin.x-6)*r),Math.round((origin.y-6)*r),Math.round(12*r),Math.round(12*r)).data;
      assert(pixels.some((_,i)=>i%4===0&&pixels[i]>235&&pixels[i+1]>235&&pixels[i+2]>235),'Origin ring at projected face centre');
    }''')
    page.screenshot(path=str(ROOT/'.tools/browser-logs/gizmo-alignment.png'))
    page.locator('#gizmo-toggle').uncheck()
    assert page.locator('#face-marker').is_visible()
    assert page.locator('#face-marker').evaluate('(c)=>c.getContext("2d").getImageData(c.width/2,c.height/2,1,1).data[3]>0')
    page.set_viewport_size({'width':1100,'height':820})
    expect(page.locator('#capture-status')).to_have_text('Live')
    page.locator('#capture-stop').click();browser.close()
    print('PASS: real model, nose-bridge origin, mirrored letterboxing, XYZ directions, camera visible with gizmo off, resize and cleanup')

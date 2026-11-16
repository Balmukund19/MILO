"""Exercise the real local MediaPipe model using its public portrait fixture.
No user's camera frames are read or written by this test.
"""
from pathlib import Path
from playwright.sync_api import sync_playwright, expect
ROOT=Path(__file__).resolve().parents[1]
fixture=ROOT/'.tools/browser-logs/mediapipe-test-portrait.jpg'
assert fixture.exists(),'Download https://storage.googleapis.com/mediapipe-assets/portrait.jpg to '+str(fixture)
with sync_playwright() as p:
    browser=p.chromium.launch(channel='msedge',headless=True)
    page=browser.new_page(viewport={'width':1440,'height':950})
    errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.route('**/test-portrait.jpg',lambda r:r.fulfill(content_type='image/jpeg',body=fixture.read_bytes()))
    page.add_init_script('''
    navigator.mediaDevices.getUserMedia=async()=>{
      const img=new Image();img.src='/test-portrait.jpg';await img.decode();
      const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;
      const ctx=canvas.getContext('2d');
      const draw=()=>{const t=performance.now()/700;ctx.fillStyle='#555';ctx.fillRect(0,0,640,480);ctx.save();ctx.translate(320+Math.sin(t)*25,240);ctx.rotate(Math.sin(t)*.08);const w=480*img.width/img.height;ctx.drawImage(img,-w/2,-240,w,480);ctx.restore();};
      draw();window.fixtureDraw=setInterval(draw,33);window.fixtureStream=canvas.captureStream(30);return window.fixtureStream;
    };
    ''')
    page.goto('http://127.0.0.1:8000/')
    page.locator('#duration').fill('1.5');page.locator('#duration').dispatch_event('change')
    page.locator('#capture-movements').click()
    expect(page.locator('#capture-countdown')).to_have_text('3',timeout=60000)
    camera_box=page.locator('#camera-preview').bounding_box()
    scene_box=page.locator('#viewport').bounding_box()
    assert abs(camera_box['width']-scene_box['width'])<=1
    assert camera_box['x']<scene_box['x']
    assert page.locator('#face-marker').evaluate('(c)=>{const d=c.getContext("2d").getImageData(0,0,c.width,c.height).data;return d.some((v,i)=>i%4===3&&v>0)}')
    page.screenshot(path=str(ROOT/'.tools/browser-logs/capture-split-gizmo.png'))
    expect(page.locator('#capture-status')).to_contain_text('keys',timeout=15000)
    assert page.locator('.key').count()>5
    page.locator('#save-clip').click()
    saved=page.evaluate("()=>JSON.parse(localStorage.getItem('milo.editor.animations.v1')).clips.at(-1)")
    keys=saved['keys']
    assert keys[0]['time']==0 and keys[-1]['time']==1.5
    for axis in ('roll',):
        spread=max(k['pose'][axis] for k in keys)-min(k['pose'][axis] for k in keys)
        assert spread>1,(axis,spread)
    assert all('face' in k['pose'] for k in keys)
    assert all(k['pose'][axis]==keys[0]['pose'][axis] for k in keys for axis in ('x','y','z'))
    assert page.evaluate("()=>fixtureStream.getTracks().every(t=>t.readyState==='ended')")
    page.screenshot(path=str(ROOT/'.tools/browser-logs/capture-real-model-tested.png'))
    assert not errors,errors
    print('PASS: real MediaPipe 0.10.35, Android face_landmarker.task, animated public portrait, live motion, facial channels, countdown, recorded keys, camera cleanup; keys:',len(keys))
    browser.close()

"""Capture controller integration checks with a synthetic webcam and face poses.
The real model/fixture check is separate so test fixtures cannot ship as a fallback.
"""
import json,time
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

ROOT=Path(__file__).resolve().parents[1]
URL='http://127.0.0.1:8000/'
MOCK='''
export const FilesetResolver={forVisionTasks:async()=>({})};
export const FaceLandmarker={createFromOptions:async()=>({detectForVideo(video,now){
 if(window.testFaceMissing)return {faceLandmarks:[]};
 const a=Math.sin(now/500)*.35,c=Math.cos(a),s=Math.sin(a);
 return {faceLandmarks:[Array.from({length:468},()=>({x:.5,y:.5,z:0}))],
 facialTransformationMatrixes:[{data:[c,0,-s,0,0,1,0,0,s,0,c,0,Math.sin(now/600)*2,0,-50,1]}],
 faceBlendshapes:[{categories:[{categoryName:'jawOpen',score:(Math.sin(now/300)+1)/2},{categoryName:'eyeBlinkLeft',score:.7},{categoryName:'mouthSmileLeft',score:.8},{categoryName:'mouthSmileRight',score:.8}]}]};
}})};
'''

with sync_playwright() as p:
    browser=p.chromium.launch(channel='msedge',headless=True,args=['--use-fake-device-for-media-stream','--use-fake-ui-for-media-stream'])
    ctx=browser.new_context(permissions=['camera'],viewport={'width':1440,'height':950})
    page=ctx.new_page(); errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.route('**/vendor/mediapipe/vision_bundle.mjs',lambda route:route.fulfill(content_type='text/javascript',body=MOCK))
    page.goto(URL)
    assert page.locator('header').count()==0
    assert page.locator('.viewport-bottom').count()==0
    page.locator('#duration').fill('1.2');page.locator('#duration').dispatch_event('change')
    page.locator('#clip-name').fill('Original')
    page.locator('#save-clip').click()
    page.locator('#capture-movements').click()
    expect(page.locator('#capture-countdown')).to_have_text('3',timeout=10000)
    started=time.monotonic()
    page.wait_for_timeout(1000)
    assert page.locator('#clip-name').input_value()=='Original'
    assert page.locator('#duration').is_disabled()
    assert page.locator('#save-clip').is_disabled()
    expect(page.locator('#capture-status')).to_contain_text('keys',timeout=10000)
    assert time.monotonic()-started>=3.8
    assert page.locator('#capture-stop').is_disabled()
    assert page.locator('#capture-video').evaluate('(v)=>v.srcObject===null')
    assert page.locator('.key').count()>8
    assert page.locator('#clip-name').input_value()!='Original'
    page.locator('#clip-name').fill('Recorded')
    page.locator('#save-clip').click()
    saved=page.evaluate("()=>JSON.parse(localStorage.getItem('milo.editor.animations.v1'))")
    assert len(saved['clips'])==2
    take=saved['clips'][1]
    assert take['keys'][0]['time']==0
    assert take['keys'][-1]['time']==1.2
    assert all('face' in key['pose'] for key in take['keys'])
    assert len({round(k['pose']['pan']) for k in take['keys']})>2
    assert take['keys'][0]['pose']['face']['blinkLeft']>.6
    page.reload()
    page.get_by_role('button',name='Recorded',exact=False).click()
    page.locator('#play-clip').click()
    page.wait_for_timeout(250)
    assert page.locator('#screen').evaluate('(e)=>e.classList.contains("tracked-face")')
    assert float(page.locator('#pan-number').input_value())!=0
    page.locator('#stop-clip').click()
    page.locator('[data-emotion=sad]').click()
    assert not page.locator('#screen').evaluate('(e)=>e.classList.contains("tracked-face")')
    page.locator('#add-key').click();page.locator('#save-clip').click()
    # Cancel the countdown without changing the saved clip.
    name=page.locator('#clip-name').input_value()
    page.locator('#capture-movements').click()
    expect(page.locator('#capture-countdown')).to_be_visible()
    page.locator('#capture-stop').click()
    assert page.locator('#clip-name').input_value()==name
    assert page.locator('#capture-video').evaluate('(v)=>v.srcObject===null')
    # A missing face must not start a countdown or generate keys.
    page.evaluate('()=>window.testFaceMissing=true')
    page.locator('#capture-movements').click()
    expect(page.locator('#capture-status')).to_have_text('Face not found')
    page.wait_for_timeout(400)
    assert page.locator('#capture-countdown').is_hidden()
    page.evaluate('()=>window.testFaceMissing=false')
    expect(page.locator('#capture-countdown')).to_have_text('3')
    expect(page.locator('#capture-status')).to_contain_text('REC',timeout=6000)
    page.wait_for_timeout(200)
    page.evaluate('()=>window.testFaceMissing=true')
    expect(page.locator('#capture-status')).to_contain_text('Face lost',timeout=3000)
    expect(page.locator('#capture-stop')).to_be_disabled(timeout=3000)
    assert page.locator('#capture-video').evaluate('(v)=>v.srcObject===null')
    assert 0<float(page.locator('#duration').input_value())<1.2
    page.locator('#save-clip').click()
    page.evaluate('()=>window.testFaceMissing=false')
    page.locator('#camera-toggle').click()
    expect(page.locator('#capture-status')).to_have_text('Live')
    page.evaluate("()=>{Object.defineProperty(document,'hidden',{configurable:true,get:()=>true});document.dispatchEvent(new Event('visibilitychange'));}")
    expect(page.locator('#capture-stop')).to_be_disabled()
    assert page.locator('#capture-video').evaluate('(v)=>v.srcObject===null')
    page.screenshot(path=str(ROOT/'.tools/browser-logs/capture-tested.png'))
    assert not errors,errors
    # Permission failure releases the editor lock and allows retry.
    denied=ctx.new_page()
    denied.route('**/vendor/mediapipe/vision_bundle.mjs',lambda route:route.fulfill(content_type='text/javascript',body=MOCK))
    denied.add_init_script("navigator.mediaDevices.getUserMedia=async()=>{throw new DOMException('Denied','NotAllowedError');}")
    denied.goto(URL);denied.locator('#camera-toggle').click()
    expect(denied.locator('#capture-status')).to_have_text('Camera permission denied')
    assert denied.locator('#save-clip').is_enabled()
    assert denied.locator('#capture-stop').is_disabled()
    browser.close()
    print('PASS: 3-second countdown, live pose, capture duration, facial channels, save/reload/playback, old-clip preservation, cancellation, face loss, camera cleanup, permission denial, removed text')

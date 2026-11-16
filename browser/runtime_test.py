"""Checks rotation-only capture math and the browser app behavior mode."""
import json,io,wave,base64
from playwright.sync_api import sync_playwright,expect

clip={'id':'happy-test','name':'Happy take','duration':1.5,'easing':'linear','keys':[
    {'time':0,'pose':{'x':0,'y':0,'z':0,'pan':0,'tilt':0,'roll':0,'emotion':'happy'}},
    {'time':1.5,'pose':{'x':200,'y':150,'z':90,'pan':45,'tilt':0,'roll':0,'emotion':'happy'}}]}
with sync_playwright() as p:
    browser=p.chromium.launch(channel='msedge',headless=True,args=['--mute-audio'])
    page=browser.new_page(viewport={'width':1440,'height':950});page.set_default_timeout(8000);errors=[];requests=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.add_init_script('localStorage.setItem("milo.editor.animations.v1",'+json.dumps(json.dumps({'version':1,'clips':[clip]}))+');')
    page.route('**/api/status',lambda r:r.fulfill(json={'token':'test','llm':'ready','asr':'ready','tts':'ready'}))
    page.route('**/api/memory',lambda r:r.fulfill(json={'turns':[{'user':'Remember Pip','speech':'Pip is a dragon.'}],'notes':['Pip is a dragon']}))
    page.route('**/api/cancel',lambda r:r.fulfill(json={'stopped':True}))
    def chat(route):
        requests.append(route.request.post_data_json)
        route.fulfill(json={'response':{'speech':'<Happy> Hello there, welcome to our story. <Sad> I am sorry.'},'metrics':{},'memory':['Pip is a dragon']})
    page.route('**/api/chat',chat)
    page.goto('http://127.0.0.1:8000/')
    page.wait_for_function('()=>!!window.miloRuntime')
    math=page.evaluate('''async()=>{
      const {mapFace,smoothPose}=await import('/capture-math.mjs');
      const face={blinkLeft:0,blinkRight:0,jawOpen:0,smile:0,brow:0};
      const center={x:0,y:0,z:0,pan:0,tilt:0,roll:0,face,emotion:'neutral'};
      const base={x:12,y:23,z:34,pan:0,tilt:0,roll:0,face,emotion:'neutral'};
      const next=mapFace({...center,x:999,y:-999,z:500,pan:25,tilt:20,roll:10},center,base);
      const down=mapFace({...center,tilt:-20},center,base);
      const hard=smoothPose(base,next,16,0),soft=smoothPose(base,next,16,100);
      let split=base;for(let i=0;i<10;i++)split=smoothPose(split,next,10,50);
      const single=smoothPose(base,next,100,50);
      return {next,down,hard,soft,delta:Math.abs(split.pan-single.pan)};
    }''')
    assert [math['next'][k] for k in ['x','y','z']]==[12,23,34]
    assert math['next']['pan']==-25 and math['next']['tilt']==-20 and math['next']['roll']==10
    assert math['down']['tilt']==20
    assert math['hard']['pan']==-25 and -25<math['soft']['pan']<0
    assert math['delta']<1e-9
    page.locator('#app-movements').evaluate('(e)=>e.open=true')
    page.locator('#movement-happy').select_option('happy-test')
    page.reload()
    assert page.locator('#movement-happy').input_value()=='happy-test'
    expect(page.locator('#messages')).to_contain_text('Pip is a dragon.')
    page.locator('#speak').uncheck()
    page.locator('[data-mode=story]').click()
    original=page.locator('#clip-name').input_value()
    page.locator('#run-app').click()
    expect(page.locator('#run-app')).to_have_text('Stop app')
    assert page.locator('#capture-movements').is_disabled()
    assert page.locator('#save-clip').is_disabled()
    assert page.locator('[data-emotion=happy]').is_enabled()
    page.locator('#message').fill('Continue our story')
    page.locator('#send').click()
    expect(page.locator('#run-status')).to_have_text('Happy take')
    page.wait_for_timeout(450)
    assert float(page.locator('#pan-number').input_value())>3
    assert [float(page.locator('#'+k+'-number').input_value()) for k in ('x','y','z')]==[0,0,0]
    assert requests[-1]['mode']=='story'
    assert page.locator('#clip-name').input_value()==original
    assert page.locator('#dirty-indicator').inner_text()==''
    expect(page.locator('#run-status')).to_have_text('sad',timeout=4000)
    page.wait_for_timeout(150)
    assert float(page.locator('#tilt-number').input_value())>0
    page.locator('[data-emotion=thinking]').click()
    page.wait_for_timeout(300)
    assert float(page.locator('#roll-number').input_value())<0
    page.locator('#stop').click()
    page.wait_for_timeout(100)
    assert float(page.locator('#pan-number').input_value())==0
    page.locator('#run-app').click()
    expect(page.locator('#run-app')).to_have_text('Run the app')
    assert page.locator('#save-clip').is_enabled()
    assert page.locator('#capture-movements').is_enabled()
    assert page.locator('#clip-name').input_value()==original
    assert page.locator('#dirty-indicator').inner_text()==''
    # Speech playback must coexist with mapped gestures, and Stop must release it.
    audio=io.BytesIO()
    with wave.open(audio,'wb') as wav:
        wav.setnchannels(1);wav.setsampwidth(2);wav.setframerate(24000);wav.writeframes(b'\0\0'*72000)
    encoded=base64.b64encode(audio.getvalue()).decode()
    page.route('**/api/speak',lambda r:r.fulfill(json={'audio':encoded,'metrics':{}}))
    page.locator('#speak').check()
    page.locator('#run-app').click()
    page.locator('#message').fill('Tell our story aloud')
    page.locator('#send').click()
    expect(page.locator('#mouth')).to_have_class('mouth talking',timeout=5000)
    expect(page.locator('#run-status')).to_have_text('Happy take')
    assert page.locator('#send').is_disabled()
    page.locator('#stop').click()
    expect(page.locator('#mouth')).to_have_class('mouth')
    expect(page.locator('#send')).to_be_enabled()
    page.locator('#run-app').click()
    body=page.evaluate('''()=>{
      const body=window.miloBody,home={x:12,y:23,z:34,pan:0,tilt:0,roll:0};
      return {yes:body.speechAction('Yes, I have a head.'),no:body.speechAction('No, not that one.'),ordinary:body.speechAction('There was no milk in the story.'),
        demo:body.requestAction('Show me how your head moves'),cancel:body.requestAction("Do not demonstrate your head"),
        left:body.pose('demonstrate',1,home),right:body.pose('demonstrate',3,home),up:body.pose('demonstrate',5,home),down:body.pose('demonstrate',7,home),end:body.pose('demonstrate',8,home)};
    }''')
    assert body['yes']=='nod' and body['no']=='shake' and body['ordinary'] is None
    assert body['demo']=='demonstrate' and body['cancel'] is None
    assert body['left']['pan']<0 and body['right']['pan']>0
    assert body['up']['tilt']<0 and body['down']['tilt']>0
    assert body['end']['pan']==0 and body['end']['tilt']==0
    assert [body['left'][k] for k in ('x','y','z')]==[12,23,34]
    page.evaluate("window.miloRuntime.start(); window.miloRuntime.triggerAction('shake')")
    page.wait_for_timeout(300)
    assert abs(float(page.locator('#pan-number').input_value()))>2
    assert float(page.locator('#tilt-number').input_value())==0
    page.evaluate("window.miloRuntime.triggerEmotion('happy')")
    expect(page.locator('#run-status')).to_have_text('shake')
    page.locator('#stop').click();page.wait_for_timeout(100)
    assert float(page.locator('#pan-number').input_value())==0
    page.evaluate("window.miloRuntime.stop();window.miloRuntime.triggerAction('demonstrate',true)")
    assert page.evaluate('window.miloRuntime.active')
    page.locator('#stop').click();page.wait_for_timeout(100)
    assert float(page.locator('#pan-number').input_value())==0
    # The actual speech playback path, rather than only manual gesture triggers.
    for words,action,axis in [('Yes, I have a head.','nod','tilt'),('No, I cannot walk.','shake','pan')]:
        page.route('**/api/chat',lambda route,request,words=words:route.fulfill(json={'response':{'speech':words},'metrics':{},'memory':[]}))
        page.locator('#message').fill('Tell me about your body')
        page.locator('#send').click()
        expect(page.locator('#mouth')).to_have_class('mouth talking',timeout=5000)
        expect(page.locator('#run-status')).to_have_text(action)
        page.wait_for_timeout(250)
        assert abs(float(page.locator('#'+axis+'-number').input_value()))>2
        page.locator('#stop').click();page.wait_for_timeout(100)
        assert float(page.locator('#'+axis+'-number').input_value())==0
    assert not errors,errors
    browser.close()
    print('PASS: fixed placement, corrected pitch/yaw, adjustable frame-independent ease, persistent mappings, saved movement playback, story emotion cues, fallback gestures, conversation restore, stop, editor isolation')

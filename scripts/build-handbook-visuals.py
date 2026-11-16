"""Render publication figures and capture the project UI for the Milo handbook."""
from pathlib import Path
import math,json,shutil,textwrap
from PIL import Image,ImageDraw,ImageFont
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'docs/Milo-Handbook/assets';OUT.mkdir(parents=True,exist_ok=True)
FONT=Path('C:/Windows/Fonts/segoeui.ttf');BOLD=Path('C:/Windows/Fonts/segoeuib.ttf')
def font(size=27,bold=False):return ImageFont.truetype(str(BOLD if bold else FONT),size)
BG='#FAF7F2';INK='#253746';TEAL='#216C73';PEACH='#F5D4B5';PURPLE='#8460BA'
def base(title,subtitle='',height=1000):
    im=Image.new('RGB',(1800,height),BG);d=ImageDraw.Draw(im)
    d.rectangle((0,0,1800,12),fill=TEAL);d.text((70,42),title,font=font(44,True),fill=INK)
    d.text((70,112),subtitle,font=font(25),fill=TEAL)
    return im,d
def box(d,xy,title,text='',fill='white'):
    x,y,w,h=xy;d.rounded_rectangle((x,y,x+w,y+h),radius=18,fill=fill,outline='#CDD5D8',width=2)
    d.text((x+24,y+20),title,font=font(28,True),fill=INK)
    for i,line in enumerate(text.split('\n')):d.text((x+24,y+66+i*34),line,font=font(24),fill=INK)
def arrow(d,start,end,label=''):
    d.line((start,end),fill=TEAL,width=5)
    a=math.atan2(end[1]-start[1],end[0]-start[0])
    pts=[end,(end[0]-20*math.cos(a-.45),end[1]-20*math.sin(a-.45)),(end[0]-20*math.cos(a+.45),end[1]-20*math.sin(a+.45))]
    d.polygon(pts,fill=TEAL)
    if label:d.text(((start[0]+end[0])/2+8,(start[1]+end[1])/2-32),label,font=font(22),fill=TEAL)
def save(im,name):im.save(OUT/(name+'.png'),dpi=(220,220))
im,d=base('Milo: two runtime architectures','Current phone build and local browser lab have different model paths',950)
box(d,(70,200,790,640),'Android phone / physical robot','Android SpeechRecognizer → text\nLocal command router / conversation request\nGPT-4.1 mini → speech + emotion/action tags\nAndroid TTS → speaker + audio-driven mouth\nCameraX + ML Kit → continuous face joystick\nGyroscope + calibration → bounded BLE motors\nSanitized stills → GPT vision',PEACH)
box(d,(940,200,790,640),'Browser / Windows local demo','Browser microphone → 16 kHz WAV\nMoonshine Tiny INT8 → text\nQwen3.5-2B Q4_0 → conversation\nKokoro INT8 / Piper → speech\nMediaPipe → captured animation coefficients\nEditor + timeline → visual joint simulation\nOptional Gemini Live cloud voice')
save(im,'architecture')
im,d=base('The body and its coordinate systems','Illustrative assembly; the browser rig is a simulator, not a mechanical drawing',1050)
d.rounded_rectangle((550,230,1300,590),radius=40,fill=PEACH,outline=INK,width=9)
for x in [770,1080]:
    d.ellipse((x-73,325,x+73,470),fill='white',outline='#CCC',width=5);d.ellipse((x-48,350,x+48,446),fill='black');d.ellipse((x+10,360,x+30,380),fill='white')
d.arc((840,465,1000,545),0,180,fill='#9E4038',width=10)
d.rectangle((1305,370,1375,530),fill=PURPLE);d.line((1340,530,1340,730,940,730,940,870),fill=INK,width=24)
d.ellipse((910,700,970,760),fill=PURPLE);d.rectangle((880,850,1000,920),fill=PURPLE);d.polygon([(920,920),(960,920),(1090,1010),(790,1010)],fill='#474348')
arrow(d,(430,300),(545,360));d.text((75,230),'Phone = face, camera,',font=font(28,True),fill=INK);d.text((75,270),'microphones, speaker, compute',font=font(25),fill=INK)
arrow(d,(1470,455),(1376,455));d.text((1460,370),'Pitch / tilt',font=font(27,True),fill=INK)
arrow(d,(1450,735),(970,735));d.text((1460,675),'Roll joint',font=font(27,True),fill=INK)
arrow(d,(510,910),(875,885));d.text((75,870),'Yaw / pan: left ↔ right',font=font(27,True),fill=INK)
save(im,'hardware')
im,d=base('One spoken turn on the phone','Microphone capture is paused during the robot reply; the status lives in the menu',720)
steps=[('Listen','Android ASR\nCall session active'),('Recognize','Words accepted\nReject filler-only'),('Route','Local action or\nGPT conversation'),('Perform','Emotion beats\nTTS + mouth'),('Resume','Retry / listen\nSame call token')]
for i,(a,b) in enumerate(steps):
    x=60+i*345;box(d,(x,240,305,240),a,b,PEACH if i%2==0 else 'white')
    if i<4:arrow(d,(x+307,355),(x+340,355))
d.text((70,580),'End call / Stop / leave app invalidate delayed callbacks and cancel stale work.',font=font(28),fill=INK);save(im,'voice-pipeline')
im,d=base('The face-position joystick','Farther from center → faster correction; near center → slower; dropout → neutral',1000)
d.rectangle((90,230,850,865),fill='#EEF2F1',outline=INK,width=3)
cx,cy=470,548;d.line((cx,230,cx,865),fill='#9FAEB3',width=2);d.line((90,cy,850,cy),fill='#9FAEB3',width=2)
d.ellipse((cx-12,cy-12,cx+12,cy+12),fill=TEAL)
d.rounded_rectangle((180,310,345,470),radius=30,outline=PURPLE,width=7);arrow(d,(265,390),(cx-15,cy-15),'center error')
box(d,(960,245,750,225),'Proportional correction','Neutral zone: ±0.02 normalized units\nSign learned from optical calibration\nSpeed rises with face-center distance')
box(d,(960,500,750,290),'Between detections','Alpha-beta position / velocity prediction\nPrediction lead ≤80 ms\nReal observation timestamp is preserved\nHold ≤150 ms; fade; stop by 300 ms')
save(im,'joystick')
im,d=base('Tracking response and detection freshness','Analytical illustrations of configured behavior, not measured device traces',900)
for ox,title in [(90,'Command magnitude vs center error'),(990,'Confidence vs detection age')]:
    d.text((ox,220),title,font=font(27,True),fill=INK);d.line((ox+40,720,ox+700,720),fill=INK,width=3);d.line((ox+40,720,ox+40,300),fill=INK,width=3)
pts=[(130+x*660,720-max(0,min(1,(x-.02)/.63))*380) for x in [i/100 for i in range(101)]];d.line(pts,fill=TEAL,width=7)
d.text((100,765),'0       center error (normalized)       1.0',font=font(25),fill=INK)
pts=[(1030+a/350*660,720-(1 if a<=150 else max(0,(300-a)/150))*380) for a in range(351)];d.line(pts,fill=PURPLE,width=7)
d.text((990,765),'0          150          300          350 ms',font=font(25),fill=INK);save(im,'tracking-curves')
im,d=base('Movement ownership and final motor guard','Only one behavior owns the drive command at a time',1060)
names=['Calibration pulse','Session locked → zero','Sleep / wake','Photo / positioning sequence','Timed manual movement','Live drift / return','Face joystick or speech motion','Final guard → BLE transport']
for i,name in enumerate(names):
    box(d,(100,195+i*96,810,78),name,fill=PEACH if i in (1,7) else 'white')
    if i<7:arrow(d,(505,274+i*96),(505,289+i*96))
box(d,(1030,240,650,535),'Checks at the hardware boundary','Connected and explicitly armed\nRecent command ≤300 ms\nRecent link telemetry ≤500 ms\nFinite values and valid limits\nOutward motion blocked at boundary\nSpeed and acceleration clamps\nZero command bypasses ramp')
d.text((1030,835),'The lower rows are selected only when',font=font(25),fill=INK);d.text((1030,872),'higher-priority behavior does not own motion.',font=font(25),fill=INK);save(im,'motor-priority')
im,d=base('Calibration is a session permission','Connection alone never authorizes ordinary motor movement',810)
steps=[('Connect','Movement locked'),('Mark rest','Visible stationary face'),('Optical pulses','Learn image axis signs'),('Gyro axes','Learn yaw / pitch axes')]
for i,(a,b) in enumerate(steps):box(d,(60+i*430,220,390,175),a,b); 
for i in range(3):arrow(d,(450+i*430,307),(485+i*430,307))
box(d,(420,490,970,210),'Both measurements pass → movements unlocked','Reconnect, Stop, app restart, sensor loss → lock again',PEACH)
arrow(d,(1480,397),(1280,485));save(im,'calibration')
im,d=base('Visual request routing','Location and requested subject decide the camera action',1040)
box(d,(620,195,560,130),'Recognized voice or typed request')
choices=[('Table / sketch / laptop','Down tilt + still capture','Only discuss requested subject'),('Here / face / hands','Front camera, no head move','Answer the visible subject'),('Behind Milo','Rear camera, no head move','Concise rear scene'),('Look around','Left / right / front captures','One combined answer')]
for i,(a,b,c) in enumerate(choices):
    x=60+i*435;box(d,(x,455,395,280),a,b+'\n'+c,PEACH if i==0 else 'white');arrow(d,(900,326),(x+197,450))
box(d,(360,830,1080,140),'Unclear location → one clarification','A yes resolves the pending table question once; do not repeat it.')
save(im,'visual-routing')
im,d=base('Table photo sequence','Default down target: current pitch +70°, clamped to configured clearance',1040)
steps=[('Save state','Follow + camera + pose'),('Pause follow','Exclusive motor ownership'),('Down / settle','Fresh gyro + quiet camera'),('Capture / sanitize','Oriented JPEG, max 1280 px'),('GPT / speak','Subject-specific response'),('Return / restore','Saved pose and follow setting')]
for i,(a,b) in enumerate(steps):
    col=i%3;row=i//3;x=65+col*575;y=240+row*340;box(d,(x,y,520,240),a,b,PEACH if i in (0,5) else 'white')
    if col<2:arrow(d,(x+521,y+115),(x+568,y+115))
arrow(d,(1475,482),(1475,570));d.text((75,950),'Errors recover toward the saved pose when feedback is valid; Stop cancels and locks movement.',font=font(26),fill=INK);save(im,'photo-sequence')
im,d=base('Look around: three views in one request','Yaw is relative to the saved starting heading; pitch remains fixed',880)
for i,(a,b) in enumerate([('Left','home yaw −90°'),('Right','home yaw +90°'),('Front','home yaw')]):
    box(d,(80+i*565,230,510,220),a,b,PEACH);arrow(d,(335+i*565,452),(900,630))
box(d,(400,635,1000,150),'One GPT call with left / right / front labels','Combine descriptions; avoid double-counting; restore follow.');save(im,'look-around')
im,d=base('Natural live behavior','Intervals are configured timing, not a promise that every face remains visible',1050)
phases=[('Attentive','Face joystick owns attention'),('Drift','Slow left/right/diagonal glances'),('Return','Saved face-facing yaw / pitch'),('Sleep','Every second completed route'),('Wake','Quick return before interaction')]
for i,(a,b) in enumerate(phases):
    y=210+i*152;box(d,(130,y,1050,125),a,b,PEACH if i in(0,4) else 'white')
    if i<4:arrow(d,(655,y+126),(655,y+146))
box(d,(1270,290,450,480),'Interruptions','Non-filler ASR words\nCamera edge\nFace loss >450 ms\nManual / photo request\nStop / sensor loss\nCancel stale callbacks')
save(im,'live-state')
im,d=base('Bounded idle anchor','The latest stable face-facing pose is frozen before an idle route',1000)
cx,cy=520,580;r=315;d.ellipse((cx-r,cy-r,cx+r,cy+r),fill='#E9F0EF',outline=TEAL,width=5)
d.line((cx-r,cy,cx+r,cy),fill='#AAB8BC',width=3);d.line((cx,cy-r,cx,cy+r),fill='#AAB8BC',width=3)
d.ellipse((cx-10,cy-10,cx+10,cy+10),fill=INK);d.text((cx+20,cy+8),'saved anchor',font=font(26),fill=INK)
for x,y in [(-18,0),(18,0),(16,-10),(-16,-8),(12,7),(-22,0),(20,-6)]:
    px,py=cx+x*4.5,cy+y*4.5;d.ellipse((px-8,py-8,px+8,py+8),fill=PURPLE)
d.text((160,930),'60° radial boundary; targets use a 58° margin',font=font(26),fill=TEAL)
box(d,(995,300,700,475),'The bound is not field-of-view','Normal yaw: ±67.5°\nNormal pitch: ±37.5°\nSleep respects configured down clearance\nEarly return when a face nears the edge\nActual visibility depends on lens / distance\nFeedback failure stops the behavior')
save(im,'idle-anchor')
im,d=base('Face privacy: the upload boundary','Conceptual illustration with synthetic graphics; no person is depicted',900)
for ox,title,masked in [(100,'Oriented still',False),(1010,'Sanitized JPEG',True)]:
    box(d,(ox,225,660,500),title,fill=PEACH)
    d.ellipse((ox+220,340,ox+440,585),fill='#C99475');d.arc((ox+210,305,ox+450,535),180,360,fill='#3B2921',width=35)
    d.rounded_rectangle((ox+150,585,ox+505,700),radius=25,fill='#216C73')
    if masked:
        for y in range(370,560,23):
            for x in range(ox+232,ox+426,24):d.rectangle((x,y,x+24,y+23),fill=['#C68F76','#D09C83','#BA8875'][(x+y)%3])
    else:
        d.ellipse((ox+270,420,ox+285,435),fill=INK);d.ellipse((ox+372,420,ox+387,435),fill=INK);d.arc((ox+285,460,ox+380,520),0,180,fill=INK,width=5)
arrow(d,(765,460),(1000,460),'all detected faces')
d.text((100,785),'Accurate detector → padded coarse averaging → interpolation → JPEG → API',font=font(28),fill=INK)
d.text((100,834),'Detector errors reject capture. Missed faces and scene clues remain limitations.',font=font(25),fill=TEAL);save(im,'privacy')
im,d=base('Sentence-level expression and voice','Emotion controls the face and prosody; speech audio controls mouth opening',820)
for i,(a,b,c) in enumerate([('Curiosity','What is behind the tiny door?','curious'),('Suspense','The door began to open.','suspense'),('Surprise','A little bunny hopped out!','excited'),('Resolution','Then they curled up together.','calm')]):
    x=60+i*435;box(d,(x,260,390,290),a,b+'\n<'+c+'>',PEACH if i%2==0 else 'white')
    if i<3:arrow(d,(x+392,402),(x+430,402))
d.text((70,640),'Each sentence: artwork + TTS rate/pitch + synchronized mouth + 110 ms pause',font=font(27),fill=INK);save(im,'story-beats')
im,d=base('Animation timeline: authored and captured','Numeric channels interpolate; expression holds until its next key',860)
d.line((140,450,1660,450),fill=TEAL,width=6)
for i,(t,label) in enumerate([(0,'Rest'),(1,'Look left'),(2,'Rest'),(3,'Look right'),(4,'Return')]):
    x=140+i*380;d.polygon([(x,430),(x+20,450),(x,470),(x-20,450)],fill=PURPLE);d.text((x-55,510),str(t)+' s',font=font(27),fill=INK);d.text((x-65,565),label,font=font(25),fill=INK)
box(d,(180,660,1430,130),'Capture up to 15 keyframes/second','3-second centered countdown; ease is baked into recorded rotations.');save(im,'timeline')
im,d=base('Version evolution','Milestones reconstructed from saved artifacts, project notes, and change requests',1060)
items=[('Early simulator','Local motion / face / bundled model experiments'),('0.3.5–0.3.8','Cloud demo, startup fixes, expressive Android voice'),('0.3.9–0.3.13','Calibration lock, sketch photos, ASR trials, sleepy idle'),('0.3.14–0.3.17','Voice rollback, menu status, visual commands, credits'),('0.3.18–0.3.20','Attentive tuning, face privacy, continuous joystick'),('0.3.21–0.3.22','Merged natural attention, completed-motion follow restore')]
for i,(a,b) in enumerate(items):
    y=210+i*132;box(d,(140,y,1500,112),a,b,PEACH if i==5 else 'white')
save(im,'versions')
im,d=base('GPT cost composition','Example budget only: 2,000 prompt tokens and 200 output tokens per request',860)
items=[('Text turn',.00112),('One 1280×960 image',.001898),('Three 1280×960 views',.003453)]
for i,(label,cost) in enumerate(items):
    y=245+i*145;d.text((85,y),label,font=font(29,True),fill=INK);d.rounded_rectangle((560,y,560+cost/.0035*1040,y+75),radius=10,fill=TEAL if i!=2 else PURPLE);d.text((565,y+85),f'${cost:.6f} per request',font=font(25),fill=INK)
d.text((85,750),'Illustrative standard-rate arithmetic; account usage and actual image sizing decide the bill.',font=font(25),fill=INK);save(im,'cost-chart')
for source,name in [(ROOT/'.tools/android-verification/milo-face-038.png','phone-face-038'),(ROOT/'.tools/android-verification/prosody-038/contact-sheet.png','phone-speech-contact'),(ROOT/'.tools/android-verification/face-reference-sheet.png','face-reference'),(ROOT/'.tools/browser-logs/editor-tested.png','browser-editor-archive'),(ROOT/'.tools/browser-logs/editor-mobile.png','browser-mobile-archive')]:
    if source.exists():shutil.copyfile(source,OUT/(name+'.png'))
print('Figures prepared:',len(list(OUT.glob('*.png'))))
if __name__=='__main__':
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        browser=p.chromium.launch(headless=True,channel='msedge')
        page=browser.new_page(viewport={'width':1600,'height':1000},device_scale_factor=1)
        page.goto('http://127.0.0.1:8000/',wait_until='networkidle',timeout=30000)
        page.screenshot(path=str(OUT/'browser-current-editor.png'),full_page=True)
        page.locator('#app-movements').evaluate('(el)=>el.open=true')
        page.locator('#run-app').click();page.locator('button[data-emotion="happy"]').click();page.wait_for_timeout(350)
        page.screenshot(path=str(OUT/'browser-current-run.png'),full_page=True)
        page.locator('#run-app').click()
        page.set_viewport_size({'width':430,'height':900});page.screenshot(path=str(OUT/'browser-current-mobile.png'),full_page=True)
        browser.close()
    print('Fresh browser screenshots captured without microphone, camera, or paid model calls.')

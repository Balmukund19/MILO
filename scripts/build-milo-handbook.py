"""Compile the illustrated project handbook and verified engineering appendices."""
from pathlib import Path
from collections import Counter
from datetime import datetime,timezone
import ast,re,json,hashlib,xml.etree.ElementTree as ET,zipfile,textwrap
from docx import Document
from docx.shared import Inches,Pt,RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

ROOT=Path(__file__).resolve().parents[1];OUT=ROOT/'docs/Milo-Handbook';ASSETS=OUT/'assets'
DOC=Document();figures=[];inventory=[];function_total=0;source_words=0
EXCLUDED=re.compile(r'(?i)\b(?:codex|agents?|agentic|vibe[ -]?coding|claude[ -]?code|copilot)\b')
def clean(value):
    value=re.sub(r'sk-[A-Za-z0-9_-]{12,}','[credential omitted]',str(value))
    value=re.sub(r'(?i)(?:https://)?[\w.-]+\.ts\.net(?::\d+)?','[private HTTPS host]',value)
    value='\n'.join(line for line in value.splitlines() if not EXCLUDED.search(line))
    return re.sub(r'[\x00-\x08\x0b\x0c\x0e-\x1f]','',value)
def shade(cell,color):
    node=OxmlElement('w:shd');node.set(qn('w:fill'),color);cell._tc.get_or_add_tcPr().append(node)
def p(text='',style=None):
    para=DOC.add_paragraph(clean(text),style);return para
def h(text,level=1):
    heading=DOC.add_heading(clean(text),level)
    if level==1:heading.paragraph_format.page_break_before=True
    return heading
def code(text):
    # Wrap long compact source lines while preserving a visible continuation.
    for line in clean(text).splitlines():
        chunks=textwrap.wrap(line,width=118,replace_whitespace=False,drop_whitespace=False,break_long_words=True,break_on_hyphens=False) or ['']
        for i,chunk in enumerate(chunks):
            para=p(('    '+chunk if i else chunk),'Source code');para.paragraph_format.keep_with_next=False
def table(headers,rows):
    if not rows:return
    t=DOC.add_table(rows=1,cols=len(headers));t.style='Light Shading Accent 1';t.autofit=True
    for cell,label in zip(t.rows[0].cells,headers):cell.text=clean(label);shade(cell,'216C73');
    for cell in t.rows[0].cells:
        for run in cell.paragraphs[0].runs:run.font.color.rgb=RGBColor.from_string('FFFFFF');run.bold=True
    repeat=OxmlElement('w:tblHeader');t.rows[0]._tr.get_or_add_trPr().append(repeat)
    for row in rows:
        cells=t.add_row().cells
        for cell,text in zip(cells,row):
            cell.text=clean(str(text))
            for para in cell.paragraphs:
                para.paragraph_format.space_after=Pt(3)
                for run in para.runs:run.font.size=Pt(9)
        no_split=OxmlElement('w:cantSplit');t.rows[-1]._tr.get_or_add_trPr().append(no_split)
    if len(rows)<=14:
        for row in t.rows[:-1]:
            for cell in row.cells:
                for para in cell.paragraphs:para.paragraph_format.keep_with_next=True
    p()
def image(name,caption):
    file=ASSETS/(name+'.png')
    if not file.exists():raise FileNotFoundError(file)
    from PIL import Image
    w,hh=Image.open(file).size
    width=min(6.55,6.7*w/hh)
    para=p();para.alignment=WD_ALIGN_PARAGRAPH.CENTER
    para.add_run().add_picture(str(file),width=Inches(width))
    caption_para=p(f'Figure {len(figures)+1}. '+caption,'Caption');caption_para.paragraph_format.keep_with_next=False
    figures.append((name,caption))
def markdown(text,demote=0):
    lines=clean(text).splitlines();i=0
    while i<len(lines):
        line=lines[i].strip()
        if not line:i+=1;continue
        if line.startswith('```'):
            block=[];i+=1
            while i<len(lines) and not lines[i].startswith('```'):block.append(lines[i]);i+=1
            code('\n'.join(block));i+=1;continue
        match=re.match(r'\[\[figure:([^|]+)\|(.+)\]\]',line)
        if match:image(*match.groups());i+=1;continue
        if line.startswith('|'):
            rows=[]
            while i<len(lines) and lines[i].strip().startswith('|'):
                row=[v.strip() for v in lines[i].strip().strip('|').split('|')]
                if not all(re.fullmatch(r'[:\s-]+',c or '-') for c in row):rows.append(row)
                i+=1
            if rows:table(rows[0],rows[1:])
            continue
        match=re.match(r'^(#{1,6})\s+(.+)',line)
        if match:h(match.group(2),min(4,len(match.group(1))+demote));i+=1;continue
        if re.match(r'^[-*]\s+',line):p(re.sub(r'^[-*]\s+','',line),'List Bullet');i+=1;continue
        if re.match(r'^\d+\.\s+',line):p(re.sub(r'^\d+\.\s+','',line),'List Number');i+=1;continue
        block=[line];i+=1
        while i<len(lines) and lines[i].strip() and not re.match(r'^(#|\||```|\[\[figure:|[-*] |\d+\. )',lines[i].strip()):block.append(lines[i].strip());i+=1
        text=' '.join(block);text=text.replace('**','').replace('`','');p(text)

section=DOC.sections[0];section.page_width=Inches(8.5);section.page_height=Inches(11)
section.top_margin=Inches(.75);section.bottom_margin=Inches(.7);section.left_margin=Inches(.85);section.right_margin=Inches(.85)
normal=DOC.styles['Normal'];normal.font.name='Calibri';normal.font.size=Pt(10.5)
normal.paragraph_format.space_after=Pt(7);normal.paragraph_format.line_spacing=1.10
for name in ['Heading 1','Heading 2','Heading 3','Heading 4']:
    DOC.styles[name].font.name='Calibri';DOC.styles[name].font.color.rgb=RGBColor.from_string('216C73')
    DOC.styles[name].paragraph_format.keep_with_next=True
source=DOC.styles.add_style('Source code',1);source.font.name='Consolas';source.font.size=Pt(7.5)
source.paragraph_format.space_after=Pt(0);source.paragraph_format.line_spacing=1.0
caption=DOC.styles['Caption'];caption.font.size=Pt(9);caption.font.color.rgb=RGBColor.from_string('52636D')
header=section.header.paragraphs[0];header.text='MILO  |  PRODUCT · ENGINEERING · DESIGN';header.style=DOC.styles['Caption']
footer=section.footer.paragraphs[0];footer.alignment=WD_ALIGN_PARAGRAPH.RIGHT
footer.add_run('Milo Handbook · 14 October 2026  |  ')
field=OxmlElement('w:fldSimple');field.set(qn('w:instr'),'PAGE');footer._p.append(field)
DOC.core_properties.title='Milo — Complete Product, Engineering and Design Handbook'
DOC.core_properties.subject='Architecture, design, functions, hardware, models, versions and operating cost'
DOC.core_properties.author='Milo Project';DOC.core_properties.last_modified_by='Milo Project'
DOC.core_properties.keywords='Milo, robotics, Osmo Mobile 2, Android, Qwen, voice, design, engineering'
DOC.core_properties.comments='Project handbook prepared from the source snapshot and documented release evidence.'
DOC.core_properties.created=datetime(2026,10,14,tzinfo=timezone.utc);DOC.core_properties.modified=datetime(2026,10,14,tzinfo=timezone.utc)
title=p('MILO');title.runs[0].font.size=Pt(46);title.runs[0].bold=True;title.runs[0].font.color.rgb=RGBColor.from_string('216C73')
p('Complete Product, Engineering\nand Design Handbook','Subtitle')
p('Android 0.3.22-follow-restore · Browser local inference lab\n14 October 2026\nPrepared for Balmukund')
image('phone-face-038','Archived expressive phone face, used as the handbook cover reference.')
DOC.add_page_break();p('Contents','Title');p('The table of contents is an updateable Word field. Use the navigation pane for section browsing.')
toc=p('MILO_CONTENTS_INDEX')
settings=DOC.settings.element;update=OxmlElement('w:updateFields');update.set(qn('w:val'),'true');settings.append(update)
main=(OUT/'manuscript.md').read_text(encoding='utf-8')
markdown(main.replace('# MILO — Complete Product, Engineering and Design Handbook','# Edition and project credits',1))

MODULES={
'MainActivity.kt':'Phone lifecycle and permissions, call orchestration, camera/speech callbacks, request cancellation and exclusive movement selection.',
'CameraController.kt':'Live front-camera detection, throttled expressions, oriented still capture and protected-image upload preparation.',
'AndroidSpeechInput.kt':'System speech recognition and attempt-scoped callback delivery; does not control individual physical microphone channels.',
'MiloSpeechPlayer.kt':'Sentence queue, Android voice initialization/prosody, utterance cancellation and speech/mouth progress callbacks.',
'FaceArtwork.kt':'Loads original vector layer geometry into cached Canvas paths and draws selected expression layers.',
'RobotView.kt':'Draws the phone face with fixed eye whites, bounded pupil attention, blinks, sleepiness and speech-driven mouth.',
'FacePerformance.kt':'Emotion names and prosody, sentence tags, speech beats and synchronized audio/text mouth animation.',
'SpeechText.kt':'Removes internal control markup and produces clean speakable text.',
'CapturedMotion.kt':'Closed and scaled clip replay, bounded drive samples and word-triggered yes/no motion cues.',
'OpenAiConversation.kt':'Current GPT request/response client with action routing, emotion parsing and protected single/multiple image content.',
'GyroMotionMonitor.kt':'Calibrates sensor axes, integrates current pose and determines fresh angle/motion availability.',
'GimbalCameraCalibrator.kt':'Safe optical pulse/sample/return state machine for learning image response to physical motor directions.',
'Motion.kt':'Core drive values, virtual controller, stable face choice, continuous optical joystick and bounded gesture arbitration.',
'Attention.kt':'Alpha-beta face-position prediction with real timestamps and high-level eye/person attention state.',
'MotorGuard.kt':'Final arming, connectivity, freshness, angle, speed and acceleration checks before hardware transport.',
'SketchSequence.kt':'Connection-specific movement permission and sensor-confirmed front/table/tour/direction sequence transitions.',
'TableDialogue.kt':'Location-aware request routing, single-use clarification and expiring recent-scene context.',
'LiveAttention.kt':'Quiet-time routes around a frozen face-facing anchor, early return, sleep requests and recognized-word wake filtering.',
'SleepyIdle.kt':'Slow sleepy pitch, stationary nap, quick feedback-controlled wake and shared fast-pitch braking law.',
'FacePrivacy.kt':'Local deterministic protected-face pixel averaging and interpolation; depends on external face detection.',
'Audio.kt':'Retained local energy endpoint and generic PCM mouth-envelope utilities; separate from current Android recognizer.',
'SpeechEndpoint.kt':'Retained neural probability endpoint thresholds and utterance completion logic from previous voice experiments.',
'HardwareEntry.kt':'Flavor bridge for creating hardware and forwarding motor arming, angle and fast-travel settings.',
'OsmoMobile2GimbalController.kt':'Direct BLE/GATT connection, serialized 21-byte control packets, bounded drive refresh and stop behavior.',
'OsmoActivity.kt':'Retained excluded hardware diagnostic UI; does not run as the main robot application.',
'MiloApplication.kt':'Minimal Android application subclass for the robot flavor.',
'GimbalTestActivity.kt':'Separate physical test application with Bluetooth permission and gyro/motor checks.',
'milo_llm.cpp':'Retained CPU llama.cpp JNI bridge; not wired into the current cloud demo build.',
'server.py':'Local browser HTTP service, sessions, Qwen/speech inference, optional Gemini, validation and cancellation.',
'app.js':'Browser conversation, microphone/WAV capture, audio playback, expression/action cues and request UI.',
'simulator.js':'Browser animation editor, transform inspector, rig, timeline, interpolation, storage and playback.',
'runtime.js':'Behavior preview isolated from editor state; saved emotion bindings, explicit actions and cancellation.',
'body.js':'Speech yes/no and explicit movement parser plus bounded home-relative nod/shake/direction/demo pose math.',
'capture.js':'Browser camera, MediaPipe initialization, countdown, centered face capture and recorded animation keys.',
'capture-math.mjs':'Landmark and blendshape interpretation, pose mapping, coordinate projection and configurable smoothing.',
'prepare-face-design.py':'Converts source SVG states into independent Android vector-layer data.',
'preview-face-design.py':'Renders the fourteen supplied expression references as a contact sheet.',
'fetch_models.py':'Restores the locked speech and Qwen assets and verifies downloaded checksums.',
'onnx_metadata.py':'Reads ONNX metadata for voice and model configuration without loading a full inference graph.',
'fetch_browser_mediapipe.py':'Restores vendored MediaPipe browser runtime with per-file integrity checks.',
'verify-face-on-phone.py':'Phone-side verification helper for the face and screen interactions.'}

PURPOSE={
'onCreate':'Initialize the screen, lifecycle resources and controls. Event listeners attached here delegate into the documented subsystem methods.',
'onResume':'Subscribe to required sensors and resume the foreground update loop without restoring old movement permission.',
'onPause':'Stop foreground work and disconnect/cancel as required by this activity; follow and motion must not silently resume.',
'onDestroy':'Close resources owned by this object after its active work has been canceled.',
'startSketch':'Validate action prerequisites, save previous follow/camera state, cancel competing work and start a photo or direction sequence.',
'captureSketch':'Capture a sanitized still, collect tour views, then request and perform a subject-focused vision answer.',
'finishSketch':'Complete movement/photo ownership and restore saved settings; immediate follow restoration applies to successful turns.',
'cancelSketch':'Invalidate callbacks and cancel sequence ownership; intentional cancellation differs from successful restoration.',
'restoreSketchCamera':'Restore the camera activity and interval saved before the explicit visual action.',
'finishManualMovement':'Restore the initially saved Follow face value when the last manual arrow pulse has expired, unless calibration was reset.',
'resetCalibration':'Clear learned movement mappings and pending restoration, cancel motor behavior, disarm transport and stop.',
'startCalibration':'Require a current visible face, marked reference, connection and fresh gyro before starting exclusive measurement pulses.',
'markRestPosition':'Store the recent visible reference face and invalidate prior movement permission.',
'wakeForInteraction':'If returning or sleepy, queue the request until the saved attentive pose is reached; otherwise allow it immediately.',
'postponeNap':'Delay idle eligibility and notify the live attention state of recent interaction.',
'cancelSleep':'Cancel natural sleep/wander and discard deferred wake work while returning the face to alert rendering.',
'answer':'Interpret user text using location routing, then execute an action or perform the conversation reply with generation checks.',
'listenForCall':'Begin one current-call recognition attempt and accept words only for the matching call and listening epochs.',
'scheduleListening':'Schedule a bounded delayed listening restart that checks the same active call and avoids speech/photo overlap.',
'retryListening':'Report a recognizer/conversation error and prepare the next recognition attempt if the call remains active.',
'stopListening':'Invalidate the current listening attempt, cancel a delayed retry and stop the recognizer.',
'endCall':'End microphone/voice work, invalidate request generations and clear recent visual memory and pending clarification.',
'toggleCall':'Start or end the user-requested voice session, including microphone permission and optional camera start.',
'stopAll':'Cancel pending actions, lock calibration, turn off explicit follow and stop motor output.',
'motion':'Translate a model motion name into a bounded gesture or timed direction pulse, subject to calibration.',
'emotion':'Translate an emotional cue into a bounded movement when permitted; visual face state is handled separately.',
'setCameraResponse':'Learn negative-feedback axis signs from optical displacement and reject weak/nonfinite mappings.',
'relativeToCenter':'Return normalized image-center error; the marked rest location is not the current tracking target.',
'setRestMarker':'Require a finite reference, mark it and invalidate the old optical calibration.',
'restoreRestMarker':'Restore only the fact of a reference marker from finite coordinates; it does not unlock movement.',
'clearCalibration':'Invalidate learned axes/mapping and clear the transient control state.',
'safe':'Clamp finite drive values to the permitted normalized command limit and replace invalid components with zero.',
'clean':'Normalize one value or input text into the bounded/usable representation shown in this function; no hardware permission is granted.',
'select':'Retain/select an eligible face or connect a chosen paired device, depending on the module; identity and permission checks are in the body.',
'observe':'Correct predicted face position and velocity from a real detection and preserve that detection time.',
'predict':'Extrapolate briefly from a genuine measurement; expire rather than refreshing its timestamp indefinitely.',
'velocity':'Return the current estimated face-image velocity as a Drive-shaped two-axis value.',
'bounded':'Constrain an idle target or pose to its declared travel limits and home/anchor reference.',
'noteActivity':'Push the idle deadline into the future and withdraw a pending sleep request.',
'pause':'Stop the current idle route while postponing quiet behavior eligibility.',
'sleepLimit':'Calculate the allowed down target from configured clearance, frozen anchor margin and maximum supported setting.',
'faceRecentlySeen':'Check the bounded observation-age window used for natural-behavior eligibility.',
'sleepStarted':'Transition live attention into sleep ownership without issuing unguarded transport commands.',
'sleepFinished':'Return live attention to the attentive phase and delay the next idle route.',
'meaningfulSpeech':'Accept recognized words containing a non-filler token; this is not a semantic model or a noise-level trigger.',
'shortenDownTarget':'Reduce an ongoing sleepy dip when camera feedback indicates the face is approaching an edge.',
'fastTravelPitch':'Request fast pitch travel with remaining-distance and braking constraints, returning zero inside the arrival zone.',
'anonymize':'Copy pixel data and coarse-average/interpolate every valid padded face region before any JPEG upload.',
'photoContent':'Validate at most three protected JPEGs and create labeled Responses input-image data URLs.',
'responseText':'Extract output_text content from the Responses output list.',
'readableError':'Translate provider HTTP failures into concise status text without inserting credentials.',
'motionFor':'Provide the conservative movement-name default associated with a reply emotion.',
'reply':'Build and execute the model request, interpret the current response, then return the typed speech/emotion/action result.',
'capturedReplyMotion':'Map a sentence to a recorded No, Light no or Yes cue with negative/uncertainty precedence.',
'sample':'Interpolate a recorded clip at elapsed time and return bounded drive, or finish at its nonlooping duration.',
'poseAt':'Interpolate the simplified closed animation trajectory between neighboring keys.',
'apply':'Enforce the final motor guard checks, outward-angle stop, normalized limit and acceleration ramp.',
'writePacket':'Split a complete packet into MTU-safe fragments and serialize them through the BLE write queue.',
'writeNextFragment':'Send one queued fragment, check Android write acceptance and clear the queue on failure.',
'writeType':'Choose acknowledged or no-response BLE writes according to characteristic capability.',
'rotatePacket':'Build the implementation-specific OM2 little-endian motion packet and append its checksum.',
'crc16':'Compute the packet checksum with the implementation initial value and reflected polynomial.',
'reportAngles':'Update phone-derived pose and current allowed travel at the hardware boundary.',
'setMotorControl':'Arm/disarm only the physical adapter selected by the robot flavor.',
'setFastTravel':'Select the guarded fast pitch profile for authorized travel sequences.',
'createGimbal':'Create the controller appropriate to the selected product flavor.',
'sendRelative':'Queue the diagnostic relative motion packet only when armed, linked and MTU-ready.',
'disconnectGatt':'Clear pending fragments and close the active GATT link.',
'beginAudio':'Record synthesis format and sample timing only for the current utterance ID.',
'audio':'Convert current synthesis PCM chunks to a bounded energy envelope; preserve partial samples across chunks.',
'range':'Use a TTS word-range callback to update active word and realign speech playback timing.',
'pose':'Return the current speech mouth or bounded browser body pose for the current time and action.',
'withoutControlTags':'Remove internal angle-bracket, bracket and brace markup before speech.',
'forTts':'Normalize reply text to speakable characters, removing control tags and formatting.',
'plain':'Split clean prose into sentence-level beats with one chosen emotion.',
'parse':'Interpret sentence emotion tags without letting them reach the speaker.',
'from':'Resolve an emotion key/label with a neutral fallback for an unknown state.',
'onSensorChanged':'Consume current gyro samples; update calibration measurements and motion/angle state as shown by this activity/module.',
'onAccuracyChanged':'Receive the sensor accuracy callback; some implementations intentionally do not change state.',
'onCharacteristicChanged':'Refresh BLE telemetry arrival time; this method does not decode absolute encoder angles.',
'onCharacteristicWrite':'Advance the serialized fragment queue on success and clear it when the link rejects a write.',
'onConnectionStateChange':'Validate permission and GATT connection state, then begin MTU negotiation or disarm on failure.',
'onMtuChanged':'Validate negotiated size and permission before discovering control services.',
'onServicesDiscovered':'Find the expected service, enable notifications and expose a fresh connection session with motors disarmed.',
'onReadyForSpeech':'Signal recognizer readiness only for the current nonfinished recognition attempt.',
'onBeginningOfSpeech':'Update detected-speech state for the active recognition attempt.',
'onRmsChanged':'Report the recognition service microphone meter; it does not amplify audio or guarantee speech validity.',
'onEndOfSpeech':'Report that the recognition provider is finalizing a result.',
'onResults':'Deliver the first final transcription for the current epoch or report an empty result.',
'onPartialResults':'Receive partial recognizer results; the current wrapper deliberately does not route them as final commands.',
'onBufferReceived':'Receive recognizer audio-buffer notification; the current wrapper does not retain or analyze it.',
'onEvent':'Receive a recognizer service event; no additional behavior is implemented here.',
'onBeginSynthesis':'Supply PCM format to the speech-animation pipeline.',
'onAudioAvailable':'Feed current synthesis audio to mouth animation and report that audio-driven animation is available.',
'onRangeStart':'Forward word timing to speech-animation alignment.',
'onDone':'Finish the matching utterance, clear its mouth state and schedule the next sentence with the inter-sentence pause.',
'onStop':'Close speech animation for an interrupted utterance.',
'onStart':'Anchor current utterance mouth timing to actual playback start.',
'onError':'Terminate or report the current operation error; epoch/current-ID checks prevent stale errors advancing replacement work.',
'onDraw':'Render the animated face frame, including eased gaze, blinking, current artwork and mouth; schedule another visible frame.',
'drawFace':'Draw expression layers with clipped eyelids/pupils and subtle speech emphasis.',
'drawMouth':'Draw the appropriate silent art mouth or dynamic speech mouth with rounding and closure.',
'has':'Check whether the requested layer or clip exists before attempting to render/play it.',
'draw':'Draw cached vector shapes for one expression layer with effective alpha, fill and stroke.',
'envelope':'Build a 20 ms RMS-based mouth envelope from finite PCM samples using bounded asymmetric smoothing.',
'photoTaken':'Remember the latest visual action location for a bounded two-minute context window.',
'askFor':'Save a genuinely ambiguous request and start its 90-second clarification window.',
'normalize':'Lowercase and normalize phrase text into the matching representation used by the deterministic router.',
'startDirection':'Start one clamped 30-degree direction-only action from a valid calibrated pose.',
'startAround':'Prepare left/right/front yaw targets around the saved heading and extend travel only for this authorized tour.',
'startFront':'Start a stationary camera sequence that requires no head movement.',
'photoReady':'Advance to the next tour view or wait for the model only after the current capture succeeds.',
'replyReady':'Enter the speech phase only when the sequence is waiting for its reply.',
'speechFinished':'Return the physical sequence to its saved pose, or complete a stationary capture.',
'recover':'Attempt the sequence recovery route when physical feedback is still usable.',
'enter':'Set a new state-machine phase and reset phase-specific timing/settling counters.',
'fail':'Store the failure and enter its terminal phase without continuing nonzero movement.',
'beginCalibration':'Clear old permission/state and enter the explicitly authorized calibration phase.',
'finishCalibration':'Record measured success/failure and exit the calibration phase.',
'allowsMovement':'Require connected state and either an explicitly active calibration or successful current-session calibration.',
'startMovementLoop':'Start the separate bounded diagnostic sweep only after current connection and arming checks.',
'stopMovementLoop':'Disable the diagnostic sweep so it cannot continue issuing relative commands.',
'readFace':'Interpret landmark rotation/blendshape data into normalized pose coefficients.',
'mapFace':'Convert face rotation relative to the captured center into a fixed-placement rig pose.',
'smoothPose':'Ease current pose toward the next captured pose with time-based smoothing and a user-selected ease amount.',
'projectMarker':'Project the shared face origin and axes using one calibrated coordinate/mirror transform.',
'requestAction':'Recognize only explicit movement/demo requests and exclude negative/canceled language.',
'speechAction':'Recognize clear affirmative/negative speech cues for nod/shake.',
'triggerAction':'Start a body action in behavior preview with explicit-action priority and a saved home pose.',
'triggerEmotion':'Choose a mapped clip or builtin behavior for the current emotional cue.',
'renderMappings':'Render current per-emotion clip assignments and persist user changes.',
'builtin':'Generate a conservative default gesture when no saved emotion clip is assigned.',
'gemini_api_key':'Read the optional cloud key from the server configuration without exposing it in the frontend.',
'gemini_live':'Request optional cloud speech over a WebSocket and package returned audio/transcription.',
'gemini_live_stream':'Forward optional cloud audio/text incrementally through the current stream callback.',
'__init__':'Initialize this object with bounded state and any retained session file shown in the implementation.',
'save':'Persist bounded state or clip data; the module determines whether storage is server-side or browser-local.',
'session':'Validate the browser session ID and return/create its bounded local session object.',
'load_speech':'Load the staged Moonshine, Kokoro and Piper models and report ready/error state.',
'llama_ready':'Check the loopback llama.cpp health endpoint without generating a conversation.',
'speech':'Generate local voice WAV, select the accepted speaker/engine and stop if the session was canceled.',
'chat':'Build concise local-Qwen context, call the loopback model, normalize its reply and update bounded session memory.',
'allowed_origins':'Permit localhost and the exactly validated configured private HTTPS origin.',
'valid_host':'Reject requests whose Host is not in the exact allowed origin set.',
'do_GET':'Serve readiness or whitelisted static/model assets after host and path validation.',
'do_POST':'Validate request guard, origin, size, session and locks, then dispatch the requested model/audio/session operation.',
'log_message':'Suppress default HTTP request logging for this lab service.',
'compile_state':'Flatten supported SVG elements/references into expression-layer shapes while omitting artboard/guides/filters.',
'flatten':'Recursively interpret supported SVG groups and inherited alpha before assigning render layers.',
'metadata':'Extract ONNX metadata used for model/voice configuration.',
'encodeWav':'Resample recorded browser samples to mono 16 kHz 16-bit WAV and Base64-encode the request payload.',
'endMicrophone':'Disconnect capture nodes/tracks and optionally submit a validated recorded utterance for local ASR.',
'stopAudio':'Cancel scheduled/playing browser audio and animation state for the obsolete request.',
'unlockAudio':'Initialize or resume the browser audio context after a user gesture.',
'playCue':'Align emotional face and body action with a sentence/audio cue.',
'selectVoice':'Store/select the exposed local speaker and update its UI state.',
'selectEngine':'Store/select the voice engine and show the cloud indicator when applicable.',
'selectMode':'Switch the requested conversation/story mode in the browser UI.',
'metrics':'Display measured backend ASR/LLM/TTS durations and token count returned by the current request.',
'addMessage':'Append text safely to the conversation log rather than interpreting model text as HTML.',
'setBusy':'Disable conflicting conversation controls during one current request.',
'emitEmotion':'Dispatch the shared frontend emotion event for runtime preview.',
'b64':'Encode binary request bytes in bounded chunks without treating them as text.',
'send':'Submit a browser request or emit a validated HTTP/BLE operation, depending on module; see the exact signature and body.',
'state':'Update visible request state and any indicated face/emotion transition.',
'error':'Display or clear a frontend error message.',
'clamp':'Constrain a numerical value to its declared closed interval.',
'wrap':'Normalize a rotation to the chosen periodic interval.',
'smooth':'Apply a bounded smoothstep interpolation.',
'ease':'Apply smoothstep timing for an explicit body gesture.',
'duration':'Return the configured length of the selected body action.',
'copy':'Copy a plain pose/clip value so runtime/editor state is not unintentionally shared.',
'start':'Begin this module\'s operation using the validated inputs and lifecycle/cancellation rules documented in its body.',
'stop':'End active operation/command immediately and invalidate or clear transient state as required by the module.',
'close':'Stop work and release the recognizer, TTS engine, detector, executor or hardware link owned by this module.',
'reset':'Clear transient controller/session/endpoint state without creating new hardware authorization.',
'clear':'Discard the current selection or pending request; persistent camera/motion permission is managed elsewhere.',
'update':'Advance the module state from current measurements and monotonic time. Return bounded output or state transitions; invalid data paths in the body fail/stop.',
'accept':'Consume one validated input frame/probability/phrase and apply this module\'s endpoint or routing state.',
'connect':'Establish simulated or paired physical connectivity; connection alone does not grant motion permission.',
'disconnect':'Stop/cancel the current connection and clear its physical authorization.',
'center':'Issue the module\'s defined center behavior; physical centering remains calibrated and guarded.',
'tick':'Advance the simulator or transport/update loop from current requested drive and freshness state.',
'drive':'Submit or sample the current bounded two-axis drive; final physical safeguards are outside raw model output.',
'speak':'Start the supplied speech performance using the module\'s engine and current cancellation token.',
'speakBeats':'Perform sentence-level emotions and speech without starting during an incompatible photo or wake phase.',
'next':'Take the next queued speech beat only when the current engine and utterance state allow it.',
'begin':'Start a bounded gesture and reset its timing and follow handover state.',
'resolve':'Choose/shape gesture output or smoothly hand ownership back to the supplied tracking command.'}

PURPOSE.update({
'$':'Return an editor/browser element by ID. This shorthand is a DOM lookup, not a network request.',
'el':'Return the module\'s DOM element by ID for editor, capture or runtime controls.',
'Java_com_milo_robot_LocalLlm_nativeLoad':'Release a previous context/model, load the specified GGUF on CPU, initialize a 2048-token context and return whether loading succeeded.',
'Java_com_milo_robot_LocalLlm_nativeGenerate':'Serialize generation, reject unloaded/oversized input, tokenize/decode and sample until completion, limit or cancellation.',
'Java_com_milo_robot_LocalLlm_nativeCancel':'Set the atomic cancellation flag checked by decode and generation.',
'abort_cb':'Expose the atomic cancellation state to the llama.cpp abort callback.',
'utf':'Copy a Java UTF string into a C++ string and release the JNI character pointer.',
'advance':'Move the optical calibration to the next measurement step and reset that step\'s start time.',
'animate':'Advance browser audio-mouth animation from the active analyser while the request is current.',
'api':'POST a session-scoped browser operation with the current request token; decode failures into UI errors.',
'axis':'Compute one tracking drive component or normalize one measured gyro vector. Its containing class determines the units and finite-data checks.',
'blank':'Create a new browser animation with a unique ID, default five-second duration, smooth interpolation and neutral initial key.',
'button':'Construct a button and attach its supplied action; MainActivity also postpones idle on interaction.',
'buttons':'Enable/disable capture controls to match camera/capture and runtime state.',
'cancel':'Clear the active controller gesture, sequence, calibration or model operation; the containing class determines which state is invalidated.',
'changePose':'Change an editable rig axis, pause playback and mark the current pose/clip as needing a key/save.',
'channel':'Interpolate one RGB channel within the coarse protected face grid before writing a smoothed pixel.',
'clearDiagnostics':'Clear the bounded on-screen diagnostic log without changing model keys or motor permissions.',
'clearRestMarker':'Discard the marked face reference and reset tracking output; a new mark/calibration is needed.',
'clock':'Format editor timeline seconds as a compact minute/second display.',
'colour':'Parse an authored vector fill/stroke color, treating absent/none values as no paint.',
'connectNow':'Reset prior motion state and begin the configured controller connection after permissions are available.',
'current':'Check whether a recognizer callback still belongs to the current, unfinished attempt.',
'direct':'Clear any pending clarification, retain the new words and return the explicit visual/direction action.',
'dp':'Convert density-independent UI spacing to physical pixels for the current Android display.',
'drawMarker':'Render the captured face origin and XYZ marker with the same projection/mirror rules as the visible camera frame.',
'emit':'Write and flush one JSON server-sent event from the optional cloud audio stream.',
'emotionCues':'Split generated browser prose into sentence cues and assign a conservative emotion from the local behavior dictionary.',
'expression':'Apply the browser reply\'s face/motion state and dispatch a runtime emotion signal.',
'expressionFromSpeech':'Select an emotion/gesture from reply wording while preserving an explicit yes/no body cue.',
'f':'Read a numeric vector-art attribute with its default and convert it to a float.',
'fields':'Walk protobuf fields safely, read only bounded metadata-bearing values and skip larger tensor data.',
'fixed':'Copy a sampled editor pose while anchoring XYZ placement to the clip\'s first key.',
'fresh':'Return only a recently observed face eligible for the current optical calibration step.',
'geminiLiveTurn':'Read the optional cloud stream, schedule audio chunks, interpret text emotion/body cues and wait for playback completion.',
'handleOnBackPressed':'Handle Android Back through the activity\'s controls/interaction cancellation flow rather than leaving work running.',
'hideSystemBars':'Apply the full-screen face presentation so system chrome does not crowd the character.',
'isMoving':'Report whether recent gyro measurements still indicate motion, used for measurement/camera settling.',
'isSketchCommand':'Match explicit artwork or drawing/photo wording while rejecting canceled or negative requests.',
'isSpeaking':'Report whether the current speech-animation utterance is playing; the renderer uses this to choose silent vs speech mouth.',
'label':'Create a text label in the standalone diagnostic activity.',
'load':'Load a saved clip into the browser editor, reset dirty/selection state and repaint at time zero.',
'loadModel':'Initialize the vendored MediaPipe vision runtime and bundled face landmark task for browser capture.',
'lockEditor':'Disable pose/timeline/capture editing while runtime preview owns the visual rig.',
'logLine':'Append a timestamped Android status to a bounded log and update only the latest visible diagnostic lines.',
'main':'Run the standalone preparation/verification script\'s top-level operation; downloads and checks are specified in that script.',
'markDirty':'Mark browser edits unsaved and show the indicator without modifying persistent storage yet.',
'moved':'Calculate current optical face displacement relative to the calibration baseline if a fresh detection exists.',
'notice':'Set the browser editor\'s live status message for saves, validation and authoring actions.',
'onCaptureSuccess':'Rotate/resize the actual still, detect and protect all identified faces, encode sanitized JPEG and deliver only the current generation result.',
'onProgressChanged':'Update the normalized manual speed ceiling from the slider; the final hardware cap remains separate.',
'onStartTrackingTouch':'Receive slider touch start; this listener has no additional control side effect.',
'onStopTrackingTouch':'Receive slider touch end; this listener has no additional control side effect.',
'onWindowFocusChanged':'Reapply the intended face/system-bar presentation after focus changes.',
'paintCamera':'Update the browser viewport camera orbit/zoom transform and its view label.',
'paintKeys':'Rebuild timeline key diamonds, selection styling and key-edit enabled state.',
'paintLibrary':'Rebuild the saved clip list and attach load/select actions without silently overwriting the current dirty clip.',
'paintPose':'Apply rig joint transforms, face coefficients, axis fields and pose readout to the browser preview.',
'paintTime':'Update time input/readout and playhead position from the current editor clock.',
'paintTimeline':'Repaint the timeline ruler/keys and limits after clip duration or contents change.',
'play':'Start a captured robot clip or browser audio/animation, depending on module; current token and stop semantics are preserved in the containing implementation.',
'playEmotion':'Select and dispatch the browser face emotion associated with a speech cue.',
'poll':'Refresh browser model/speech readiness and the request token every three seconds, handling an unreachable backend.',
'prepare':'Reset speech-animation format, envelope, word and playing state for a new utterance ID before synthesis begins.',
'ramp':'Move a guarded axis toward its desired value within the permitted step; zero bypasses ramping for immediate stop.',
'reject':'Display why a visual/motion request cannot start and resume the same active call\'s recognition when applicable.',
'reportGyroMotion':'Supply accumulated phone gyro motion to the physical diagnostic sweep check.',
'row':'Construct a horizontal Android layout row and add its supplied controls.',
'run':'Execute the activity update tick or an explicitly scheduled runnable; the containing object defines ownership and cancellation.',
'saveStorage':'Write the next validated browser clip library and report storage failure without discarding the export opportunity.',
'scheduleLiveAudio':'Decode returned cloud PCM at24 kHz, schedule it on the browser audio clock and close talking state as nodes finish.',
'seek':'Clamp the editor playhead, sample its pose and repaint time/rig without continuing old playback state.',
'selectKey':'Pause playback, select a key and seek/repaint its time and pose.',
'setTarget':'Resolve the next live route offset against the frozen anchor and configured bounds, then reset its settling timer.',
'sha':'Hash a model artifact in chunks so integrity verification does not require loading the whole file into memory.',
'show':'Display a main app status on the UI thread and append it to the diagnostic log.',
'slow':'Convert remaining live-route angle to a bounded, near-target-braked rate request.',
'snap':'Round editor numeric values to two decimals for consistent field/time display.',
'startCamera':'Enable the front camera, initialize its analysis interval and schedule face detection in the foreground app.',
'stash':'Ensure a dirty editor clip is saved before switching/loading another clip.',
'status':'Deliver hardware/capture status through the owning module\'s UI callback or visible state.',
'stopCamera':'Cancel incompatible visual work, unbind the camera, clear target/predictor state and stop motion.',
'stopMotion':'Clear active manual/centering/test/preview movement and send or select zero output.',
'storyCueChunks':'Split tagged browser story text into successive emotional speech chunks while keeping markup out of spoken/display prose.',
'takeSketchPhoto':'Switch to the chosen stationary camera and prepare a protected JPEG from the actual captured still before returning it.',
'text':'Construct an Android text view with the specified size/color or write a fixed WAV header string in its local audio helper.',
'timelineSeek':'Convert a timeline pointer location into bounded clip time and update the playhead.',
'toggleControls':'Show or hide the hamburger controls while keeping the full-screen face as the main experience.',
'trigger':'Dispatch or begin the current visual/gesture cue within its owner; it does not itself grant physical calibration permission.',
'updateMemory':'Render the bounded backend story notes as text in the browser Memory panel.',
'validateClip':'Reject invalid names, durations, interpolation, key ordering, axis ranges and nonfinite face channels; return normalized clip data.',
'value':'Read a coarse-grid channel sample for bilinear interpolation in face protection.',
'varint':'Read a bounded protobuf variable-length integer and reject malformed/oversized encodings.',
'visibleSpeech':'Remove browser story emotion tags and normalize whitespace for the visible reply.',
'voiceState':'Update microphone/listening text and RMS-meter visibility inside the Android controls.',
'wake':'Initiate the state machine\'s return/wake phase and reset its timer; no unrelated queued action is executed here.',
'weight':'Create equally weighted Android row layout parameters for its controls.',
'zero':'Create a neutral browser pose with fixed zero placement/rotations and neutral expression.'})

roots=[ROOT/'core/src/main/kotlin',ROOT/'app/src/main/java',ROOT/'app/src/robot/java',ROOT/'app/src/simulator/java',ROOT/'gimbaltest/src/main/java',ROOT/'app/src/main/cpp']
files=[]
for r in roots:files.extend(x for x in r.rglob('*') if x.suffix in ('.kt','.cpp'))
files.extend(x for x in (ROOT/'browser').glob('*.py') if not x.name.endswith('_test.py'))
files.extend((ROOT/'browser/public').glob('*.js'));files.extend((ROOT/'browser/public').glob('*.mjs'))
files.extend(x for x in (ROOT/'scripts').glob('*.py') if x.name not in {'build-milo-handbook.py','build-handbook-visuals.py','prepare-document-office.py','export-milo-handbook.py','verify-milo-handbook.py'})
files=sorted(set(files),key=lambda x:x.relative_to(ROOT).as_posix())
def funcs(path,text):
    if path.suffix=='.py':
        tree=ast.parse(text)
        return [(n.name,n.lineno,ast.get_source_segment(text,n).splitlines()[0],ast.get_docstring(n) or '') for n in ast.walk(tree) if isinstance(n,(ast.FunctionDef,ast.AsyncFunctionDef))]
    patterns={'.kt':r'\bfun\s+(?:<[^>]+>\s*)?([\w$]+)\s*\(','.js':r'\bfunction\s+([\w$]+)\s*\(','.mjs':r'\bfunction\s+([\w$]+)\s*\(','.cpp':r'(?:JNIEXPORT\s+\w+\s+JNICALL\s+|static\s+(?:std::\w+|\w+)\s+)(Java_com_milo_robot_\w+|abort_cb|utf|fail)\s*\('}
    found=[]
    for match in re.finditer(patterns[path.suffix],text):
        line=text.count('\n',0,match.start())+1;signature=text[match.start():].splitlines()[0]
        # Preserve parameters, but do not paste a whole compressed implementation as a signature.
        signature=signature[:signature.find('{')] if '{' in signature else signature
        found.append((match.group(1),line,signature[:350],''))
    if path.suffix in ('.js','.mjs'):
        arrowpat=r'\b(?:const|let)\s+([\w$]+)\s*=\s*(?:async\s+)?(?:\([^\n;]*?\)|[\w$]+)\s*=>'
        for match in re.finditer(arrowpat,text):
            line=text.count('\n',0,match.start())+1
            found.append((match.group(1),line,match.group(0),''))
    return sorted(found,key=lambda x:x[1])

h('Appendix A. Source modules and callable function reference')
p('This catalog covers first-party application, core, hardware, backend, frontend and preparation/verification Python modules. Named declarations are indexed with source line and purpose. Local/nested callbacks are included where declared by name. Anonymous event handlers and initialization blocks are documented in their containing module and preserved in the implementation appendix. This is a declaration inventory, not a compiler call-graph proof.')
for path in files:
    rel=path.relative_to(ROOT).as_posix();text=path.read_text(encoding='utf-8-sig');digest=hashlib.sha256(path.read_bytes()).hexdigest()
    fns=funcs(path,text);function_total+=len(fns);inventory.append((rel,len(text.splitlines()),len(fns),digest))
    h(rel,2);p(MODULES.get(path.name,'First-party project support module. The declarations and complete implementation below define its inputs, state changes and resource ownership.'))
    p(f'{len(text.splitlines())} source lines · {len(fns)} indexed named declarations · SHA-256 {digest}','Caption')
    for name,line,sig,doc in fns:
        para=p(f'{name} · line {line}');para.runs[0].bold=True;para.paragraph_format.keep_with_next=True
        code(sig)
        description=PURPOSE.get(name)
        if not description:
            # The name and adjacent comment help locate helpers without inventing a contract.
            before=text.splitlines()[max(0,line-4):line-1]
            comments=[re.sub(r'^\s*(?://|#|\*|/\*\*)\s*','',s).strip(' */') for s in before if re.match(r'^\s*(?://|#|\*|/\*\*)',s)]
            description=doc or (' '.join(comments) if comments else 'Module-local helper or callback; its exact parameters, branches and mutations are preserved in the implementation appendix. Its role is within '+MODULES.get(path.name,'the support flow of this module').lower())
        p(description)

h('Appendix B. Runtime state and configuration inventory')
configs=[
('Current Android version','versionCode 24; 0.3.22-follow-restore'),('Application ID','com.balmukund.milo'),('Simulator ID','com.balmukund.milo.simulator'),('Android SDK','min 26; compile/target 35; build tools 34.0.0'),('Main app loop','40 ms requested tick'),('Transport guard loop','50 ms; nonzero BLE write cadence at least 120 ms'),('Camera analysis','640×480 target; 50 ms follow/live or 83 ms ordinary interval'),('Expression analysis','200 ms landmarker request interval'),('Recognition retry','600 ms ordinary; 500 ms after completed visual sequence'),('Arrow pulse','525 ms; previous Follow face saved once across repeated presses'),('Manual model directions','1050 ms horizontal; 750 ms vertical'),('Emotion pulse examples','surprised 570 ms; sad 525 ms'),('Face predictor','alpha 0.68; beta 0.16; max lead 80 ms; valid at most 300 ms'),('Face tracker','neutral ±0.02; gain span 0.63; smoothing time constant 60 ms'),('Observation dropout','full confidence to 150 ms; fade to zero by 300 ms'),('Face selector handoff','0.18 normalized when still; 0.78 while gyro reports camera motion; reacquisition after 1500 ms'),('Gyro freshness','250 ms; learned axes integrated from calibration'),('Normal travel','yaw ±67.5°; pitch ±37.5° relative calibrated rest'),('Down travel','0–80° configured; default 70°; requested current pitch +70°'),('Direction request','30° sensor-confirmed increment, clamped'),('Tour travel','saved yaw −90°, +90°, home; temporary absolute bound at most ±157.5°'),('Guard freshness','command 300 ms; telemetry 500 ms'),('Guard normal cap/ramp','0.2 normalized; 0.5 normalized units/s'),('Fast travel cap/ramp','120/280 normalized; 1.5 normalized units/s'),('Radio conversion','normalized drive ×2800 → tenths of degrees/s'),('Pitch radio cap','450 normal /1200 fast; yaw 450'),('Optical calibration pulse','0.055 drive ×280 ms; 4000 ms per-stage timeout'),('Live quiet interval','12 seconds configured'),('Idle route speed','yaw up to 5°/s; pitch up to 4°/s'),('Live route holds','850+250×target index ms; return 250 ms quiet'),('Live anchor bound','60° radial; targets use 58° margin plus normal limits'),('Early live return','face error above 0.68 or missing face for 450 ms'),('Sleep','≤4°/s dip; nap 1600 ms; fast wake; configured clearance'),('Privacy detector','accurate ML Kit; minimum face size .02; six-second timeout'),('Privacy mask','8% horizontal/4% vertical padding; at most 8×10 averages, bilinear interpolation'),('Still output','maximum longest side 1280 pixels; JPEG quality 85'),('Vision request','zero to three images; up to 5,000,000 bytes/image; detail high'),('Phone GPT','gpt-4.1-mini; temperature .75; max output 380'),('Phone model timeouts','connect 10 s; read 35 s'),('Phone memory','three recent user/reply pairs; recent sanitized image two minutes'),('Table clarification','pending up to 90 seconds; consume once'),('Browser model context','2048 tokens; 8 CPU threads; no GPU layers; reasoning off'),('Browser reply sampling','.45 temperature; .8 top_p; 72 chat /96 story token cap'),('Browser input','1–1600 characters'),('Browser ASR WAV','mono 16 kHz/16-bit; maximum 20 s'),('Browser microphone constraints','channelCount 1; echoCancellation true; noiseSuppression true'),('Browser frontend speech endpoint','RMS >.015; cumulative voice >.12 s; quiet 420 ms; recording cap19 s'),('Browser TTS','Kokoro speed .78; Piper speed .9'),('Browser session persistence','last six turns and eight notes; bounded prompt subset'),('Browser server','127.0.0.1:8000; model service 127.0.0.1:8788'),('Private browser HTTPS','Tailscale Serve 8443; loopback proxy; Funnel excluded'),('Browser animation keys','duration .1–60 s; camera capture up to15 keys/s; countdown3 s'),('Body preview','nod/shake1.2 s; directions1.6 s; demo8 s'),('Body preview bounds','pan/tilt ±90°; home-relative ±25 pan/±20 tilt demonstration'),('Face blink','random3.1–5.6 s; closure/reopen260 ms total'),('Face gaze bounds','88 horizontal /72 vertical source art units'),('Camera emotion stability','450 ms; manual expression hold10 s'),('TTS beat pause','110 ms; synchronized PCM mouth windows20 ms')]
table(['Setting','Current value / scope'],configs)
p('Configuration values were read from the source snapshot. Requested timing is not measured throughput. Several preserved source defaults are historical or belong to a separate simulator; the module path determines their scope.')

h('Appendix C. Models, assets, hashes and release artifacts')
h('Locked downloads',2)
lock=json.loads((ROOT/'models/sources.lock.json').read_text(encoding='utf-8'))
for name,item in lock.items():
    h(name,3);table(['Field','Recorded value'],[(k,json.dumps(v) if isinstance(v,(dict,list)) else v) for k,v in item.items()])
    candidate=ROOT/item.get('path','')
    if candidate.is_file():p(f'Current staged artifact byte length: {candidate.stat().st_size:,}. This is a local file inventory, not an inference memory measurement.')
h('Face and motion assets',2)
face=json.loads((ROOT/'app/src/main/assets/face-design.json').read_text(encoding='utf-8'))
table(['Expression','Vector shape count','Layers'],[(key,len(shapes),', '.join(sorted(set(s['layer'] for s in shapes)))) for key,shapes in sorted(face['states'].items())])
palette=Counter(str(s.get(k)) for shapes in face['states'].values() for s in shapes for k in ('fill','stroke') if s.get(k) not in (None,'none'))
table(['Authored color','Occurrence count'],palette.most_common())
clips=json.loads((ROOT/'milo-animations.json').read_text(encoding='utf-8'))['clips']
table(['Asset name','Original duration / keys','Robot replay duration'],[(c['name'],f"{c['duration']} s /{len(c['keys'])} keys",f"{c['duration']*1.5:g} s, simplified closed trajectory") for c in clips])
p('The replay implementation discards XYZ placement/roll and reduces each clip to a closed start/middle/end yaw-pitch trajectory. The full source asset remains suitable for browser editing. Live_Idel is retained but not the main natural-idle controller.')
h('Preserved APKs',2)
apks=sorted((ROOT/'dist').glob('*.apk'))+sorted(ROOT.glob('Milo-*.apk'))
for apk in apks:
    digest=hashlib.sha256(apk.read_bytes()).hexdigest();p(apk.relative_to(ROOT).as_posix(),'Heading 3');p(f'{apk.stat().st_size:,} bytes · {apk.stat().st_size/1024/1024:.2f} MiB');p('SHA-256 '+digest,'Source code')
p('The current pointer milo-robot-debug.apk should match the latest versioned APK hash. The initial simulator artifact is a distinct runtime. Artifact names preserve milestones but do not prove each artifact is installed on the phone.')
h('Model/dependency integrity records',2)
for name in ['docs/model-hashes.txt','docs/dependency-hashes.txt','browser/public/vendor/mediapipe/manifest.json','MODEL_LICENSES.md','THIRD_PARTY_NOTICES.md']:
    f=ROOT/name
    if f.exists():h(name,3);code(f.read_text(encoding='utf-8-sig'))
p('The upstream Qwen3.5-2B model card currently specifies Apache 2.0. The older local MODEL_LICENSES wording and upstream/conversion names must be reconciled against the exact locked conversion and retained licenses before production redistribution. This handbook records both the exact source lock and that discrepancy instead of silently changing model provenance.')

h('Appendix D. Test suites and every latest automated test')
tests=[]
for folder in [ROOT/'core/build/test-results/test',ROOT/'app/build/test-results/testSimulatorDebugUnitTest']:
    for file in sorted(folder.glob('TEST-*.xml')):
        suite=ET.parse(file).getroot();cases=list(suite.findall('testcase'));tests.extend(cases)
        h(suite.get('name','Test suite'),2)
        p(f"Tests {suite.get('tests')} · failures {suite.get('failures')} · errors {suite.get('errors')} · recorded duration {suite.get('time')} seconds")
        table(['Test case','Outcome','Duration(s)'],[(c.get('name'), 'Skipped' if c.find('skipped') is not None else 'FAIL' if c.find('failure') is not None or c.find('error') is not None else 'PASS',c.get('time','')) for c in cases])
p(f'Total latest Android/core test cases: {len(tests)}. These reports correspond to the recorded verification build. A declaration alone does not count as an executed test.')
h('Browser test inventory',2)
for file in sorted((ROOT/'browser').glob('*_test.py')):
    h(file.relative_to(ROOT).as_posix(),3);tree=ast.parse(file.read_text(encoding='utf-8'))
    names=[(n.name,n.lineno) for n in ast.walk(tree) if isinstance(n,(ast.FunctionDef,ast.AsyncFunctionDef))]
    table(['Named test/helper','Source line'],names)
p('Browser scripts include end-to-end assertions outside named test functions. See their first-party source for setup and assertions. These scripts were inventoried for this edition; no new claim of a full browser inference rerun is made.')

h('Appendix E. Glossary and maintenance map')
glossary={
'ASR':'Automatic speech recognition: microphone sound into recognized words. Android uses the system service now; browser uses Moonshine.',
'TTS':'Text to speech: speakable text into audio. Android uses system TextToSpeech; local browser uses Kokoro/Piper.',
'VAD':'Voice activity detection: deciding when speech begins/ends. Current Android endpointing belongs to the recognition service.',
'LLM':'Language model used to generate conversation. Model capability and application integration are separate facts.',
'GGUF':'Model file format used by llama.cpp; the project locks one quantized local Qwen artifact.',
'Q4_0':'A quantized weight representation. Runtime memory also includes contexts, buffers and the engine.',
'INT8':'Eight-bit numerical representation used by staged local speech models.',
'Yaw / pan':'Left/right heading rotation of the head. Browser pan values and physical integrated yaw use separate contexts.',
'Pitch / tilt':'Up/down head rotation, translated using calibrated motor/sensor direction.',
'Roll':'Rotation around the screen-facing axis; edited in the browser rig but not the main two-axis phone drive.',
'Normalized Drive':'A bounded yaw/pitch rate request. It is not an angle command or a pixel coordinate.',
'Negative feedback':'Move in the direction that reduces optical center error rather than reinforcing it.',
'Alpha-beta tracker':'Position/velocity correction from observations with short extrapolation between frames.',
'Dead / neutral zone':'A small center error range where the controller requests zero, preventing constant tiny corrections.',
'Epoch / generation':'Monotonic operation identifier used to reject callbacks belonging to canceled/replaced work.',
'Monotonic time':'Elapsed time suitable for deadlines regardless of wall-clock or timezone changes.',
'BLE':'Bluetooth Low Energy transport for physical motor control.',
'GATT':'BLE services/characteristics used by the adapter for notification and command writes.',
'MTU / ATT payload':'Link packet limit; an MTU of23 leaves20 bytes for an application write.',
'CRC16':'Checksum appended to the control packet to detect incorrect transmission/assembly.',
'MotorGuard':'The final gate for arming, freshness, travel, finite values, speed and acceleration.',
'Calibration':'Learning optical signs and gyro axes for the current connection; not finding physical stops.',
'Anchor':'Frozen last stable face-facing pose around which a quiet live route is bounded.',
'Blendshape':'A face-landmark coefficient used to infer mouth, eyelid, brow or smile state.',
'SpeechBeat':'One sentence with its emotion, used to align expression, prosody and mouth performance.',
'Snapshot vision':'An answer based on a deliberately captured still, even when natural speech says I see.',
'Face protection':'Local coarse detail removal for detected face regions; not a guarantee of anonymity.',
'Prompt caching':'Eligible repeated input can be billed at a lower rate; not guaranteed by this client.',
'RSS':'Resident process memory; intended targets must be measured on the actual runtime device.',
'RAM Boost':'Storage-backed virtual memory; not interchangeable with physical phone RAM.',
'Tailscale Serve':'Private HTTPS access forwarding to loopback; distinct from publicly exposing a service.',
'Local storage':'Browser-origin-scoped clip/setting storage; not the Python session history file.',
'Simulator':'Virtual angles/rig preview; cannot establish that a physical motor moved.'}
table(['Term','Project-specific meaning'],glossary.items())
table(['Change goal','Primary edit location'],[
('Voice service / callback handling','AndroidSpeechInput.kt; MainActivity listening methods'),('Voice prosody / emotion pacing','FacePerformance.kt; MiloSpeechPlayer.kt'),('Face geometry / palette','MILO-face design/state SVGs; prepare-face-design.py; FaceArtwork/RobotView'),('Tracking gains / dropout','core Motion.kt and Attention.kt; continuous tracking tests'),('Live routes / quiet periods','core LiveAttention.kt; MainActivity live eligibility; live tests'),('Sleep travel / wake','core SleepyIdle.kt; main sleep eligibility and clearance'),('Language command aliases','core TableDialogue.kt; visual commands / voice-table tests'),('Semantic routing / visual response style','OpenAiConversation.kt instructions and action parsing'),('Photo camera / privacy boundary','CameraController.kt; FacePrivacy.kt; privacy and photo tests'),('Tour / direction positioning','SketchSequence.kt; MainActivity sequence methods'),('BLE transport / safety','robot OsmoMobile2GimbalController.kt; core MotorGuard.kt'),('Browser editor / interpolation','simulator.js; editor tests'),('Browser head demonstrations','body.js; runtime.js; runtime tests'),('Browser local model/speech','server.py; start-browser.ps1; source lock'),('Private demo hosting','start-tailscale.ps1; server allowed origin/host checks'),('Production deployment','Signing configuration, credential backend and physical acceptance work')])

h('Appendix F. Complete original product requirements — historical baseline')
p('The following is the preserved original product specification, reformatted as a requirements appendix. It contains planned modules, future behaviors, suggested structure, targets and acceptance goals. It must not be read as a statement that all those functions exist or are currently active. Current source-based chapters identify divergences, especially cloud phone conversation, restored Android voice, direct BLE and incomplete offline phone integration.')
markdown((ROOT/'BUILD.md.txt').read_text(encoding='utf-8-sig'),demote=2)

h('Appendix G. First-party implementation reference')
p('The complete first-party runtime/source reference follows, organized by module path. It supports every named declaration, anonymous handler, initialization block and exact branch described in the catalog. Third-party libraries, private configuration, signing keys, raw user transcripts and network credentials are not reproduced. Long compact lines are visibly wrapped for reading. The source hashes identify the exact original bytes; display wrapping does not change the application.')
for file in files:
    rel=file.relative_to(ROOT).as_posix();raw=file.read_text(encoding='utf-8-sig');source_words+=len(raw.split())
    h(rel,2);p(MODULES.get(file.name,'Project support implementation.'),'Caption');code(raw)
for rel in ['browser/public/index.html','browser/public/style.css','browser/persona.txt','app/build.gradle.kts','core/build.gradle.kts','gimbaltest/build.gradle.kts','build.gradle.kts','settings.gradle.kts','gradle.properties','gradle/wrapper/gradle-wrapper.properties','app/src/main/AndroidManifest.xml','app/src/robot/AndroidManifest.xml','app/src/main/cpp/CMakeLists.txt','scripts/setup.ps1','scripts/dev-env.ps1','scripts/build.ps1','scripts/verify-apk.ps1','scripts/start-browser.ps1','scripts/start-tailscale.ps1']:
    f=ROOT/rel
    if f.exists():h(rel,2);code(f.read_text(encoding='utf-8-sig'))

h('Appendix H. Figure index and source snapshot manifest')
table(['Figure','Asset','Description'],[(i+1,name,caption) for i,(name,caption) in enumerate(figures)])
table(['Module path','Lines / declarations','SHA-256'],[(r,f'{lines} /{count}',digest) for r,lines,count,digest in inventory])
p('The document scope is the available project snapshot and reconstructed milestone history as of this edition. Later runtime changes, provider prices and device measurements require a new edition.')

DEST=OUT/'Milo-Complete-Handbook-2026-10-14.docx';DOC.save(DEST)
all_text='\n'.join(DOC.element.itertext())
if EXCLUDED.search(all_text):raise RuntimeError('Unwanted terminology remained in the document')
with zipfile.ZipFile(DEST) as z:
    for name in z.namelist():
        if name.endswith('.xml'):
            text=z.read(name).decode('utf-8')
            if re.search(r'sk-[A-Za-z0-9_-]{12,}',text):raise RuntimeError('Credential pattern found')
report={'document':str(DEST),'main_words':len(main.split()),'modules':len(files),'indexed_named_declarations':function_total,'figures':len(figures),'latest_test_cases':len(tests),'paragraphs':len(DOC.paragraphs),'tables':len(DOC.tables),'source_reference_words':source_words,'all_document_words':len(' '.join(n.text or '' for n in DOC.element.iter(qn('w:t'))).split()),'bytes':DEST.stat().st_size}
report['module_local_helpers_without_specialized_catalog_entry']=sorted(set(name for file in files for name,_,_,_ in funcs(file,file.read_text(encoding='utf-8-sig')) if name not in PURPOSE))
(OUT/'document-validation.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
print(json.dumps(report,indent=2))

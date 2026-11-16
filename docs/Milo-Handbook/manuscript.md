# MILO — Complete Product, Engineering and Design Handbook

Edition: 14 October 2026 · Current Android release: 0.3.22-follow-restore · versionCode 24

Prepared for Balmukund. Product and engineering: Balmukund. Face design: Shradha. Creator-provided visual-model discovery credit: Vidhi.

This handbook records the product, its implementation, its visual and conversational style, its development milestones, and the operating procedures needed to understand and maintain it. It includes the current source inventory, callable function reference, release artifacts, model provenance, interfaces, validation evidence, and illustrated technical appendices.

# 1. How to read this handbook

## 1.1 Scope and evidence

The primary evidence is the project source in E:\Milo, the current Android build configuration, preserved APKs, test result XML, the model source lock, the original product specification, and the recorded development requests. External references verify manufacturer specifications and published API prices. The preparation date is 14 October 2026 in America/Chicago. Artifact modification times are not treated as release dates: copying a file can change its timestamp.

The current implementation takes precedence when old notes disagree with it. README.md, docs/STATUS.md, and docs/TESTING.md describe early simulator milestones and contain statements that no longer describe the robot APK. Their historical value is preserved, but the reader should use the current runtime matrix and current module descriptions for operational decisions. A complete commit-by-commit archive is not present in the inspected workspace. The history below is the complete reconstructable milestone history from the available records, rather than an invented account of missing revisions.

The distinction between implemented, historical, and specified behavior matters throughout this document. An original specification is a product goal. A function in a retained source file may be excluded from the active build. A simulator screenshot proves visual behavior in the simulator, not movement of physical hardware. A passing automated test establishes the conditions that the test exercises, not measured performance on a mounted phone.

## 1.2 Document organization

Read the product and architecture chapters first. The hardware, voice, motion, visual-conversation, and style chapters explain the main systems. The operations and cost chapters support a demonstration or deployment. The detailed module, function, configuration, test, artifact, and implementation appendices support maintenance. The original product specification appears in a clearly marked historical appendix so its ambitious offline requirements cannot be confused with current cloud-demo behavior.

Images are captioned by provenance. Current browser screenshots were captured for this handbook in an isolated browser context. Phone images are archived project captures, including the expressive face from 0.3.8; they are not presented as a fresh capture of 0.3.22. Technical diagrams are explanatory illustrations. Response curves show configured algorithms, not physical measurements. A synthetic privacy illustration depicts no real person.

# 2. Product identity, purpose and capabilities

## 2.1 The embodied character

Milo is a small conversational robot built around a smartphone mounted on an Osmo Mobile 2. The phone provides the screen face, microphones, speaker, camera, sensors, application runtime, and communication to the moving body. The gimbal supplies the head's physical yaw and pitch motion. The experience combines language, visible attention, speech, expressions, and purposeful movement.

The intended audience includes children interacting with a warm storyteller and conversational companion. Milo can answer questions, tell stories, play conversational guessing and word games, react to a drawing, discuss a visible object, and turn toward a face. These are conversational capabilities; the project does not implement a separate library of graphical games or a general manipulator that can pick up objects.

The character's embodied vocabulary is first person: my face, my head, my moving neck, I can look left, and I can look down. This vocabulary refers to the visible robot assembly. It should not deny having a head just because a language model generates its words. It should also not claim human consciousness, a human body, unrestricted mobility, or personal memories not supplied by the application.

## 2.2 Creator credits and introduction

The creator-provided introduction is: Balmukund built me, Shradha designed my face, and Vidhi discovered the model that helps me see you. The language-model provider is not substituted for these project credits. A short introduction can add that Milo creates conversations, tells stories, plays conversational games, and can look at things nearby.

The phone prompt uses a demo identity describing a local Qwen 3 conversational brain and GPT-assisted vision. This is a presentation instruction. In the current phone implementation, both ordinary generated conversation and visual answers are requested from GPT-4.1 mini. The browser really runs local Qwen3.5-2B for its ordinary conversation. Technical descriptions, data-handling answers, operating documents, and cost estimates must use the actual runtime distinction.

## 2.3 Capability matrix

| Capability | Current phone APK | Browser / Windows lab |
|---|---|---|
| Conversation | GPT-4.1 mini Responses request | Local Qwen3.5-2B Q4_0 |
| Speech input | Android default SpeechRecognizer | Moonshine Tiny English INT8 |
| Speech output | Android TextToSpeech | Kokoro INT8; Piper option; Gemini option |
| Face detection | CameraX plus bundled ML Kit | MediaPipe face landmarks for capture |
| Expressions | Fourteen authored vector expressions | Seven exposed editor expression buttons |
| Physical head movement | Direct BLE Osmo adapter | Visual joint simulation only |
| Face following | Continuous calibrated two-axis joystick | Camera-derived preview pose / animation capture |
| Table / here / behind photos | CameraX still capture with face protection | No equivalent GPT camera workflow |
| Look around | Three settled views in one GPT request | Direction / demonstration preview |
| Natural idle | Face checks, bounded glances, sleep and wake | Runtime gestures and selected clips |
| Persistent memory | Limited in-memory conversation and recent photo | Local session files and browser clip storage |
| Standalone offline conversation | Not provided by current robot demo | Local inference works on the server computer |

# 3. Development history and release evolution

## 3.1 Original offline concept

The original specification described an autonomous phone-based conversational robot using Qwen3.5-2B, Moonshine Tiny, Kokoro-82M, local VAD, deterministic face and motion systems, optional remote vision, persistent story state, thermal scheduling, and a final standalone APK. It emphasized using physical RAM rather than storage-backed RAM Boost and measuring sustained memory, heat, and latency on the Motorola. The intended sustained process RSS target was about 2.7 GB or less; this was a target, not a certified measurement.

The first milestone was a simulated gimbal and offline face detector. The simulator offered directional taps, speed controls, angle display, target following, camera permission handling, face selection, animated expressions, gesture arbitration, and stop-on-background behavior. Its simulated angle integration helped exercise the controller before sending physical commands.

Local Qwen, Moonshine, and Kokoro model assets were subsequently pinned and staged. A C++ llama.cpp bridge was written for Android, while the Windows browser lab exercised local inference and speech. The local browser became an animation-authoring environment with a rig, inspector, timeline, clip library, camera-driven pose capture, and runtime preview. Model staging and native bridge source do not mean those large models are part of the latest robot APK.

## 3.2 Hardware transport investigation

Early notes proposed using the DJI Mobile SDK, its supported-product documentation, registration, and app keys. The active adapter subsequently became a direct Android BLE/GATT transport. Pairing discovery, connection state, MTU negotiation, service discovery, notifications, serialized packet fragments, speed control, telemetry freshness, and a final motor guard were implemented. Dedicated hardware test activities remain as separate or excluded test tooling. They are not the main user experience.

The transport source implements a 21-byte control packet. When the active MTU is 23, only 20 application bytes fit into one ATT write, so the last checksum byte is sent as a second fragment. The writer queues fragments and waits for write completion before sending the next. A roughly 120 ms interval for nonzero drive writes avoids overwhelming the link. Stops are treated specially so a recent speed write does not discard the zero command.

## 3.3 Release timeline

| Version / stage | Main development change | Evidence and status |
|---|---|---|
| Early simulator | Offline face detection and virtual motion; staged local model architecture | Simulator APK and early project notes |
| 0.1.0-gimbal-test | Dedicated connectivity and bounded hardware test application | Separate gimbaltest module configuration |
| 0.3.5-openai-demo | Cloud conversation demonstration | Preserved root APK |
| 0.3.6-stable-demo | Stabilization milestone | Preserved root APK; exact individual fixes not fully archived |
| 0.3.7-startup-fix | Startup recovery milestone | Preserved root APK |
| 0.3.8 | Expressive face, sentence-level Android voice, audio-driven mouth baseline | Preserved phone backup and archived face / speech images |
| 0.3.9 | Movement scale increased; calibration lock; sketch capture, response and return | Sketch camera history |
| 0.3.10 | Direct microphone capture and cloud transcription trial; table clarification and fast pitch travel | Historical voice section; superseded |
| 0.3.11 | Imaginative sketch stories and specific tentative guesses | Drawing prompt history |
| 0.3.12 | Neural speech endpoint trial, front/table semantics, recent visual context, sleepy idle | Historical implementation notes; custom voice superseded |
| 0.3.13 interval | Speech detection troubleshooting and phone listening recovery | Recorded interaction; exact tagged artifact not preserved here |
| 0.3.14 | Restore Android ASR/TTS baseline from 0.3.8 | Current voice rollback notes |
| 0.3.15-voice-menu | Remove listening bar from face; put status / meter in controls | Preserved current-baseline APK |
| 0.3.16-visual-commands | Behind, left/right/up/down, object-specific table answers, three-view look around | Versioned APK and camera notes |
| 0.3.17-milo-introduction | Creator credits and capability introduction | Versioned APK and current prompt |
| 0.3.18-attentive-tracking | 1.6× responsiveness tuning while retaining motor limits | Versioned APK; later controller supersedes several constants |
| 0.3.19-private-vision | Protect detected face regions before sending stills; natural present-tense descriptions | Versioned APK and privacy source |
| 0.3.20-continuous-follow | Continuous image-center joystick; distance-based speed; stale-frame stopping | Versioned APK and controller regression tests |
| 0.3.21-live-attention | Combine joystick following with bounded glances, sleepy dip and speech wake | Versioned APK and LiveAttention tests |
| 0.3.22-follow-restore | Restore previous Follow face setting after completed turns and arrow movements | versionCode 24; build, lint, and 75 tests passed |

## 3.4 Voice experiments and rollback

The user reported repeated recognition errors, noise-triggered random words, and eventually missing listening behavior during successive ASR trials. A direct-capture approach requested 48 kHz stereo when available, fell back to mono, and tried unprocessed recording. It disabled application-controlled suppressor, gain, and echo-canceler instances, but Android firmware remained responsible for physical routing and hardware processing. Transcription used gpt-4o-transcribe during that historical experiment.

A later trial used Silero speech probabilities and channel selection to reduce noise-only transcription. A neural endpoint allowed about 1.2 seconds of pauses, pre-roll protected speech beginnings, and confidence checks rejected uncertain results. These experiments did not establish acceptable field performance for the user. The active Android recognizer and Android TTS were therefore restored from the saved 0.3.8 behavior. The current app does not run that custom microphone recorder, force all physical microphones independently, or call OpenAI for transcription.

## 3.5 Visual-conversation corrections

The first showing workflow was too eager to ask the table-confirmation question. Explicit drawing requests could enter clarification repeatedly, and a yes could lead back to the same question. The routing was revised around actual intent and location: drawings or named tabletop items imply the table; held-up objects, hands, faces, and see this imply the current front view; truly unclear requests ask once. The pending request is consumed by its answer.

Drawing replies also changed. An early literal analysis and improvement prompt was replaced by an imaginative interpretation. A recognizable subject inspires a tiny story. An unclear drawing gets the nearest supported specific guess and one easy correction question. The model must not answer with an inventory of circles, sticks, or generic animal labels. Real objects continue to receive factual descriptions rather than invented stories.

## 3.6 Tracking and idle corrections

The user wanted the face position to behave as a joystick rather than a slow move-and-check loop. The current controller continuously drives both axes from the face center's normalized image offset. Farther offsets request faster correction; speed decreases toward the center. Optical calibration determines the negative-feedback sign. Overshoot reverses the correction without carrying the previous direction forward. Predictions retain the actual detection timestamp so they cannot prolong a lost face indefinitely.

The subsequent request reintroduced lifelike quiet behavior. Continuous attentive tracking now hands over to occasional slow glances around the last stable face-facing pose. The app returns for a face check, can become sleepy after completed routes, and wakes when recognized non-filler speech arrives during a call. The latest fix addresses a separate state-restoration issue: spoken direction commands no longer save Follow face as false, and manual arrow buttons now restore the original setting after the final movement timeout.

## 3.7 Preservation and deployment status

Versioned APKs preserve the 0.3.15 baseline and later updates. The latest APK was saved to the Desktop alongside previous versions. At completion of the 0.3.22 build, ADB showed no connected phone, so that build was not installed during the last update. The document records a successful build and automated validation, not a fresh physical verification of the latest release.

[[figure:versions|Release milestones. The timeline is reconstructed from the preserved artifacts and implementation notes.]]

# 4. Hardware, mounting and coordinate systems

## 4.1 Motorola Edge 2024

The manufacturer specification lists Snapdragon 7s Gen 2, 8 GB LPDDR4X RAM, 256 GB storage, a 6.6-inch 2400 × 1080 pOLED display, a gyroscope, two microphones, stereo speakers, Bluetooth 5.2, a 5000 mAh battery, and 68 W wired / 15 W wireless charging. The phone weighs 174 g and measures 159.63 × 71.99 × 8.09 mm. Its rear cameras are 50 MP main and 13 MP ultrawide/macro; the front camera is 32 MP autofocus. These are manufacturer specifications, not a live inventory of the currently connected device. [R3]

The screen becomes the face. The front camera observes the conversation partner; camera selection for a table sketch can be changed in controls. The rear camera is selected directly for behind requests. CameraX's default rear selection does not explicitly select the ultrawide sensor, so the existence of a 120-degree ultrawide lens must not be confused with the field of view used by the app.

## 4.2 DJI Osmo Mobile 2

The OM2 manufacturer's manual lists model OM170, 485 g gimbal weight, 240 g maximum phone load, phone width 58.6–85 mm, thickness at most 8.9 mm, BLE 4.0, controllable pan ±160 degrees and tilt ±155 degrees with a horizontally mounted phone, and maximum controllable speed 120 degrees/second. Mechanical travel differs from controllable travel. The battery is listed as 2600 mAh / 18 Wh. These specifications do not certify clearance with this phone, a case, charging lead, or a particular mount. [R4]

The bare phone's published dimensions and weight are within those published clamp and payload ranges. This comparison does not replace balancing and testing: the case can add thickness, the camera or cable can hit the arm, and off-center loading changes the effort needed to hold position.

## 4.3 Application limits

Normal physical commands are bounded to yaw ±67.5 degrees and pitch ±37.5 degrees relative to calibrated rest. The table down limit accepts 0–80 degrees and defaults to 70. Look-around alone expands the temporary yaw boundary to include home yaw ±90 degrees, at most ±157.5 degrees relative to calibrated rest. Sleep uses configured clearance plus the live anchor's radial bound. The software does not detect mechanical stops or measure cable clearance automatically.

Positive visual X is screen-right in the mirrored front preview; positive visual Y is downward. Calibrated motor signs translate that optical convention into physical commands. Gyro yaw and pitch are integrated along learned axes. Tracking coordinates, sensor angles, normalized drive commands, exported animation angles, and browser pixel positions are separate units and must not be mixed.

[[figure:hardware|Illustrative phone and gimbal assembly. The figure explains functional roles and joints, not exact physical dimensions.]]

# 5. Architecture and responsibility boundaries

## 5.1 Android modules

The core module is Android-independent Kotlin. It contains drive values, the simulated controller, face selection, continuous tracking, gesture arbitration, attention prediction, movement permission, photo and sleep state machines, visual command routing, pixel privacy processing, and audio helpers. Pure logic can therefore be tested without a phone or BLE link.

The app module owns Android lifecycle, UI, permissions, camera, speech services, gyro sampling, conversation HTTP requests, face rendering, and hardware integration. Product flavors select the physical Osmo controller or simulated hardware through HardwareEntry. The main phone experience lives in MainActivity. It has a roughly 40 ms application loop that chooses the active movement owner. The hardware adapter has its own 50 ms guarded transport loop and a slower nonzero radio-write cadence.

The gimbaltest module is a separate physical diagnostic application. Its application ID overlaps the robot application's ID, so installing it can replace the main app. Its purpose is connectivity and controlled test motion, not conversation or a production face experience. The older OsmoActivity retained in app/src/robot is excluded from the robot source set.

## 5.2 Browser and server

The browser frontend is plain HTML, CSS and JavaScript. app.js handles conversation, microphone and audio controls; simulator.js owns the editor and visual rig; runtime.js previews behavior and movement mappings; body.js defines explicit head actions; capture.js and capture-math.mjs turn landmarks into animation poses.

The Python server listens on loopback port 8000 and connects to a local llama.cpp HTTP service on port 8788. Speech models are resident local objects. Session locks prevent overlapping requests within a session; an inference lock avoids simultaneous expensive model work. The optional Gemini Live route is a separate cloud option. Status text about local execution applies to the local path and should not obscure the selected Gemini cloud mode.

[[figure:architecture|Current runtime architecture. The phone cloud demo and the local browser demo must be budgeted and operated separately.]]

## 5.3 Deterministic control around language generation

The language model expresses intent through limited control tags. It does not author raw BLE packets or motor speed streams. The local action router handles common phrases immediately; model tags supply a semantic fallback for variants. The app then applies calibration, sensor freshness, travel limits, sequence ownership, and final motor guards. This separation allows natural language without allowing a generated sentence to bypass physical permissions.

The browser runtime similarly distinguishes an explicit requested action, a word-triggered nod or shake, and an emotion animation. Its movement is visual and cannot prove the phone sent a physical command. Captured animations travel through a bounded replay library before the robot motor guard.

# 6. Phone UI and application lifecycle

## 6.1 Face-first interaction

The app starts with the animated face occupying the screen. A tap starts or ends a call. The hamburger at the bottom-left and a long press reveal the scrollable controls. The listening status and RMS microphone meter belong inside those controls; the face has no listening banner. The screen should stay expressive and uncluttered during conversation.

Controls include connection, Stop, Center, a speed slider, directional buttons, Follow face, Live behavior, Camera, expression buttons, Mark rest, Calibrate, safe down travel, rear-camera choice for sketches, typed commands, voice and story tests, and diagnostic information. The controls can scroll rather than crowding the face. Live behavior defaults on. Follow face is a distinct switch whose prior value is saved around explicit sequences and manual arrow movements.

## 6.2 Motion permission lifecycle

Every new physical connection, app restart, reconnect, and Stop requires calibration. A saved rest marker only remembers a reference exists; it never restores authorization. Mark rest stores the current visible face and invalidates prior calibration. Starting calibration requires a connected gimbal, a marked face, a recent detection and fresh gyroscope data. Calibration pulses are the only movements permitted while the session is being calibrated.

The app stops work and disconnects when backgrounded. Call and request generation numbers invalidate late speech, camera, model and timer callbacks. A canceled result must not resume listening, reopen the mouth, trigger a capture, or restart motor motion after Stop or leaving the app.

## 6.3 Current follow restoration

A successful explicit movement saves and restores exactly the previous Follow face switch value. If it was enabled, tracking resumes immediately after completion. If it was disabled, the turn retains the existing 30-second live-behavior hold before automatic live attention is eligible again. Completing a photo sequence restores the previous camera state and follow setting after the required return.

Manual arrow buttons pause explicit face following for their 525 ms pulse. Several quick arrow presses keep the original saved value rather than replacing it with the temporary false value. The final timeout restores that original state. A photo or direction sequence that begins during a paused manual action inherits the original follow setting. Resetting calibration or pressing Stop clears pending manual restoration.

Expressions and other gestures that never changed the Follow face switch do not need to turn it back on. Their movement ownership ends normally and following can continue according to the loop's priority. Stop is not normal completion; it remains a motion lock.

[[figure:phone-face-038|Archived phone face from the 0.3.8 expressive-voice baseline. This is a historical phone capture, not a newly captured 0.3.22 screen.]]

# 7. ASR, microphone behavior, TTS and lip synchronization

## 7.1 Current speech recognition

AndroidSpeechInput creates the system default SpeechRecognizer and sends a free-form language-model intent. It checks that a recognition service is available. Ready, beginning-of-speech, RMS, end-of-speech, error and final-result callbacks update the call UI and deliver the first recognized result. The wrapper does not request custom audio source routing, disable system noise cancellation, pick individual phone microphones, or force an on-device recognizer. Service behavior and any network requirements depend on the installed Android recognition provider.

The wrapper has an epoch and a finished flag. Every callback checks whether it belongs to the current recognition attempt. stop increments the epoch and cancels recognition; close also destroys the recognizer. A late callback therefore cannot be interpreted as fresh input after a new call or cancellation.

The call controller normally retries after 600 ms. It starts listening as soon as a call begins, pauses while the app is thinking or speaking, and resumes after speech completes if the call generation still matches. Recognition text consisting only of fillers such as um, uh, hmm or erm does not wake the robot or start an answer. This is a word filter, not a neural meaning detector or a guarantee that transcription is correct.

## 7.2 Current speech output

MiloSpeechPlayer uses Android TextToSpeech with US English. It lazily starts the engine, handles missing voice data, and queues one SpeechBeat at a time. Each beat receives its emotion's rate and pitch. A sequence number prevents stale completion callbacks from advancing a replacement utterance. The listener observes synthesis start, audio buffers, playback start, word range, completion, interruption and errors.

There is a 110 ms inter-sentence pause. Stop clears the current utterance and queue, stops the engine, and closes the mouth. close shuts down the engine. This implementation is the restored expressive Android voice baseline; Kokoro is not the voice engine of the active robot demo APK.

## 7.3 Mouth synchronization

SpeechAnimation accepts PCM callbacks from TTS in 8-bit unsigned, 16-bit signed, or 32-bit float encoding. It accumulates approximately 20 ms energy windows, stores a bounded amplitude envelope rather than raw audio, and anchors it to playback start. Word-range callbacks can correct the playback-time alignment. Mouth opening follows the envelope; approximate rounded sounds change width; emphasis can lift brows slightly.

When a TTS engine does not expose PCM, a bounded text-based syllabic fallback supplies approximate opening and closures. Whitespace, punctuation and lip-closure consonants suppress opening. This is expressive lip motion, not phoneme recognition. Methods are synchronized because Android may deliver speech callbacks on binder threads.

RobotView smooths opening faster than closing and rounds the mouth separately. Silence can close the mouth even when the underlying selected emotion has an open smile. It should look as though Milo is speaking, rather than displaying a static talking symbol.

## 7.4 Historical audio modules

EnergyVad in core consumes 320 samples at 16 kHz per frame, estimates noise, retains a ten-frame pre-roll, needs six voiced frames, and ends after 30 quiet frames or a 750-frame limit. SpeechEndpoint consumes neural probabilities in 512-sample frames, uses 0.55 start / 0.35 continuation thresholds, four initial voice frames, 38 silence frames and a 938-frame cap. They remain documented and tested helpers, but the current AndroidSpeechInput path delegates endpointing to Android.

AudioLipSyncEngine is a generic PCM envelope helper with 20 ms windows and asymmetric smoothing. It is distinct from the Android TTS callback-driven SpeechAnimation used by RobotView. The retained native Qwen bridge and offline speech assets likewise document earlier local-stack development without being active phone runtime components.

[[figure:voice-pipeline|Current phone speech turn. Generation checks keep retries and callbacks attached to the same active call.]]
[[figure:phone-speech-contact|Archived phone speech-performance frames from the expressive Android baseline, showing mouth and mood changes.]]

# 8. Face detection, tracking and attention

## 8.1 Camera scheduling and target selection

CameraController binds CameraX front preview and latest-frame analysis, targeting 640 × 480 analysis resolution. It uses an atomic busy flag and closes skipped frames so work does not accumulate. Follow or active live camera behavior requests a 50 ms analysis interval; ordinary camera work uses 83 ms. These intervals request at most approximately 20 or 12 frames/second before detector cost, hardware scheduling and thermal effects. They are not measured achieved rates.

The fast ML Kit detector supplies face boxes and tracking IDs. Box centers are normalized into approximately −1 to +1 coordinates. Front-camera X is mirrored to match the screen. FaceSelector retains the same identity when possible, accepts a nearby replacement ID, and widens allowed handoff distance while gyro confirms camera movement. A distant bystander is not selected immediately after a brief dropout. After a sufficiently long loss, the largest available face can be reacquired.

MediaPipe's face-expression analysis runs separately at 200 ms intervals. It reads blendshape scores for smiles, jaw opening and brow lowering, maps them to a small set of visible emotions, and does not replace ML Kit's tracking identity. The main app requires a stable camera expression before applying it and preserves active spoken or manually selected expression priority.

## 8.2 Position prediction

FastVisualBoxTracker uses alpha-beta corrections. A fresh box updates position, velocity and confidence. Between detections, prediction leads the position by no more than 80 ms. Predictions remain eligible only for 300 ms and preserve the true observation timestamp. A predicted target is never assigned a new timestamp merely because the application loop requested it again.

AttentionController identifies whether attention belongs to a person, an idle state, or search. Its search classification is an attention state, not a command to blindly rotate a lost physical head. It gives the eyes a bounded gaze signal while the motor tracker is subject to calibration and freshness.

## 8.3 The current joystick controller

TrackingController requires a rest marker and valid camera-direction calibration. Calibration measures image displacement from a positive motor pulse. Correcting that displacement uses its opposite sign. It uses the dominant yaw-X and pitch-Y response instead of inverting a cross-axis matrix that could amplify detection noise.

The tracking target is the image center, not the off-center face position recorded at Mark rest. On each update, face error is smoothed with a 60 ms time constant. A crossing of center immediately switches to the new side rather than maintaining the previous sign. The raw center-neutral zone is ±0.02; outside it, magnitude grows proportionally until the requested speed limit is reached. There is no forced minimum motor command near center.

For one axis, the configured magnitude is clamp((abs(smoothed error) − 0.02) / 0.63, 0, 1). The desired normalized drive is calibrated sign × error sign × requested speed × magnitude × detection confidence. The controller applies an internal acceleration bound of 0.8 normalized units/second; the hardware guard applies its own separate cap and ramp. A speed slider value is a normalized command ceiling, not a guaranteed degrees/second measurement.

Detection confidence remains full for at most 150 ms, then fades linearly to zero by 300 ms. If the target is absent or too old, the drive goes neutral. Gyro-detected self-motion no longer pauses the joystick; the robot can continue correcting as its camera turns. Camera expression work is lower frequency so facial mimicry does not monopolize position detection.

[[figure:joystick|Normalized face coordinates drive calibrated two-axis negative feedback continuously.]]
[[figure:tracking-curves|Analytical controller magnitude and dropout-confidence curves. These illustrate constants in the source, not measured hardware response.]]

# 9. Calibration, motor arbitration and BLE transport

## 9.1 Optical and gyro calibration

GimbalCameraCalibrator runs short bounded pulses, waits for the phone to settle, and measures the face displacement. Its stages cover yaw forward, sample, return, pitch forward, sample and return. A 280 ms pulse at 0.055 normalized drive supplies a gentle measurement. A missing detector frame can be tolerated briefly during movement, but a stage that exceeds four seconds fails. Terminal DONE and FAILED states return no exclusive calibration command; returning zero forever from a completed calibration would otherwise suppress following.

GyroMotionMonitor learns the actual sensor vectors corresponding to yaw and pitch during those pulses. It rejects negligible axes and strongly overlapping yaw/pitch axes, integrates degrees relative to calibration, and considers angle samples fresh for 250 ms. The signs and gyro axes must both be acceptable before MotionSession marks the connection calibrated. The sensor integration is not a gimbal encoder and can drift.

[[figure:calibration|Calibration establishes both an optical mapping and fresh angle feedback for the current connection.]]

## 9.2 Movement ownership

The application loop evaluates calibration, locked session, sleep, positioning/photo sequences, timed manual pulses, live drift and return, explicit face following, speech clips, and gesture arbitration. The precise selection depends on switches, camera availability, call state and active phases. Higher-priority owners prevent lower-priority decorations from competing with their motion. The motor guard remains outside all those owners.

GimbalArbiter generates bounded sinusoidal nod, shake and tilt patterns and offers a 600 ms handover to a tracking drive when a gesture ends. CapturedMotionPlayer supplies a recorded drive when an assigned clip is active. Explicit pure Follow face mode can take priority over decorative speech movements; that is deliberate attentiveness behavior rather than a promise that every speech clip physically plays during tracking.

## 9.3 Guard and transport timing

MotorGuard requires armed and connected state, recent link telemetry within 500 ms, recent commands within 300 ms, finite angles and valid positive limits. It blocks commands that push farther outward when an axis is already at its limit. Normal normalized command is capped at 0.2, with 0.5 units/second ramp. Fast travel permits 120/280 normalized units and a 1.5 ramp. A zero desired axis bypasses the ramp so stopping does not coast through an artificial decay.

The adapter converts normalized yaw/pitch to tenths of degrees/second with a factor of 2800. Normal yaw and pitch transport values cap at 450, corresponding to 45 degrees/second requests. Fast pitch caps at 1200, corresponding to 120 degrees/second requests. Yaw remains at its normal cap. The application's normal speed selection can be lower than the transport cap. Requested maximum speed and measured mechanical speed are different quantities.

The BLE service UUID ends in FFF0, notifications in FFF4, and writes in FFF5. The adapter obtains paired devices whose names begin with Osmo rather than running a general application scan. It negotiates an MTU, discovers the service, enables notifications and then exposes a new connection session while leaving motors disarmed. Incoming notification timestamps refresh link telemetry; phone gyro reporting supplies the angle state used for limits. The code does not decode a manufacturer absolute-position encoder from those notifications.

The control packet includes a header, selector, little-endian yaw/roll/pitch payload, movement mode and CRC16. Continuous speed uses mode 0x80 and selector 0x0c; relative test movement uses mode 0x04 and selector 0x14. CRC uses the configured initial value and reflected polynomial. These details describe the project implementation and must not be treated as a manufacturer guarantee for other gimbals or firmware.

[[figure:motor-priority|Movement ownership is resolved before final hardware checks. The diagram summarizes the main decision layers.]]

# 10. Natural live behavior, boredom, sleep and speech wake

## 10.1 Attentive and wandering phases

LiveAttention combines attentive face-follow periods with slow idle glances. A stable centered face updates a face-facing yaw/pitch anchor. After about 12 seconds of quiet eligible time and a tightly centered face, the anchor is frozen and a route begins. The first route glances left and right by 18 degrees. Later routes use small upper-right, upper-left and lower-right variations or a wider 22-degree left glance. The behavior does not constantly look away while a user is actively speaking.

Idle drift requests roughly five degrees/second yaw and four degrees/second pitch, slows near a target, and pauses for 850 ms plus 250 ms per route index. Return aims at the saved face-facing pose with faster travel and a short stationary confirmation. Every second fully completed, uninterrupted route can request sleep. An interrupted route is not counted as a completed quiet cycle.

## 10.2 The 60-degree anchor bound

The Euclidean yaw/pitch deviation from the frozen anchor must remain within 60 degrees. Targets use a 58-degree margin and also respect normal calibrated yaw/pitch limits. The live anchor updates from recent stable face detections while attentive; it is not recalculated halfway through a wander. A camera edge above 0.68 normalized error or face loss for more than 450 ms triggers early return. Invalid sensors, disconnect, lack of calibration, excessive deviation or phase timeouts cause failure and zero drive.

The requested 60-degree bound does not mathematically guarantee the face stays inside the camera frame. Visibility depends on focal length, distance, face motion, and actual camera selection. The early-return checks reduce loss, but representative physical testing is still needed. Idle targets are generally much smaller than the full bound.

## 10.3 SleepyIdle

SleepyIdle saves the current pose, slowly lowers pitch, progressively closes the eyes, naps for 1.6 seconds, then wakes quickly and returns. It can request an 80-degree dip, but the configured down clearance and live anchor's sleep limit constrain the target. The default down clearance is 70 degrees. Camera feedback can shorten the dip when the face nears the edge, and face loss or a larger edge error can wake it early.

The down phase requests up to four degrees/second, while fastTravelPitch brakes the wake trajectory near the target. Stable within-one-degree positioning completes the wake. Entering a new phase resets timers. Missing sensor feedback or timeouts fail rather than continuing an open-loop motion.

## 10.4 Hearing a user while idle

During an active call, recognition remains available while eligible idle behavior runs. A recognized utterance with a non-filler word invokes wakeForInteraction. The robot opens its eyes and returns to the saved attentive pose before executing the deferred request. A callback stores the request while return or wake is in progress. Stop and cancellation clear that callback so it cannot execute afterward.

Ending the call stops the microphone; there is no hidden always-listening microphone while the call is off. Noise level alone cannot wake the head. Non-filler transcription is only the implemented approximation of meaningful speech. A television utterance or a bad recognition result containing real words can still pass this filter.

[[figure:live-state|Natural attention, sleep and wake phases, including interruption routes.]]
[[figure:idle-anchor|The anchor bounds movement, while camera-edge checks separately protect against losing the face.]]

# 11. Visual commands and conversational location reasoning

## 11.1 Two layers of routing

TableDialogue provides a fast deterministic route for common phrases, misspellings and location cues. OpenAiConversation's prompt provides semantic fallback for paraphrases or context beyond the local phrase list. Both paths select the same TableAction values. The model output is converted to a typed action, and the local implementation checks whether that action can start.

TableDialogue maintains a pending request for up to 90 seconds and a recent visual location for two minutes. A direct new action clears the pending question. Cancellation and negative requests clear it. A yes after the table question consumes the original request and starts the table action once. Holding, in my hands or up here selects the front view instead. A subject change ends the pending state rather than trapping the user in a repeated question.

## 11.2 Voice and typed command reference

| Example request | Local / semantic meaning | Result |
|---|---|---|
| Look what I have drawn; see what I have drown | Explicit artwork on table | Tilt down, protect faces, photograph, imaginative reply |
| Can you see what I am drawing; look at this sketch | Explicit table drawing | Same table sequence |
| Look at this drawing in my hands | Artwork explicitly held up | Front still without head movement |
| See this; look at this; check this out | Current front view unless stronger location cue | Front still |
| How do I look; look at my hands; look at me | Person / hands in front | Front still; answer the actual request |
| Look on the table; check the desk | Broad table scene | Table still and concise scene description |
| Look at my laptop; look at my book / cup / toy | Named likely tabletop object | Table still; discuss only that object |
| Look at this laptop in my hands | Named held object | Front still; laptop-only response |
| Look what's behind; see behind you | Rear view | Rear camera still, no head turn |
| Look around; scan our surroundings | Three-view sweep | Left −90°, right +90°, saved front; one GPT call |
| Milo turn left / right / up / down | Explicit physical direction | Sensor-confirmed 30° step within current limits |
| Here you can see; I have this thing, what is it? | Unclear location / context | Ask one location clarification |
| Yes after the table question | Confirmation | Act once on the pending request |
| In my hands; holding it up after the question | Front location correction | Front capture rather than table movement |
| No; cancel; stop; not now | Negative / canceled request | Clear pending action; no requested visual sequence |
| Who built you; what can you do? | Identity and ability question | Ordinary conversation; no automatic capture |
| Show me how your head moves | Browser embodied demonstration | Left / right / up / down preview; phone has direction commands |

Named local tabletop nouns include laptop, computer, keyboard, mouse, notebook, book, tablet, phone, cup, mug, glass, bottle, plate, bowl, pen, pencil, crayon, paper, toy, puzzle, Lego, blocks, calculator, eraser and ruler. The semantic model can consider other objects. This default is a conversational assumption, not physical object localization before the photo.

## 11.3 Control tags

The photo tags are photo_here, photo_table, photo_behind and photo_around. Direction tags are turn_left, turn_right, turn_up and turn_down. where_check requests the clarification question. The source represents them inside angle brackets. The model must select one action, not several competing tags. When photos are attached, the response cannot trigger a recursive new capture.

Tags are internal application controls. They are removed before SpeechScript parses emotional beats, and SpeechText removes other nonspoken markup. A movement acknowledgement without its action tag can falsely imply action, so the direction prompt explicitly requires the tag. Common direct commands do not need to wait for a model request before routing.

[[figure:visual-routing|Visual routing is based on location plus subject, with clarification reserved for unclear requests.]]

# 12. Photo sequences, camera choice and return behavior

## 12.1 The table workflow

The app first validates calibration, gimbal connection, fresh angle feedback, camera permission, and safe travel. It saves follow, camera interval, camera state, and pose; stops competing movement and listening; and starts SketchSequence. The normal table target is current pitch plus 70 degrees, clamped to configured travel rather than blindly adding 70 degrees past clearance.

DOWN drives toward the requested yaw and pitch. Both errors must be within one degree and gyro motion must settle for 400 ms before movement is accepted as complete. SETTLE adds a 700 ms stationary camera pause and returns to positioning if either angle drifts beyond two degrees. CAPTURE unbinds analysis and takes a still. WAIT_REPLY holds while GPT produces the answer. SPEAK performs the tagged response. RETURN moves to the saved pose before DONE and restoration.

The main sequence timeouts are 20 seconds for positioning / return, ten seconds for capture, 50 seconds for the model wait, 60 seconds for speech, and eight seconds for the general settling phase. Network or camera errors attempt a controlled return while valid movement feedback remains. Missing feedback or a canceled sequence stops movement rather than attempting an unsafe blind return.

## 12.2 Front and rear captures

Front and behind requests use the stationary path. They require camera permission and an available selected camera but no movement calibration because they do not issue a nonzero head command. The stationary path waits 700 ms before capture. Behind always requests the rear camera, independent of the rear-for-sketch control. Front captures use the current front-camera direction rather than assuming the object is on the table.

The application temporarily restores or stops the camera to match its saved state when the sequence finishes. Captured image data is not written to the phone's gallery by this workflow. A limited recent sanitized image can remain in memory for a related follow-up, then expires or is cleared when the call ends or Stop runs.

## 12.3 Look around and direction-only moves

Look around saves the heading and pitch, positions at home yaw minus 90 degrees, plus 90 degrees, and home yaw, and requires each view to settle. Each oriented protected JPEG is labeled left, right or front. photoContent sends all three in one Responses input so the description can combine them and avoid duplicate objects. Three views incur three image-input charges even though they share one request.

Direction-only moves use the same sensor-confirmed positioning state machine but set moveOnly. Left/right change yaw by 30 degrees; up/down change pitch by 30 degrees, clamped to normal bounds. They complete at the new target and do not inherently return to the old pose. If explicit follow had been on, 0.3.22 restores it immediately so the face joystick can then recenter naturally. If it had been off, the live behavior delay holds the requested pose briefly.

## 12.4 Fast pitch requests

fastTravelPitch combines the remaining-angle constraint with a braking-distance constraint and a 120-degree/second ceiling. The calculation slows near the one-degree arrival zone to account for BLE and sensor delay. The motor guard ramps acceleration, and the transport separately caps pitch. The system requests a fast look down and return; it does not publish a measured maximum-speed achievement.

[[figure:photo-sequence|The table sequence saves state, protects the still, speaks, returns and restores previous follow behavior.]]
[[figure:look-around|Three labeled captures share one GPT request, while each image still contributes to input cost.]]

# 13. Face protection and visual data handling

## 13.1 The actual still is sanitized

The photo pipeline rotates the still to its captured orientation and reduces its longest side to at most 1280 pixels. A dedicated accurate ML Kit detector with minimum face size 0.02 examines that actual resized image. It does not rely only on the face selected earlier in live preview. Detection runs on the capture executor and waits up to six seconds. A detector timeout or error fails capture; the original image is not used as a fallback upload.

FacePrivacy copies the pixel buffer and applies padded masking to every detected region. Horizontal padding is eight percent of face-box width and vertical padding four percent of height. Each region is reduced to at most eight columns and ten rows of averaged color, then expanded through bilinear interpolation. Fine facial detail is discarded while shape, hair beyond the region, clothes and scene objects can remain visible. The result is JPEG encoded at quality 85.

Only the sanitized JPEG enters the photo list, recent visual memory and GPT request. Pixel and bitmap work is local before the cloud upload. The method requires valid dimensions and face regions, clips padding to image boundaries, and leaves pixels outside masked regions unchanged.

## 13.2 Description rules and limitations

The visual prompt permits clear hair, clothing and accessories but prohibits identifying someone, matching them to a known individual, reconstructing obscured details, or guessing facial features from the blur. Glasses may be inside the protected area and can become too indistinct to describe. The ordinary answer should not call attention to blur; a direct data-handling question should explain the real capture and sanitization process accurately.

Face detection can miss tiny, side-on, covered or poorly lit faces. Hair, clothing and context can still reveal identity. The code reduces facial-identification information for detected regions; it does not establish irreversibility, universal anonymity or a privacy certification. Representative multi-person testing is needed for any stronger claim.

The browser camera-capture tool processes landmarks locally in the browser and records pose coefficients, not video. It is a different feature from phone GPT vision, and the phone face-protection implementation is not automatically present in the browser's optional cloud speech routes.

[[figure:privacy|Synthetic privacy-flow illustration. The actual implementation uses averaged color followed by smoothing rather than this schematic mosaic.]]

# 14. Language, story and embodiment style book

## 14.1 Personality and vocabulary

Milo should sound gentle, curious, playful and direct. Respond to the child before explaining anything. Use clear everyday English, short speakable sentences and occasional natural repetition. Avoid service-script openings, teacher-like praise, technical implementation talk in ordinary interaction, artificial laughter syllables, stage directions, emoji, sound effects and spoken markup.

Ordinary phone replies target 25–55 words. Stories target 80–130 words and finish their thought rather than cutting off to ask what story to tell. A drawing story has its own shorter 40–75-word rule; an ambiguous drawing guess uses 10–25 words. Introduction replies can use up to 85 words when the credits and abilities need to be combined. These are prompt targets, not rigid token counts enforced by the speech renderer.

## 14.2 Visual language

Say I can see your laptop or There is a book on the table. Do not introduce the answer with in this photo, the image shows, or I took a picture. The goal is the natural voice of a robot attending to a current subject. It must not claim to perceive changes between captures or a continuous video stream that does not exist. A child's artwork can naturally be called a picture or drawing.

Named-object requests are narrow: if asked about the laptop, speak about the laptop and omit unrelated visible objects. Broad scene requests can summarize the table or surroundings. If the requested object is missing or obscured, say so. Do not substitute a different object merely because it is easier to see.

## 14.3 Drawing response patterns

A clear rabbit drawing can inspire a rabbit who wants to deliver a moon-sized carrot. Recognizable visual cues inspire the story, but invented events are story events, not claims that the child drew extra objects. An unclear but plausibly puppy-like sketch can receive Could this be a puppy sniffing for a secret snack? If no interpretation is supported, ask Who or what is this in your story? Accept the child's answer as the intended subject.

Avoid counting shapes or listing body parts. Do not critique neatness, realism, proportions or skill unless the child asks for improvement advice. A drawing response should make the child feel ownership of its meaning, rather than receive a grade or a rigid diagnosis.

## 14.4 Embodiment and demonstrations

Describe the phone face as Milo's face and the gimbal as its moving neck. Explain pan, tilt, nod and shake through what the robot can visibly do. The browser has a direct eight-second demonstration that goes left, returns, right, returns, up, returns, down and returns. The physical phone implements the individual sensor-confirmed directions; browser demonstration support must not be described as evidence that its server drives the real motors.

Affirmative and negative words can align the visible motion with speech. The Android captured-motion selector recognizes explicit no, softer uncertainty and yes phrases. The browser selector uses clear sentence beginnings. Negative requests and cancellation are excluded from explicit action parsing. Ordinary stories should not acquire arbitrary yes or no words just to trigger an animation.

## 14.5 Prompt structure

The phone prompt combines visual routing, subject restriction, child-friendly persona, demo context, natural visual wording, privacy rules, credits, reply length, emotion tags and action examples. Drawing-specific rules are added when images are supplied, but the wording restricts them to artwork. The client attaches at most three recent conversation pairs and truncates the current user text to 600 characters in its prompt builder.

A response uses prose with emotion tags after sentences, rather than the original proposed strict robot-control JSON. SpeechScript parses the emotion tags into SpeechBeat objects. The browser asks Qwen for concise prose and constructs conservative face and motion defaults locally, reducing the number of tokens required before a child hears an answer. Internal response objects are not themselves proof that the model produced validated JSON.

[[figure:story-beats|Sentence-level emotion pacing builds curiosity, suspense, surprise and a calm ending.]]

# 15. Visual face style book and rendering

## 15.1 Authored geometry and palette

The face artwork originates in MILO-face design/state/*.svg and is converted to face-design.json while preserving vector paths, colors, highlights, eyelids, brows, blush, tears and mouths. SVG filter effects are omitted. The square source artboard and framing guides are removed from the live face rendering. The archived reference plate still includes the source guides, so it is an artwork reference rather than a live screen specification.

The main face background is warm peach, RGB 245/212/181, hex #F5D4B5. Pupil black and eye white provide strong readable contrast. Runtime closed-eye lines use dark brown RGB 59/41/33, hex #3B2921. The speaking mouth uses dark outline #9E4038, opening fill #E07E73 and lighter interior #F5BEB2. Brows, blush and detailed expression colors also come from the SVG source; the palette appendix enumerates their actual values.

FaceArtwork caches independent Canvas layers. RobotView fits the actual face within the available screen, centers its geometry, keeps the eye whites fixed and moves pupils and highlights within clipped eye regions. Gaze easing is about twelve inverse seconds, with bounded optical movement of 88 source units horizontally and 72 vertically. This moves attention without deforming the eye whites.

## 15.2 Blinks and emotional transitions

Automatic blinks use randomized intervals of about 3.1–5.6 seconds. The closure phase lasts about 80 ms, holds closed until 115 ms, and reopens through 260 ms. An expression changes at the closed part of a blink rather than cross-fading two whole sets of pupils. Sleepiness can override the blink openness gradually.

Camera-derived emotion must remain stable for about 450 ms and does not overwrite an active speech performance. A manual emotion selection holds priority for ten seconds. The renderer draws decorations, clipped whites and pupils, eyelids, brows, and mouth as separate layers. This prevents doubled pupils and gives coherent eye placement across different expressions.

## 15.3 Fourteen emotion states and voice settings

| State | TTS rate | TTS pitch | Intended use |
|---|---|---|---|
| neutral | 0.86 | 1.04 | Calm default listening and ordinary reply |
| happy | 0.91 | 1.10 | Warm positive response |
| excited | 0.97 | 1.15 | Energetic story event |
| curious | 0.85 | 1.10 | Interested question or observation |
| thinking | 0.80 | 1.02 | Considering an answer |
| sad | 0.77 | 0.97 | Gentle low-energy response |
| surprised | 0.91 | 1.14 | Sudden reveal |
| amazed | 0.83 | 1.12 | Wonder |
| calm | 0.79 | 1.02 | Quiet resolution |
| confused | 0.82 | 1.06 | Tentative uncertainty |
| giggling | 0.94 | 1.14 | Playful mood without forced laughter syllables |
| suspense | 0.74 | 0.99 | Anticipation before a reveal |
| sleepy-idle | 0.72 | 0.98 | Sleepy character state |
| wink | 0.88 | 1.08 | Friendly playful accent |

These rates and pitches are Android TTS controls, not Kokoro speaker IDs or universal voice settings. FaceEmotion.from accepts the state key or label case-insensitively and falls back to neutral for an unknown value.

[[figure:face-reference|The fourteen authored SVG expressions, rendered as a source-art reference contact sheet.]]

## 15.4 Browser editor style

The browser editor intentionally uses a compact dark workspace rather than the peach full-screen phone face. Its CSS background is #242424, panels #303030, borders #191919, primary text #D4D4D4 and muted text #969696. Selected controls use a blue-gray accent; the simulated gimbal motors are purple #8460BA. Segoe UI at 12 px is the base editor typeface, with small labels and dense controls appropriate to animation work.

Desktop layout uses a library/conversation column, central viewport and timeline, and inspector column. Breakpoints around 1100, 850 and 570 px shrink or stack panels. Camera capture uses equal scene and camera regions while active. The gizmo uses red X, green Y and blue Z. Focus-visible outlines, accessible labels, live status outputs and logs support keyboard and assistive use, though no formal accessibility audit is recorded.

# 16. Animation library, capture and authoring tools

## 16.1 Saved robot clips

The supplied milo-animations.json contains Yes, Thinking, Light no, No and Live_Idel. The spelling Live_Idel is the actual asset name. These are authored/captured animation assets, not arbitrary cloud-generated motor programs. Their original durations and key counts appear in the asset appendix.

CapturedMotionLibrary reads the start, midpoint and end poses, removes residual final displacement, scales excursion and duration by 1.5, and returns to the start. Closing the path prevents small recorded end offsets from accumulating as physical drift during repeated playback. The player differentiates adjacent samples into normalized drive and caps them at 0.2. This reduced three-pose replay is not a full high-fidelity execution of every exported keyframe.

CapturedReplyMotion selects No for strong negatives, Light no for soft uncertainty, and Yes for affirmative language. A Thinking clip can loop while a model answer is pending. The old repeating Live_Idel clip has been replaced in the main natural-idle flow by sensor-confirmed sleep and bounded live routes. Captured assets are still preserved for authoring and historical reference.

## 16.2 Browser clip editing

The visual rig supports X/Y/Z placement and pan, tilt and roll. Dragging the screen changes placement; Shift-drag rotates; dragging the background orbits; scrolling zooms. Front and Perspective reset the view. Inspector fields provide exact values. The timeline accepts duration 0.1–60 seconds, numeric linear/smooth/step interpolation, held expression state, keys at selected times, retiming and deletion.

Set key or K writes a pose key and replaces an existing key at that time. Space starts playback. A selected diamond exposes its time and pose. Shortening duration past a key is rejected instead of discarding data. Save writes the browser's clip library; import/export provides JSON transfer. Browser local storage is per origin, so localhost, a Tailscale hostname, and a different browser profile have separate clip libraries unless exported and imported.

## 16.3 Camera movement capture

MediaPipe Tasks Vision is vendored locally at version 0.10.35 and uses the same face_landmarker.task asset as Android. Capture movements starts the PC camera after browser permission, waits for a face, and gives a three-second centered countdown. Movement then records up to 15 keys/second into a new clip. Head rotation, eyelids, jaw and brows affect pose or coefficients; X/Y/Z placement remains fixed.

Ease ranges from immediate to gentle response and is baked into recorded rotations. Center recalibrates the live preview reference. Stop capture preserves valid collected keys. Losing the face during recording, disconnecting the camera or hiding the tab stops capture and closes tracks. Only poses and coefficients are saved; video is not uploaded or saved by this feature.

## 16.4 Runtime preview and body cues

Run the app preserves the editor clip and pose, disables editing/capture controls, and previews speech- or emotion-driven behavior. Saved clips can be mapped to emotions in App movements; mappings persist in the browser. Unassigned emotions fall back to bounded built-in gestures. Explicit direction and demonstration actions have their own priority. Stop cancels the conversation/audio and current gesture; Stop app restores the editor pose and controls.

body.js defines 1.2-second nod/shake, 1.6-second direction waves, and an eight-second multi-direction demonstration. The demonstration uses ±25 degrees pan and ±20 degrees tilt around the saved home pose, with eased transitions and returns between each direction. Visual output is clamped to ±90 degrees. Those visual values are not the physical phone's 30-degree direction sequence.

[[figure:timeline|An illustrative authoring timeline. Captured motion and the physical replay library use different representations.]]
[[figure:browser-current-editor|Current browser editor captured for this handbook. No camera, microphone or paid model request was used.]]
[[figure:browser-current-run|Current browser Run mode with emotion movement mapping controls. The visible rig is a simulation.]]
[[figure:browser-mobile-scene|Current narrow browser layout: scene and timeline. Cropped from the current full-page screenshot for legibility.]]
[[figure:browser-mobile-inspector|Current narrow browser layout: inspector and voice controls. Cropped from the same full-page screenshot.]]
[[figure:browser-mobile-conversation|Current narrow browser layout: conversation and clip controls. Cropped from the same full-page screenshot.]]

# 17. Models, local inference and cloud interfaces

## 17.1 Local Qwen inventory

The locked local file is Qwen_Qwen3.5-2B-Q4_0.gguf, downloaded from the bartowski/Qwen_Qwen3.5-2B-GGUF conversion repository at the pinned revision in sources.lock.json. The exact source and checksum are listed in the model appendix. It is about 1.3 GB in the project inventory, with exact installed byte size recorded separately. Q4_0 means a four-bit quantized representation, not a guarantee that all runtime memory is only four bits per original parameter.

The upstream Qwen3.5-2B model card identifies a two-billion-parameter vision-language model and Apache 2.0 licensing. The local application path currently exposes text conversation only: the launcher loads the GGUF without a configured visual projector or image-input route. Upstream multimodal capability does not mean the browser currently analyzes phone photos locally. [R5]

The Windows launcher sets a 2048-token context, eight CPU threads, no GPU layers, one parallel slot, and reasoning off / zero reasoning budget. The server asks for short prose replies with temperature 0.45, top_p 0.8, and roughly 72 output tokens for chat or 96 for story. It carries only a small recent context. These local operating limits are much smaller than the upstream model's theoretical context capacity.

## 17.2 Retained Android native bridge

milo_llm.cpp has JNI load, generate and cancel entry points. It uses a mutex for access, atomic cancellation, CPU-only loading, context 2048, batch 512 and configurable thread count. Generation tokenizes a prompt, rejects an oversized context, clears model memory, decodes input, then samples with top_k 40, top_p 0.9 and temperature 0.55 until the maximum, end token or cancellation.

This bridge is retained implementation source. The current Gradle configuration excludes the old LocalLlm and offline audio classes, excludes the large offline model assets, and does not wire a native external build into the current app. The original CMake file also references a preparation script absent from the current scripts inventory. Restoring an offline phone build requires deliberate integration and device validation; the existence of a .cpp file is insufficient.

## 17.3 Local speech and other models

Moonshine Tiny English INT8 supplies local browser transcription through Sherpa-ONNX. Its staged files include preprocessing, encoder, cached and uncached decoders, and tokens. Kokoro INT8 English v0.19 supplies local speech; exposed voices are Bella (af_bella) and Michael (am_michael), with voice IDs obtained from model metadata. Piper Amy low is an additional local browser TTS option. The browser uses roughly 0.78 Kokoro speed and 0.9 Piper speed for a calmer cadence.

The source lock pins Sherpa-ONNX Android runtime 1.12.14 for earlier Android work and model downloads. The current robot dependencies do not include that runtime. Silero VAD notices and earlier endpoint logic are retained but are not the active Android speech recognizer. ML Kit face detection and MediaPipe face landmarks serve distinct visual tasks. ML Kit is SDK-bundled; MediaPipe's model and browser WASM runtime are local assets.

## 17.4 Current GPT request

OpenAiConversation sends HTTPS POST requests to https://api.openai.com/v1/responses with model gpt-4.1-mini, temperature 0.75 and max_output_tokens 380. Connect timeout is ten seconds and read timeout 35 seconds. The request contains instructions plus user input, limited recent conversation, and zero to three data-URL JPEG images with detail high. It does not request OpenAI speech synthesis, image generation, web search, hosted code execution or file search.

The configured alias is not pinned to a dated snapshot. The official model catalog consulted for this edition marks GPT-4.1 mini as deprecated; continued account availability and a future migration need checking before a production rollout. No model migration was made while preparing this handbook. The model itself accepts image/text input and text output, while Android provides the microphone and spoken voice. [R1]

## 17.5 Optional browser Gemini path

The browser server retains a WebSocket Gemini Live route with the literal configured model string models/gemini-3.8-live. It requests audio responses and transcription, packages or streams returned audio, and requires a separately configured key. This document records that source configuration without claiming current provider support for that exact model identifier. It is optional and separate from the local Qwen path and from phone GPT vision.

# 18. Backend endpoints, state, storage and networking

## 18.1 Browser HTTP contract

| Endpoint | Purpose | Important boundary |
|---|---|---|
| GET /api/status | Runtime readiness and request token | Readiness is service state, not measured inference speed |
| POST /api/chat | Qwen conversation | Text 1–1600 characters; chat/story mode; session and inference locks |
| POST /api/transcribe | Moonshine WAV transcription | Mono 16 kHz 16-bit PCM, at most 20 seconds |
| POST /api/speak | Kokoro / Piper speech | Accepted engine and voice names; bounded text |
| POST /api/gemini | Optional complete cloud audio reply | Separate cloud key and provider availability |
| POST /api/gemini-stream | Optional streamed cloud audio/text | Server-sent events bridge to WebSocket result |
| POST /api/memory | Retrieve session turns and notes | Session-specific local state |
| POST /api/reset | Clear session history and notes | Does not delete unrelated browser clip libraries |
| POST /api/cancel | Cancel active generation / audio request | Sets cancellation and closes the active model connection |

The server rejects an unexpected Host, unexpected Origin, missing current X-Milo-Token, empty / oversized body, invalid session ID and unknown operation. Request bodies are capped at five MiB. Assets use a whitelist and resolved-path checks for vendored MediaPipe files. The application uses a restrictive content security policy and no-store responses. The token is an application request guard; private-network access control still belongs to the serving environment.

## 18.2 Conversation and visual memory

Phone conversation retains at most three user/reply pairs in memory. It retains a recent protected image for two minutes and can attach it to qualifying related follow-ups. The follow-up selection is a word/context heuristic, not a general visual-memory retrieval system. Stop and end call clear the image and table-dialogue state. No photo gallery write is part of this flow.

Browser sessions use an ID matching a bounded alphanumeric/hyphen pattern. Files retain the last six turns and eight notes and are saved through a temporary file replacement. Generation uses only a small recent subset and a few story notes. The browser's animation library and emotion mappings use local storage. That storage is distinct from server session files and from phone preferences.

## 18.3 Tailscale access

The private browser demo uses Tailscale Serve over HTTPS port 8443, forwarding to the local loopback server on port 8000. llama.cpp remains on loopback 8788. The startup script checks the connected Tailscale state and validates the private .ts.net name, preserves conflicting port configuration, and refuses an endpoint with Funnel enabled. It records the exact permitted HTTPS origin for server checks.

Remote browser use still runs Qwen and speech on the Windows computer. It does not move those models onto the phone. HTTPS supplies the secure context browsers commonly require for microphone/camera permission, while the user still grants permission in the browser. Tailnet access policy determines who can reach the private endpoint. Private hostnames, network credentials and device identifiers are intentionally not reproduced in the shareable document.

## 18.4 Secrets and build configuration

The phone debug demo obtains its OpenAI key from local build properties and places it in BuildConfig. The browser reads its optional Gemini key server-side. The handbook contains no key values, Wi-Fi credentials, session tokens, device serials or private signing keys. A distributed production phone app needs an appropriate server-side credential strategy; a build-time key in an APK is recoverable and is not equivalent to a protected backend secret.

# 19. GPT usage, pricing and operating cost

## 19.1 Published rates and active billable operations

Official rates consulted for GPT-4.1 mini are USD $0.40 per million input tokens, $0.10 per million cached input tokens and $1.60 per million output tokens. The phone's ordinary conversation and visual replies both use this model. Android ASR/TTS do not create OpenAI transcription or speech-generation charges in the current path. Responses requests have no separate flat request fee for the operations used here. [R1, R2]

The historical gpt-4o-transcribe trial was approximately $0.006 per audio minute at the published rate. It is not active phone ASR. The local Qwen/Moonshine/Kokoro path has no per-token provider bill, but still consumes the Windows computer's electricity, memory, storage and operating time. Optional Gemini usage is a separate provider bill; no current Gemini rate is assumed in this document. [R2]

## 19.2 Cost equation

For a GPT request, let U be uncached input tokens, C cached input tokens and O output tokens. The estimated standard-rate cost in dollars is (0.40 × U + 0.10 × C + 1.60 × O) / 1,000,000. Image tokens contribute to input. The system instructions and replayed conversation contribute too. A response's internal tags are output tokens even when stripped before speech.

The client limits output to 380 tokens. At the listed output rate, a full 380-token answer contributes $0.000608 in output charge. Actual requests may use fewer tokens. The cap does not cap input charges. A semantic action that requires a preliminary text-model decision and then a vision-model response can cost two requests. A local directly recognized command can avoid that preliminary call.

## 19.3 Image-input estimates

The documented GPT-4.1 mini image calculation uses 32 × 32 patches, a resizing patch budget and a 1.62 multiplier. At the listed input rate, the following examples are illustrative estimates for the configured high-detail input. The service's final usage is authoritative, especially when resizing and rounding apply. [R6]

| Protected image dimensions | Estimated patches | Estimated billable image tokens | Image input cost |
|---|---|---|---|
| 640 × 480 | 20 × 15 = 300 | 486 | $0.0001944 |
| 1024 × 1024 | 32 × 32 = 1024 | 1659 after rounding | $0.0006636 |
| 1280 × 720 | 40 × 23 = 920 | 1491 after rounding | $0.0005964 |
| 1280 × 960 | 40 × 30 = 1200 | 1944 | $0.0007776 |
| Three 1280 × 960 views | 3600 across three images | 5832 total | $0.0023328 |

JPEG quality or a smaller byte count does not directly replace the model's dimension-based token rule. Blurring a face is a privacy transform, not a documented token discount. A square 1280 image can require additional service resizing; it is omitted from this simplified no-resize table rather than assigning it an inaccurate patch count.

## 19.4 Demonstration budgets

Assume 2,000 uncached nonimage input tokens and 200 output tokens per request, with no cached-input credit. This is an explicit example workload, not measured application usage. The nonimage base is $0.00112 per request. A 1280 × 960 protected still adds $0.0007776, giving $0.0018976. A three-view sweep adds $0.0023328, giving $0.0034528.

| Illustrative workload | Estimated cost |
|---|---|
| 100 text requests | $0.112 |
| 100 one-image requests | $0.18976 |
| 100 three-view requests | $0.34528 |
| 1,000 text requests | $1.12 |
| 1,000 one-image requests | $1.8976 |
| 1,000 three-view requests | $3.4528 |
| Demo: 100 text turns + 20 single images + 5 look-around sweeps | $0.167216 |
| Same illustrative demo once/day for 30 days | $5.01648 |

The figures exclude taxes, currency conversion, any provider-plan differences, retries, unrelated API use, optional Gemini, hardware, network service and computer power. They do not represent an invoice. Increasing prompt size or resending a recent visual input changes the input charge, even if the spoken reply is short.

## 19.5 Measurement and cost controls

The current phone client parses response prose but does not accumulate the response's usage object into a local billing ledger. Actual historical GPT spend therefore cannot be reconstructed from this repository alone. Obtain it from the relevant API account's usage/export with an identified date range. A future ledger could record model, request type, input/output/cached counts, number of images, latency, retry outcome and cost estimate without recording raw child speech or images.

Practical controls are short stable instructions, bounded recent history, purposeful image capture, image sizing appropriate to the question, local routing of obvious commands, output caps and account-side budgets. These are planning options; preparing this handbook does not modify the app's model, prompt size, image quality or account limits. Prompt caching can reduce eligible repeated input charges, but the current client does not guarantee cache hits.

[[figure:cost-chart|Illustrative GPT per-request costs for the explicitly stated workload. These are arithmetic estimates, not actual recorded spend.]]

# 20. Detailed module responsibilities

## 20.1 MainActivity

MainActivity coordinates the complete phone session. onCreate initializes hardware, sensor, face renderer, speech player, camera callbacks and controls. Camera callbacks select and predict a target, report detector measurements and stabilize emotion changes. Speech callbacks align expression and captured motions with each beat and resume either a pending photo return or the call. The UI builder adds the face overlay and scrollable controls.

connect handles required Bluetooth permissions and begins the selected hardware connection. markRestPosition stores the visible face reference and resets authorization. startCalibration checks prerequisites, begins session and gyro calibration and gives calibration exclusive motor ownership. resetCalibration cancels active motor behaviors, clears learned optical/gyro mappings, disarms hardware and stops motion.

toggleCall and endCall manage microphone permission, call generation, camera activation, speech cancellation and recent visual state. listenForCall, stopListening, scheduleListening and retryListening control recognition attempts and delayed restarts. answer routes a recognized or typed request through TableDialogue, optionally uses recent protected visual context, performs a generated reply and rejects callbacks with an obsolete epoch.

startSketch validates camera and physical prerequisites, stores previous state, and starts the appropriate stationary, table, tour or direction sequence. captureSketch obtains protected JPEGs and performs one subject-focused GPT call when the last view is ready. restoreSketchCamera matches the prior camera state. cancelSketch invalidates asynchronous results. finishSketch stops the sequence, restores camera and follow state, sets any appropriate pose hold and resumes the same active call.

speak, speakBeats and emotion coordinate expression, voice and bounded gesture behavior. wakeForInteraction queues a request behind an active return/wake. cancelSleep and postponeNap reset or delay natural quiet behavior. finishManualMovement restores the originally saved Follow face setting at the arrow timeout. motion chooses directional pulses or simple gestures from model output.

The loop handles connection-session changes, camera scheduling, optical predictions, calibration results, live-route and sleepy transitions, photo progression, gesture samples, movement priority, angle reporting, final freshness checks and next tick. onResume starts gyro and the loop; onPause stops everything, ends calls and disconnects; onDestroy releases microphone, speech, camera and worker resources. UI helper functions construct rows, buttons, text and diagnostics and do not control physical permissions independently.

## 20.2 CameraController

start binds the front preview and latest-frame analysis with generation checks. It runs low-latency face detection and a separate throttled expression landmarker. stop invalidates pending work and unbinds camera use cases. takeSketchPhoto switches to the chosen still camera, rotates and resizes, performs accurate all-face detection, calls FacePrivacy, JPEG-encodes protected pixels and sends the result to the current callback. close releases initialized model objects and the executor.

## 20.3 FaceArtwork, RobotView and FacePerformance

FaceArtwork loads generated geometry, parses paths and colors into cached shapes, checks that all emotions exist, answers whether an expression has a layer, and draws that layer. RobotView converts gaze, blink, speech and sleepiness into a full face frame through onDraw, drawFace, drawMouth and smooth. FacePerformance defines emotion keys and prosody, speech beats, emotion-tag parsing and audio-driven mouth state. SpeechText removes control tags and nonspoken punctuation/markup before TTS.

## 20.4 AndroidSpeechInput and MiloSpeechPlayer

AndroidSpeechInput owns the system recognizer, recognition callbacks and attempt epoch. MiloSpeechPlayer owns TextToSpeech initialization, queue, utterance IDs, per-beat prosody and progress callbacks. Their separation permits changing recognition without rewriting face rendering, and changing voice without removing call-cancellation checks.

## 20.5 OpenAiConversation

reply builds the current instructions and bounded memory, attaches protected photos when present, performs the HTTPS request, extracts text and interprets control tags. photoContent validates image count, nonempty bytes and five-million-byte per-image limit and creates labeled data URLs. responseText extracts only output_text items. motionFor provides a conservative emotion motion default. readableError converts common HTTP failures into useful status messages without logging credentials.

## 20.6 GyroMotionMonitor and GimbalCameraCalibrator

GyroMotionMonitor subscribes to the sensor, accumulates calibration vectors, normalizes axes, rejects weak/conflicting measurements and integrates angle feedback while reporting motion and freshness. GimbalCameraCalibrator supplies exclusive pulse commands and returns optical displacement only after sensor-confirmed quiet sampling. They solve different measurements and both are needed for calibrated physical control.

## 20.7 CapturedMotion

CapturedMotionLibrary parses the animation asset into closed, scaled trajectories, interpolates a clip pose and differentiates it into bounded drive. CapturedMotionPlayer starts/stops a named clip and returns its drive sample until completion. capturedReplyMotion maps sentence wording to Yes, No or Light no, with negative uncertainty precedence before affirmative matching.

## 20.8 Core movement and attention

Motion.kt defines Drive and GimbalState, the common controller interface, simulated angle integration, stable face selection, optical-calibrated joystick tracking and a gesture arbiter. Attention.kt adds the alpha-beta tracker and high-level attention state. MotorGuard.kt provides the final physical guard. SketchSequence.kt contains MotionSession and photo/direction positioning. LiveAttention.kt schedules bounded routes and non-filler speech wake. SleepyIdle.kt supplies the slow dip, nap, wake and shared braking calculation.

## 20.9 Core language, privacy and audio helpers

TableDialogue.kt holds the request and recent scene, normalizes phrases and resolves one-shot clarification. FacePrivacy.kt is a deterministic pixel transform separate from Android's face detector. Audio.kt provides VAD and generic audio-envelope helpers. SpeechEndpoint.kt handles neural-probability speech endpointing for the retained historical capture path. The appendices document these functions even where the active phone no longer calls them.

## 20.10 HardwareEntry and OsmoMobile2GimbalController

HardwareEntry chooses flavor-specific hardware and adapts arming, angle reporting and fast-travel options without making MainActivity depend on the concrete transport class. The robot Osmo controller handles paired-device discovery, GATT connection, MTU, service characteristics, fragments, packet checksum, drive refresh and guard application. The simulator HardwareEntry supplies no physical motor transport.

The separate test activity and its copy of the Osmo controller are retained diagnostic modules. Their state and safeguards are not automatically updated by a change to the main app's controller. The function reference identifies their separate paths to prevent conflating the two copies.

## 20.11 Browser source modules

server.py owns local models, speech conversion, Qwen prompts, session persistence, optional Gemini, endpoint validation and cancellation. app.js owns the UI's request lifecycle, microphone/WAV creation, speech playback, replay, metrics and memory display. simulator.js owns pose editing, interpolation, timeline, clips, storage, rig camera and playback. runtime.js protects the editor while previewing behavior and resolves emotion bindings and body actions. body.js parses speech and explicit requests into bounded home-relative poses. capture.js owns MediaPipe startup, camera/capture state, countdown, tracks and recorded keys; capture-math.mjs owns landmark-to-angle math, mirror/projection rules and smoothing. style.css and index.html define the layout, controls, accessible labels and visual rig.

## 20.12 Build, model and verification scripts

setup.ps1 prepares a project-local Java and Android toolchain. dev-env.ps1 configures environment paths without shipping those tools. build.ps1 selects flavor and checks, prepares pinned model assets unless skipped, runs Gradle, verifies APK and writes its checksum. verify-apk.ps1 inspects manifest/assets and distinguishes network-allowed robot from an offline simulator artifact. fetch_models.py restores checksum-locked downloads; onnx_metadata.py reads model metadata; fetch_browser_mediapipe.py restores integrity-checked browser runtime files.

prepare-face-design.py converts authored SVGs into the Android vector-layer JSON. preview-face-design.py produces the expression plate. start-browser.ps1 launches loopback services and only restarts the identified project server. start-tailscale.ps1 configures private HTTPS serving while protecting unrelated port mappings. Phone verification scripts exercise installed UI and face behavior. Test scripts use isolated browser profiles and synthetic data rather than silently opening the physical microphone or camera.

# 21. Build, installation, demonstration and troubleshooting

## 21.1 Build environment

The active app uses Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.9, JDK 17, compile/target SDK 35 and minimum SDK 26. Robot native libraries target arm64-v8a. CameraX is 1.4.2, ML Kit face detection 16.1.7 and MediaPipe Tasks Vision 0.10.35. Tests use JUnit 4.13.2 and Robolectric 4.14.1. Exact dependency and model hashes are recorded in project manifests where available.

For a development shell, use PowerShell with the project environment script. The reproducible current verification tasks are :core:test, :app:testSimulatorDebugUnitTest, :app:assembleRobotDebug and :app:lintRobotDebug. Offline Gradle uses already cached artifacts. The default build script contains historical model-preparation steps; a cloud-demo build can skip those preparations because the large offline assets are excluded.

The package is com.balmukund.milo. The robot debug artifact is app/build/outputs/apk/robot/debug/app-robot-debug.apk and is copied to dist under a versioned name and a current pointer. In-place ADB installation uses install -r with the matching development signature. These APKs are development signed. Production release signing and public distribution are separate tasks.

## 21.2 Safe demonstration sequence

Mount and balance the phone with clear travel and no catching cable. Pair the Osmo in Android Bluetooth settings. Open Milo in the foreground, grant required permissions, enable Camera, Connect, keep one stationary face visible, Mark rest and Calibrate. Confirm calibration succeeds before enabling physical following or a movement request. Use a conservative safe down limit appropriate to the actual mount.

Start a call by tapping the face and inspect microphone state in the hamburger when needed. Test an ordinary reply, then a direct left/right request and verify Follow face restores. Show a held object for a front capture. Show a drawing or named table object for a down capture, explanation and return. Test behind and look around only with clear travel. Let Live behavior run quietly, then speak during an active call to verify return/wake before the answer.

## 21.3 Troubleshooting reference

| Symptom | Likely subsystem / check | Recommended next observation |
|---|---|---|
| No listening state | Call not active, permission, recognition service or retry state | Open controls; verify Call Milo and microphone status |
| Random or missing words | Android recognizer, room noise or service behavior | Test near/far speaker and quiet room; do not assume custom VAD is active |
| No spoken reply | Voice data, TTS initialization, API failure | Voice test without API; inspect status and English voice installation |
| Cannot move despite connection | Session not calibrated | Mark a recent visible face and complete calibration |
| Moves in wrong direction | Optical or gyro sign calibration | Stop, reset at balanced rest, recalibrate with stationary face |
| Follows slowly | Face offset, speed limit, detection latency, BLE cadence | Inspect fresh detections and requested command before raising caps |
| Keeps drifting after face loss | Stale timestamp / prediction regression | Confirm stop by 300 ms at controller and hardware guard |
| Follow switch stays off after turn | State-restoration regression | Verify 0.3.22 installed; compare prior switch and completion outcome |
| Repeated table question | Pending-request consumption or model action routing | Inspect exact recognized words; test vague request then yes once |
| Photo not taken | Camera permission/availability, settle or privacy-detector failure | Inspect current sequence phase and error; never bypass sanitization |
| Named object answer includes unrelated scene | Prompt subject restriction | Compare request, chosen location and attached visual subject |
| Look around fails | Travel bounds, stale gyro, timeout or BLE | Test individual bounded directions; verify sweep clearance |
| Browser camera unavailable | Permission, secure context, device ownership | Check localhost/private HTTPS, browser permission and camera occupancy |
| Browser busy / 409 | Session or inference lock | Wait for existing work or cancel; avoid duplicate simultaneous requests |
| Cloud reply fails | Key, network, provider availability or request limit | Inspect safe status; check account without exposing key values |

## 21.4 Physical acceptance still required

Measure detector throughput, gyro freshness, BLE response, overshoot, face-loss stop, motion return, multiple faces, actual down clearance, glasses/hair visibility after masking, speech recognition in the intended room, sustained memory and thermal behavior. Test RAM Boost on and off if restoring phone-local inference. Automated tests do not provide those physical measurements.

# 22. Tests, known limits and remaining product work

## 22.1 Latest verification evidence

The latest recorded 0.3.22 build succeeded with 75 passing automated tests: 54 core and 21 app tests. Android robot assembly and lint completed successfully. The test appendix lists each suite and every test case from result XML, including follow restoration across directions and repeated manual arrow completion, and cancellation by Stop. These are actual latest local results, not projected test counts.

Core suites cover audio, joystick convergence/signs/freshness/overshoot, face privacy, live attention, basic motion, motor guard, sketch sequences, visual commands, idle behavior and voice/table semantics. App suites cover face performance, speech cleanup, multi-image request building and activity/lifecycle behavior. Browser tests separately cover editor isolation, runtime motions and cancellation, camera capture, model processing and gizmo math. Browser suites were exercised during development; this documentation task does not claim to have rerun every browser inference test.

## 22.2 Current limitations

The phone demo needs a reachable OpenAI service for generated conversation and vision. Android ASR availability and processing are provider-dependent. Custom noise suppression disablement and all-microphone capture are historical trials, not active features. Visual follow-ups retain one recent protected image for a short period, not a continuous scene model. Gyro integration can drift and calibration does not find mechanical stops. The direct BLE protocol targets the tested OM2 implementation, not universal gimbal compatibility.

The browser can run a visual behavior preview and local conversation, but its motion does not operate the physical robot. Upstream Qwen vision capability is not connected to the current local browser photo workflow. Source assets, the retained JNI bridge and original offline requirements do not make the latest APK fully offline. Barge-in during TTS, white-paper detection, a complete thermal scheduler, long-term story memory, background operation and release credential infrastructure remain outside demonstrated current behavior.

## 22.3 Planned integration opportunities

Future product work can restore and benchmark a standalone local phone language/speech stack, add a protected credential backend for cloud vision, implement explicit account usage logging, verify intended-room recognition, add production signing, finish resource scheduling, improve visual retention and clarify secure data lifecycle. Any expansion must preserve current movement authorization, cancellation tokens, protected upload boundary and the restored speech baseline unless a measured replacement is accepted.

The original requirements appendix records the broader design direction. Its resource and latency budgets, suggested classes and feature descriptions are requirements or proposals, not additional modules silently present in the active APK.

# 23. References and provenance

R1. OpenAI, GPT-4.1 mini model and standard token rates: https://developers.openai.com/api/docs/models/gpt-4.1-mini . Consulted 14 October 2026.

R2. OpenAI, API pricing including transcription and endpoint billing: https://developers.openai.com/api/docs/pricing . Consulted 14 October 2026. Costs in this handbook are explicitly stated workload calculations, not account billing exports.

R3. Motorola, motorola edge – 2024 specifications: https://en-us.support.motorola.com/app/answers/detail/a_id/183065/p/30,2660,4612, . Consulted 14 October 2026.

R4. DJI, Osmo Mobile 2 support specifications and user manual: https://www.dji.com/support/product/osmo-mobile-2 and https://dl.djicdn.com/downloads/Osmo%20Mobile%202/20181107/Osmo_Mobile_2_User_Manual_EN.pdf . Consulted 14 October 2026.

R5. Qwen, upstream Qwen3.5-2B model card: https://huggingface.co/Qwen/Qwen3.5-2B . The project conversion and pinned checksum are separately recorded in models/sources.lock.json.

R6. OpenAI, image input token calculation: https://developers.openai.com/api/docs/guides/images-vision . Consulted 14 October 2026.

R7. Google, Face Landmarker web integration: https://developers.google.com/edge/mediapipe/solutions/vision/face_landmarker/web_js . Project runtime version is pinned separately.

R8. Sherpa-ONNX upstream: https://github.com/k2-fsa/sherpa-onnx . Model download URLs, archive hashes and retained licenses are in the inventory appendices.

R9. Android, TTS playback/synthesis callback reference: https://developer.android.com/reference/android/speech/tts/UtteranceProgressListener . Project behavior is documented from MiloSpeechPlayer and SpeechAnimation source.

R10. Primary project evidence: app/build.gradle.kts, first-party app/core/browser sources, original BUILD.md.txt, docs/SKETCH-CAMERA.md, docs/face-performance.md, browser/README.md, sources.lock.json, preserved APKs, and latest test-result XML. Source hashes in the appendices identify the snapshot used for this edition.

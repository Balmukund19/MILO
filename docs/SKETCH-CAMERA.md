# Sketch camera (0.3.9)

## Follow restoration (0.3.22)

Completed turn commands and photo sequences restore the previous Follow face
setting. Manual arrow buttons temporarily pause follow and restore it when the
last button movement ends. Repeated arrow presses preserve the original setting.
When follow was enabled, completed turns resume tracking immediately rather than
holding their pose for 30 seconds. Stop, disconnect, and calibration reset cancel
pending restoration.

## Merged live attention (0.3.21)

Live behavior is enabled by default in the controls menu. It combines the
continuous face joystick with slow, bounded idle glances: after roughly 12 quiet
seconds at a centered, stable face, Milo looks left/right or diagonally at 4–5
degrees/second, pauses at each pose, returns to the last face-facing pose, and
checks in with the face joystick. Every second completed wander cycle can start
the existing sleepy dip, nap, and quick wake. Turning Live behavior off preserves
the pure Follow face mode.

The idle reference is frozen at the latest stable, centered face-facing yaw and
pitch before a wander starts. Idle poses and sleep stay within a 60-degree radial
deviation and existing calibrated travel limits. Targets leave a two-degree
margin. Camera edge checks return earlier, a missing face returns to the reference,
and the sleepy dip shortens when the face nears an edge. A 60-degree bound alone
cannot guarantee that a face stays visible for every camera, distance, and pose.

During an active Call Milo session, ASR remains available while idle. A recognized
non-filler utterance switches to return/wake, opens the robot's sleepy eyes, and
defers the request until the saved pose is reached, then resumes attentive
conversation. This validates non-filler text, not semantic understanding or a
guarantee against ASR errors. RMS/noise and filler-only results do not wake it.
Ending the call turns the microphone off; there is no hidden background listening.
Stop, reconnect, stale angles, camera off, and calibration loss cancel movement
and pending wake callbacks. Manual controls, photo sequences, and calibration
retain ownership of the motors. Mounted-device timing and field-of-view need
physical testing before relying on face visibility.

## Continuous face joystick (0.3.20)

When Follow face is enabled, both axes drive continuously from the selected
face's offset from the image center. Motor speed scales linearly with distance,
with a 2-percent neutral zone and no minimum-speed floor. A crossing of center
reverses the requested correction. Optical calibration supplies negative-feedback
signs for both axes. Mark rest remains required for calibration; the tracking
target is now the image center rather than the face position recorded at Mark rest.

Gyro movement no longer pauses face corrections. Follow mode keeps camera
analysis at a requested 50 ms interval, bypasses idle polling timers, and owns
the motors ahead of decorative speech gestures. Manual movement, calibration,
photo sequences, and Stop retain priority. Expression analysis runs separately
at 200 ms intervals to leave more processing time for face position detection.

Prediction leads by at most 80 ms and preserves the actual detection timestamp.
Missing detections hold briefly, fade after 150 ms, and stop by 300 ms. A missing
face leaves the joystick neutral; it does not trigger a blind yaw search. Existing
motor caps, acceleration ramp, session calibration lock, and angle limits remain.
Tests simulate both calibrated axis signs, diagonal tracking, delayed camera
frames, overshoot correction, data loss, and speed scaling. Physical response and
camera throughput still need measuring on the mounted phone.

## Phone face privacy and natural descriptions (0.3.19)

Every camera capture, including rear views and each look-around view, runs a
separate accurate ML Kit face detector on the oriented still. All detected face
regions receive padded, coarse averaging (at most 8 by 10 samples) and smooth
interpolation before JPEG encoding. Only that sanitized JPEG enters visual API
requests and recent-photo memory. Hair and objects outside the face region stay
unchanged. Detector errors and timeouts fail the capture rather than uploading
an original. Capture runs off the main thread; face-follow settings are unchanged.

Ordinary speech describes the current subject directly rather than referring to
a photograph, snapshot, or image. Hair, clothes, and accessories are described
only if visible; Milo must not identify people or infer obscured face details.
General brain questions use the requested Qwen 3 demo persona. This is a prompt
identity change, not a runtime migration: the current phone conversation client
still calls the existing OpenAI endpoint. The Tailscale browser is unchanged.

Face detection can miss small, side-on, or occluded faces. Blur is a reduction of
identification risk, not proof of anonymity; hair, clothing, and scene context may
still identify someone. Glasses within the masked region may become too unclear
to describe. Real-device detection and output need testing with representative
lighting, poses, and multiple people before relying on this as anonymization.

## More attentive face tracking (0.3.18)

Face-follow responsiveness is set to 1.6 times its previous setting. Position
smoothing responds with a 100 ms time constant instead of 160 ms, head-attention
and tracking activation thresholds are divided by 1.6, and correction gain and
controller acceleration are multiplied by 1.6. Hysteresis remains in place.
The requested speed ceiling, hardware acceleration/speed limits, calibration
lock, stale-data stop, and travel boundaries are unchanged. This is controller
tuning, not a measured claim of 60 percent faster physical motion.

## Visual commands (0.3.16)

- "Look what's behind" / "see behind you": one rear-camera photo with no head
  movement, independent of the table camera switch.
- "Milo turn left/right/up/down": a sensor-confirmed 30-degree step, clamped to
  normal yaw ±67.5 degrees and pitch ±37.5 degrees. Holds the new position;
  face follow is paused and idle recentering is deferred for 30 seconds.
- "Look at my laptop", a book, cup, toy, or another tabletop object: uses the
  table sequence unless explicitly held up. Descriptions discuss only the
  requested subject. If it is not visible, Milo says so. Broad table/behind
  requests describe the scene; drawing requests retain the story behavior.
- "Look around": left 90 degrees, right 90 degrees, then the starting front
  position, preserving the starting pitch. Each view must settle before capture.
  All three labeled JPEGs are sent in one API request for one combined answer.
  The robot restores the starting pose before resuming face follow.

Turns and sweeps require a connected, calibrated gimbal and fresh angle feedback.
Only the sweep temporarily extends the yaw boundary to cover its three targets
(at most ±157.5 degrees relative to calibrated rest); normal controls keep their
existing limits. Stop, disconnect, stale sensors, or timeouts cancel movement.
Calibration must start at a balanced resting position with clear physical travel.
The requested angles use integrated gyro feedback, not detected mechanical stops.
ASR/TTS use the restored Android speech setup; listening status stays in the menu.

Multi-image input follows [OpenAI's vision guide](https://developers.openai.com/api/docs/guides/images-vision).
The OM2's published controllable pan range is ±160 degrees in its
[user manual](https://dl.djicdn.com/downloads/Osmo%20Mobile%202/20181107/Osmo_Mobile_2_User_Manual_EN.pdf).

Current speech setup: **0.3.14 restores Android ASR/TTS from the 0.3.8 backup**.
The custom ASR descriptions under 0.3.10 and 0.3.12 are historical; see
"Current voice rollback" below for the active behavior.

## Visual conversation and sleepy idle (0.3.12)

ASR now uses local Silero neural speech probabilities for each exposed microphone
channel. Loudness alone cannot trigger an utterance. The channel with the best
speech probability supplies 16 kHz mono audio, with 512 ms pre-roll and about
1.2 seconds for pauses. Brief noise spikes and no-speech windows are discarded
locally; additional transcription token-confidence checks reject uncertain text.
This reduces noise-triggered hallucination opportunities but does not guarantee
perfect recognition or distinguish a nearby TV voice from the speaker. Capture
effects remain disabled; Android still chooses the physical microphone routing.
The bundled detector is from the [sherpa-onnx model release](https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models)
and uses the existing sherpa-onnx 1.12.14 Android library.

"See this," "look at this," "how do I look," and "look at my hands" capture the
current front-camera view with no head movement. Explicit drawing/table requests
tilt down and capture, except a drawing explicitly held up uses the current view.
Ambiguous showing requests ask where the item is. Yes to the table question acts
once; "in my hands" or "holding it up" selects the front view. Recent photo
location informs vague follow-ups for two minutes. The latest image is held in
memory for related conversation, so identity guesses and their corrections do
not automatically request another photo. Stop/end call clear that memory.
The model can select either photo action for semantic variants missed by local
aliases. Photo responses answer the actual subject; drawing story rules apply
to artwork, rather than faces, hands, or real objects.

Front photos require camera permission but no gimbal connection or calibration,
because they send no nonzero motor commands. Tracking and animation pause during
capture and its spoken reply. Table photos retain all movement permission checks.

The repeated Live_Idel clip is replaced with a sensor-controlled sleepy idle.
After 40–75 seconds without interaction, Milo lowers its head at up to 4 degrees
per second, gradually closes its eyes, pauses for 1.6 seconds, then wakes quickly
and returns to the saved pitch/yaw. It requests an 80-degree dip but clamps it to
Safe down travel, which now accepts 0–80 degrees. The default remains 70 degrees;
set 80 only if the mounted phone has that clearance. Calibration does not discover
mechanical stops. Sleep only starts when calibrated, idle, not following, and with
fresh gyro feedback. Calls and text requests wake the head before proceeding;
Stop, sensor loss, disconnect, and leaving the app cancel it. This motion still
needs a mounted-device test.

In 0.3.11, sketch replies focus on imagination: a recognizable subject becomes
a tiny playful story, rather than a literal description or unsolicited drawing
critique. An ambiguous sketch gets one tentative, specific guess and a short
question the child can correct. If there are no usable visual clues, Milo asks
who or what belongs in the child's story. After the child clarifies, Milo uses
their intended subject for the story. Shape lists and generic labels are avoided.

Every connection, reconnect, app restart, or Stop resets movement permission.
Connect, keep a stationary face visible, mark rest, and press Calibrate. Only
explicit calibration pulses may move the gimbal while it is locked. Optical
direction calibration and fresh gyro angle feedback must both succeed.
Saved rest markers never unlock movement. If calibration fails or sensor data
stops arriving, motion remains locked.

Recorded animations travel 1.5 times farther and take 1.5 times longer, keeping
the existing velocity cap. Emotion gestures and directional pulses also last
1.5 times longer. Face-follow speed and calibration pulses retain their prior
settings. Normal software travel caps are 67.5 degrees yaw and 37.5 degrees
pitch from calibrated rest; all movements remain subject to these caps.

Say “look what I have sketched”, “look at my drawing”, “check my sketch”, or
“take a picture” in Call Milo, or type the phrase and press Send command.
Front camera is the default. Enable Use rear camera for sketches if needed.
Set Safe down travel to the clearance available in your mount (0–70 degrees).
The controller requests 70 degrees down relative to the current pose, clamped
to that configured limit from calibrated rest. Direction comes from optical
calibration, and angle change comes from the phone gyro, not BLE encoders.
Calibration does not discover physical end stops. Mount clearance and the
configured travel limit must be checked physically; gyro integration can drift
and is not absolute mechanical position telemetry.

Tracking and idle movements pause. The controller waits for the target angle
and a stationary settling period before capture. A single orientation-corrected
JPEG (maximum 1280 pixels on the longer side) is sent to the existing OpenAI
Responses API with a sketch feedback prompt. It is held in memory and is not
saved to the phone gallery. Spoken feedback uses the existing face, voice, and
word-triggered movements, then the gimbal returns to its saved starting pitch.
Tracking resumes only after the return completes.

Camera/API errors attempt a controlled return. Sensor loss, disconnect, movement
timeouts, Stop, and leaving the app cancel the sequence and stop movement.
Callbacks from canceled requests cannot restart capture, speech, or movement.
Stop locks movement until a new calibration. Keep the phone foregrounded for
the complete sequence. Camera and API behavior need a physical phone test;
unit tests exercise the state machine without transmitting photos.

Photo input format follows the [official OpenAI vision documentation](https://developers.openai.com/api/docs/guides/images-vision?api-mode=responses).


## Current voice rollback (0.3.14)

Voice input is restored to the Android SpeechRecognizer used in the saved 0.3.8
app: the system default recognizer with a free-form language-model request,
immediate listening when a call starts, and 600 ms retries. No custom microphone
routing, effects controls, neural VAD, or OpenAI transcription request is used.
The listening indicator and microphone meter are inside the hamburger controls
menu (0.3.15). They use recognition callbacks and the service's RMS meter.
Android TTS playback and its progress listener match the saved 0.3.8 app's
instructions, including sentence rate/pitch and its 110 ms inter-sentence pause.
Gimbal calibration, sketch photos, story prompts, and idle animations remain.

## Previous voice and table update (0.3.10; voice input superseded)

Call Milo records PCM directly from the built-in microphone input instead of
repeatedly reconnecting Android SpeechRecognizer. It requests 48 kHz stereo,
falling back to mono if stereo cannot initialize. UNPROCESSED is requested when
Android reports support; otherwise VOICE_RECOGNITION is used. NoiseSuppressor,
AutomaticGainControl, and AcousticEchoCanceler instances are disabled.
Diagnostics report the selected source, channel count, and effect state.
Android/phone firmware controls physical microphone routing and hardware DSP;
stereo does not guarantee every physical mic is independently active.

Utterances retain 500 ms of pre-roll and allow 1.2 seconds of silence before
ending, with a 30 second maximum listening window. WAV audio is held in memory
and sent to OpenAI gpt-4o-transcribe in English, without saving it locally.
Recording stops during Milo's speech, API responses, and photo movement.
The face screen shows microphone startup, Listening, Hearing you, transcription,
and speaking states even with the controls closed. Its input meter uses captured
audio level independently of speech detection; it does not amplify recorded audio.
Tap the face to start a call. Leaving the app ends the call; returning requires
another tap rather than automatically opening the microphone.
Canceled results and delayed retries cannot resume an ended call. Internet and
transcription access for the configured key are required. Recognition accuracy
needs testing with the speaker and background noise in the intended room.

Direct drawing requests include "see what I have drawn" and "look what I have
drown." Vague requests such as "look at this," "check this out," or "see what I
have made" ask "Are you showing something on the table?" The conversation model
can request the same confirmation for other semantic showing requests. A yes
starts the photo sequence only with valid calibration. No, a changed subject,
Stop, an ended call, or 90 seconds without a reply clears confirmation.

Down and return pitch request up to the OM2 specified maximum controllable
speed of 120 degrees/second. Acceleration is ramped, speed decreases near the
target to account for BLE/control delay, and stationary settling is required.
Normal tracking and animation speed caps are unchanged. This is a speed request,
not a measurement of achieved speed. Calibration, feedback freshness, and
configured limits still apply at the motor boundary.

References: [Android audio recording](https://developer.android.com/media/platform/mediarecorder),
[OpenAI transcription API](https://developers.openai.com/api/reference/resources/audio/subresources/transcriptions/methods/create),
[DJI OM2 manual](https://dl.djicdn.com/downloads/Osmo%20Mobile%202/20181107/Osmo_Mobile_2_User_Manual_EN.pdf).

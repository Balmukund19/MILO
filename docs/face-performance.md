# Milo face and speech performance

The Android app opens to the full-screen face. Tap the face to start/end a call.
Use the bottom-left menu (or hold the face) for controls. **Voice test** speaks
with the selected expression. **Story test** previews sentence-level expression
and voice changes locally, without recording the microphone or calling the API.
The Camera control enables gaze tracking; the white eye positions stay fixed,
while the pupils and their highlights ease toward the tracked person. Physical
head following still uses the existing Connect / Mark rest / Calibrate controls.

Artwork comes from `MILO-face design/state/*.svg`. Run
`python scripts/prepare-face-design.py` after changing those files. The generated
`app/src/main/assets/face-design.json` retains the source vector paths, colours,
highlights, expression eyelids, brows, blush, tears and mouths. SVG filter effects
are omitted. The square artboard and thin framing guides are not part of the face.
`python scripts/preview-face-design.py` renders a reference contact sheet.

All 14 expressions are shared by the renderer, controls and reply parser:
neutral, happy, excited, curious, thinking, sad, surprised, amazed, calm,
confused, giggling, suspense, sleepy-idle and wink. An expression change happens
inside a blink to avoid doubled pupils. Camera expression changes must remain
stable for 450 ms; they cannot override an active spoken performance. Manual
expression selections have a ten-second hold.

Replies carry an emotion tag after each sentence. Tags never reach speech.
Each sentence uses that emotion's Android TTS rate/pitch and facial design.
Native TTS PCM callbacks produce 20 ms loudness windows. Playback start and word
timings align the mouth to sound, including silent closures. Rounded sounds
alter mouth width. Brows respond subtly to emphasis. No raw voice audio is saved.
Engines that do not provide PCM use a bounded text animation fallback; this is
approximate lip motion, not phoneme recognition. Stop, interruption, backgrounding
and errors clear the animation, and stale callbacks cannot reopen the mouth.

Android timing reference:
https://developer.android.com/reference/android/speech/tts/UtteranceProgressListener

Validation uses `:app:testSimulatorDebugUnitTest`, `:core:test`, and a robot APK
install on the Motorola Edge 2024. The separate existing Osmo controller lint
errors are outside this face change.

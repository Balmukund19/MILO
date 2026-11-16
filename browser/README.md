# Milo browser editor

Start: `powershell -ExecutionPolicy Bypass -File scripts/start-browser.ps1`

Open http://127.0.0.1:8000/. The local Qwen service runs on port 8788.
Use `-Restart` when the Python server code changes. Browser files reload on refresh.

For private Tailscale HTTPS, run `powershell -ExecutionPolicy Bypass -File scripts/start-tailscale.ps1`.
The script prints the endpoint and runs Serve in the background on port 8443.

Milo describes its visible robot head and the Osmo Mobile 2 as its moving neck.
In Run mode, affirmative speech cues nod and negative speech cues shake the head.
"Show me how your head moves" starts a left/right/up/down demonstration, then
returns to the starting pose. Explicit direction/demo requests start Run mode if
needed. Stop cancels speech, scheduled cues, and movement. This browser animates
the preview; physical motor control remains in the Android app.

- Drag the screen to move the rig; Shift-drag rotates pan/tilt. Inspector fields also set X/Y/Z, pan, tilt, and roll.
- Drag the background to orbit; scroll to zoom. Front and Perspective reset the camera.
- Choose a timeline time, set a pose/expression, then **Set key** (`K`). Set key replaces a key at the same time.
- Name the clip and **Save**. **Play** (`Space`) replays it. Scrub the ruler or enter an exact time.
- Select a diamond to edit it. Set **Key time** and **Move key** to retime it; **Delete key** removes it.
- Clip duration is 0.1–60 seconds. Shortening past an existing key is rejected. Expressions hold until the next key; numeric channels use the selected interpolation.
- Clips save in this browser's local storage. Export/import JSON for backups and transfer. Use the same hostname to access the same storage.

## Camera capture

- Set the clip duration, up to 60 seconds, then press **Capture movements** and allow the PC camera. Once a face is visible, a three-second countdown starts. Hold a comfortable center pose during the countdown; move when it disappears.
- The simulator follows head pan/tilt/roll plus eyelid, mouth, and brow movement. X/Y/Z placement stays fixed. Looking up tilts the screen up; left/right uses the mirrored camera mapping. It records up to 15 keyframes per second into a new capture clip, preserving the previous clip. Name the take and **Save**, or **Export** a JSON copy. Use **Play** to replay without the camera.
- **Ease** sets movement smoothing from 0% (immediate) to 100% (gentle, with more lag). Smoothing is baked into the recorded rotations.
- Camera and simulator share the scene equally while the camera is on. The face origin and XYZ markers follow its pose; **Gizmo** toggles the markers.
- **Camera** enables live preview without recording. **Center** recalibrates the preview. **Stop capture** ends early; losing the face during recording stops the take and keeps valid keys. Camera tracks stop when the take ends, the tab becomes hidden, or the camera disconnects.
- Video is processed in this browser and is not uploaded or saved. Only the animation pose and facial coefficients are stored. Placement is anchored to the first key during editor playback, including older clips that contained changing positions.

The editor serves the same `app/src/main/assets/face_landmarker.task` used by Android. Its MediaPipe Tasks Vision 0.10.35 JS/WASM runtime is vendored locally; rerun `python scripts/fetch_browser_mediapipe.py` to restore the integrity-checked files. Implementation reference: [Google's Face Landmarker Web guide](https://developers.google.com/edge/mediapipe/solutions/vision/face_landmarker/web_js).

`python browser/capture_test.py` tests the recording controller using synthetic camera/pose data. `python browser/capture_model_test.py` runs the real model with the public MediaPipe portrait fixture; see the script for the fixture URL. Neither test uses the PC's physical camera.

This is a visual joint simulator with pixel positions and degree rotations. It does not send motor commands or run the Android APK. Chat, microphone transcription, and speech use the local Python backend; Gemini uses the existing cloud option.

`python browser/editor_test.py` checks the editor in an isolated Edge profile. `python browser/smoke_test.py` exercises local inference, ASR, and TTS with synthetic test prompts.

## Run the app

**Run the app** starts a browser behavior preview using the existing conversation, voice, and Chat/Story controls. The editor clip is preserved and editing is locked until **Stop app**. This mode simulates behavior; it does not execute the Android APK.

Open **App movements** and assign a saved animation to each emotion. These assignments persist in this browser. Speech/story emotion cues trigger the assigned clip; unassigned emotions use the Android app's gesture pattern (happy/excited nod, curious/thinking tilt, surprised look up, sad look down). Position is always fixed, and gestures ease back to the starting rotation. The expression buttons can trigger the same movements manually while running.

**Stop** cancels the current conversation/audio and gesture. **Stop app** restores the editor pose. Existing conversation history continues using the same backend session.

`python browser/runtime_test.py` checks fixed placement, pitch/yaw direction, smoothing, saved emotion bindings, story cues, speech/gesture playback, cancellation, and editor isolation.

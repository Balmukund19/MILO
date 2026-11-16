# Simulator test guide

Artifact: `dist/milo-simulator-debug.apk` (development-signed, ARM64, Android 8+).

1. Install and open **Milo Simulator** on the Motorola Edge 2024.
2. Tap **Connect**. Tap Left/Right/Up/Down. Each tap moves for 350 ms. Check the yaw/pitch measurements and animated gaze. The physical Osmo will not move.
3. Change speed. Tap **Center** and verify both angles return to zero.
4. Enable **Moving target test**, then **Follow target**. The displayed target moves and simulated yaw/pitch should change smoothly.
5. Tap Nod or Shake while following. The gesture takes priority, then following resumes.
6. Tap **STOP**. Following and the synthetic target turn off; motion stops immediately.
7. Tap **Start front camera**, grant permission, then enable **Follow target**. Move your face in the camera view. Simulated commands and gaze should follow. Move out of frame: commands must return to zero within 400 ms of the last valid observation. No physical scan occurs.
8. Add another person. The current target should be retained; a distant new face should not immediately steal attention. Reacquisition is allowed after 1.5 seconds.
9. Deny camera permission (or disable it in Android Settings). Manual and synthetic tests must still work.
10. Press Home, return, and lock/unlock. The simulator must be disconnected, camera stopped and tracking off. Reconnect explicitly.
11. Rotate the phone. Activity recreation starts disconnected; all controls should remain reachable by scrolling.
12. Turn on airplane mode, relaunch and repeat the camera test. Face detection is bundled. No first-run download is required.

For the browser live test, run `powershell -ExecutionPolicy Bypass -File scripts/start-browser.ps1`, then visit `http://127.0.0.1:8765/`. It uses only the local Qwen, Moonshine and Kokoro files. Click the microphone control yourself to grant the browser microphone permission and test a spoken turn. Front-camera X coordinates are mirrored to match the preview. Physical axis direction must be calibrated when the real Osmo adapter is implemented.

Report phone/Android version, action taken, expected/actual behavior and the displayed diagnostics. Device FPS, latency, thermals and RAM are not predicted from desktop tests.

# Milo

Offline robot project for Motorola Edge 2024. Product specification: [BUILD.md.txt](BUILD.md.txt).

## Current build: offline simulator and browser lab

The first milestone is an installable Android motion/face-tracking test app. It provides:

- Connect/disconnect, center, timed directional controls and speed adjustment.
- A simulated gimbal with speed, acceleration and angle limits.
- CameraX front camera and bundled offline ML Kit face detection.
- Stable face selection, dead zone, smoothing and stale-target stopping.
- A synthetic moving target for testing without camera permission.
- Animated face, expression selection, nod/shake arbitration.
- Measured detector rate/latency, process RSS, native heap and thermal status.
- Stop-on-background behavior; motion never automatically resumes.

The project now packages verified local Qwen, Moonshine and Kokoro assets. The Android app has an offline microphone, ASR, native Qwen bridge and Kokoro speech pipeline. The live browser lab is also available at `http://127.0.0.1:8000/` while its local server is running. The simulator does not send Bluetooth commands. Its angles are virtual, and do not prove physical tracking.

## Test on the phone

See [docs/TESTING.md](docs/TESTING.md). Install `dist/milo-simulator-debug.apk` through Android's file manager, allowing installation from that source when Android asks. No development computer or network is required to run this APK. Only the optional camera test needs camera permission.

## Build

For a development shell with the project-local tools, run `powershell -ExecutionPolicy Bypass -NoExit -Command ". ./scripts/dev-env.ps1"`. Python dependencies can be restored with `python -m pip install -r browser/requirements-dev.txt`. The browser tests use the installed Microsoft Edge browser.

Requirements: JDK 17, Android SDK platform 35 and build tools, Windows PowerShell. Versions are pinned in the Gradle files and wrapper. Local tools under `.tools` are development-only and are not shipped.

On Windows, `powershell -ExecutionPolicy Bypass -File scripts/setup.ps1` prepares a local, checksum-verified JDK and Android toolchain (review/accept the SDK license when prompted). Alternatively configure your own `JAVA_HOME` and `ANDROID_HOME` (or `local.properties`).

Run `powershell -ExecutionPolicy Bypass -File scripts/build.ps1`. It verifies and packages the pinned offline model files, compiles, tests, checks Android lint, and copies the signed debug APK to `dist`. The installed app does not fetch models.

The test APK uses a local Android debug signing key. Private keys and APKs are ignored by Git. A production signing configuration and model-completeness gate must be added before creating the final `milo-release.apk`; do not rename this simulator to the final release.

## Layout

`core`: Android-independent motion, tracking, target selection and arbitration, with tests.

`app`: Kotlin Android UI, deterministic Canvas face, CameraX/ML Kit, local ASR/TTS and a native llama.cpp Qwen bridge.

`docs`: test procedure and implementation status.

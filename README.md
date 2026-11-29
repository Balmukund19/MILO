# MILO

MILO is an Android robot prototype built around a Motorola Edge (2024) and a phone gimbal. The phone provides an animated face, camera-based tracking, and voice interaction. The browser development lab lets you author expressions and motion clips on a simulated rig.

![MILO's animated face on Android](docs/Milo-Handbook/assets/phone-face-038.png)

*Archive capture from the 0.3.8 Android build.*

## Clone

```sh
git clone https://github.com/Balmukund19/MILO.git
cd MILO
```

## On-device interaction

- **Face and motion** use CameraX and on-device ML Kit face detection for tracking. The simulator supports a synthetic target, manual movement, and motion diagnostics. The hardware path adds calibration and motion limits.
- **Local voice** uses Moonshine for speech recognition, Qwen through llama.cpp for language generation, and Kokoro for speech playback. The [browser lab](browser/README.md) provides a local Qwen conversation workflow for testing.
- **Image responses** use a separate online vision path for requests about a drawing or the surrounding scene.

![Archived Android expression and speech animation frames](docs/Milo-Handbook/assets/phone-speech-contact.png)

*Frames from Android development showing gaze, eyelids, expressions, and mouth animation.*

## Developer UI

The browser editor provides a 3D rig preview, a pose and expression inspector, a keyframe timeline, clip import and export, and a conversation panel. Run mode previews expression-to-motion mappings on the simulated rig.

| Animation editor | Run mode |
| --- | --- |
| ![Browser editor with rig, inspector, and keyframe timeline](docs/Milo-Handbook/assets/browser-current-editor.png) | ![Browser run mode with expression-to-motion mappings](docs/Milo-Handbook/assets/browser-current-run.png) |

The earlier editor capture below shows a saved integration clip with two pose keyframes. The [mobile browser layout](docs/Milo-Handbook/assets/browser-current-mobile.png) stacks the rig, timeline, inspector, and conversation controls.

![Earlier browser editor showing a saved integration clip](docs/Milo-Handbook/assets/browser-editor-archive.png)

## Camera privacy

When MILO captures a still for an image response, it blurs detected faces on the device before sending the processed image. The response uses the rest of the scene as context, such as a drawing or objects on the table. The processed image retains the blurred regions. If face detection returns an error, the capture is discarded. The protection depends on faces being detected.

![Side-by-side comparison of an original still and the same scene with the face blurred while the drawing and table remain clear](docs/Milo-Handbook/assets/camera-privacy-comparison.png)

*AI-generated example using a fictional subject.*

## Build and test

The Android build uses JDK 17, Android SDK platform 35, and the Gradle wrapper. On Windows, prepare the local toolchain and build the simulator with:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/setup.ps1
powershell -ExecutionPolicy Bypass -File scripts/build.ps1
```

The build verifies and packages the pinned local model files, runs tests and lint, and writes the debug simulator APK to `dist/milo-simulator-debug.apk`. See the [phone testing guide](docs/TESTING.md), [product specification](BUILD.md.txt), and [model licenses](MODEL_LICENSES.md). The [browser lab guide](browser/README.md) covers its separate setup.

| Directory | Contents |
| --- | --- |
| `app/` | Android UI, face animation, camera, and speech |
| `core/` | Kotlin motion, tracking, and behavior logic with tests |
| `browser/` | Local development server, animation editor, and simulator |
| `scripts/` | Toolchain setup and build scripts |

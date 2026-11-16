# Engineering status

## Implemented

Simulator, camera detection pipeline, controller, motion arbitration, local microphone VAD, Moonshine ASR, Kokoro TTS, lip state and a Qwen llama.cpp Android bridge are implemented. The desktop browser lab has exercised the exact pinned local Qwen, Moonshine and Kokoro model files. Android packaging and real-device runtime verification remain required before this can be called phone-tested.

## Gates before real gimbal control

- Obtain a DJI developer app key for `com.milo.robot` and the Osmo Mobile 2.
- Integrate a pinned compatible DJI Mobile SDK 4 release and its required Android permissions/native packaging.
- DJI's supported-product table lists Osmo Mobile 2: https://developer.dji.com/mobile-sdk/documentation/introduction/product_introduction.html
- Verify registration and offline behavior on the actual Motorola; SDK registration may affect the specification's fresh-install airplane-mode acceptance.
- Verify connect, disconnect, center, bounded yaw/pitch and state reads before enabling tracking.
- Calibrate camera/motor axis signs and face-loss behavior physically. No undocumented protocol has been invented.

## Next milestones

Finish the Android native build verification, install on the Motorola, measure model startup/RAM/thermal behavior, and test VAD, ASR, response JSON and Kokoro playback offline. Then verify the actual Osmo Mobile 2 connection and axis calibration.

## Known scope limits

- Simulator has bounded absolute angles; tracking uses a damped proportional controller, with no unmeasured PID integral term.
- Face loss immediately stops command output. Neutral physical return must be designed and validated with hardware.
- Manual movement is a timed tap, not press-and-hold.
- Thermal adaptation currently slows only face detection at Android moderate-or-higher thermal status.
- The real Qwen model is large (about 1.3 GB) and makes the development APK large. A release distribution strategy still needs device testing.

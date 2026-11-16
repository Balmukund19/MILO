# Milo 0.4.13 production

Calibration cancels an interrupted observation before checking for a face,
releases camera ownership, restores front-camera analysis and waits up to four
seconds for a fresh face and gyroscope sample. Motors remain locked during
preparation. Stopping, disconnecting or leaving the app cancels this wait.

After those checks, hardware travel coordinates use the new calibration
reference before the small optical test pulses. A cached table-limit angle can
no longer block the pitch pulse. Optical samples must follow the outgoing pulse.

Table/sketch uses front camera; behind uses rear. Story and speech behavior,
single table capture and face-lock restoration are retained.
Version code 38. Saved APK only; physical phone verification is unavailable.

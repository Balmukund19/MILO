# Milo 0.4.10 production

An observation owns movement from its start until capture, response and the
sensor-confirmed return finish. Front-camera analysis stops before moving down.
Face callbacks, automatic face-follow activation, the follow switch and speech
gestures cannot compete with this action. Stale face targets and joystick commands
are cleared at the handoff. The front camera stays off while Milo describes the
table, and while the head returns; it resumes after completion with a fresh face
measurement and the previous follow setting. Cancellation releases the same
ownership state. Calibration, angle and connection checks still apply.

Production table/sketch captures default to the rear camera, then return to the
front camera for face tracking. The existing camera switch remains configurable.
Table observations remain one downward capture without left/right searching.
Explicit look-around retains its three views. Scene memory and voice behavior
remain enabled.

Version code 35. Saved APK only; previous Desktop APKs are preserved.

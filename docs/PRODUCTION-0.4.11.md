# Milo 0.4.11 production

Table capture, analysis errors and response timeouts now queue a brief spoken
explanation before returning, instead of only writing an error to the hidden log.
An analysis timeout does not discard valid calibration. Old late callbacks are
invalidated before speaking the failure message.

Usable single-view visual answers and sketch stories are no longer rejected or
sent through extra API calls merely for missing an exact word-count target.
Sketch requests explicitly ask for recognition followed immediately by a simple
open-ended story. Invisible artwork still produces an honest clarification.
Completed table views use a dedicated narration prompt rather than the general
camera/action-planning prompt. Spoken words come before hidden scene notes so
memory formatting cannot consume the answer before any narration is produced.
Normal one-second thinking fillers finish naturally; a stalled platform playback
callback has a six-second escape so it cannot swallow a ready answer indefinitely.

The one-view table path, rear/front handoff, face-lock pause, privacy filtering,
motion limits, scene memory and existing look-around behavior remain enabled.
Stage diagnostics record capture, API submission and response-to-speech handoff.

Version code 36. APK saved only; previous Desktop builds preserved.

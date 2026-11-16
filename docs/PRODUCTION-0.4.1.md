# Milo 0.4.1 production correction

Updates the regular `com.balmukund.milo` app to version code 26.

Camera actions require an actual visual request. Ordinary conversation no longer
receives a new camera budget, and old images and photo history are excluded
when the current request is unrelated. Unexpected model camera actions are
rejected and the model gets one correction to answer conversationally. The
missing-subject fallback applies only within a deliberately started observation.
Explicit table, object, pointing and directional visual requests remain available.
Follow-ups about an existing view may use it without granting a fresh capture.

“Can you hear me?”, “can you here me?” and “are you listening?” are handled
locally with a direct answer. “Can you see me?” uses recent on-device face
detection. If needed, it waits briefly for a fresh face result after camera
restoration; a missing face prompts the person to come into view, never to point
at themselves. These checks cancel stale visual work rather than starting
another photo/API cycle. Recent self-speech echoes are filtered from ASR;
stop commands remain allowed.

Default stories and continuations now target 56-64 words including the same
continuation invitation, approximately twice the previous 32-word budget.
A 48-word acceptance floor avoids rejecting a useful story for slightly missing
the target. Explicit longer stories allow 100-120 words. Ordinary answers remain capped
at 24 words, and ambiguous drawing clarification questions may stay short.
Existing expressions, thinking clips, sleep/wake and calibrated gestures remain.

Listening now reuses the Android recognition service across sessions rather than
destroying/rebinding it on every turn. Normal restart waits are 80 ms instead of
350-600 ms; recognizer-busy errors retain a 600 ms backoff. The system speech
provider and audio preprocessing choices are unchanged. This reduces avoidable
startup gaps; Android service readiness and end-of-speech latency still apply.
Thinking expressions use a shuffled deck of all seven thinking variants,
changing about every 1.1-2.1 seconds without adjacent repeats.

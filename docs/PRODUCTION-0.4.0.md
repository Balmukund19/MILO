# Milo 0.4.0 production update

Regular Android app: `com.balmukund.milo`, version code 25. This updates the
regular Milo installation and leaves the separate Video Demo app installed.

Ordinary answers aim for 5-16 words and are capped at 24. Default little stories
are capped at 32 words including a short invitation to hear what happens next.
Continuations keep the same story. Explicit longer and bedtime requests retain
their longer/continuous behavior. Speech uses simple words, small fragments and
clear pronunciation. Happy is the usual conversational face; curiosity,
surprise, excitement, uncertainty and other moods follow the actual meaning.

When used as Milo's address, ASR's “my love” is corrected before intent routing.
It is not used as a pet name for the user. The Android ASR and ordinary TTS
providers, voice rate and voice pitch are retained. Four short thinking clips
(Hmm, Oh, Wait, I think) are synthesized and cached on the phone once, then
reused during model waits. If a clip is not ready it is skipped. Thinking audio
stops before the answer or a canceled request. Thinking expressions vary across
the supplied reference artwork.

Yes/yeah/yep trigger a fast two-cycle nod. No/nope trigger a fast two-cycle
left/right shake. Word-range callbacks synchronize the gesture request to
speech; engines lacking them use a timed fallback. A deduplicated cue cannot
fire twice from both callbacks. Gestures return to their original pose and
require connected, calibrated, fresh angle feedback. Explicit operations own
the gimbal and never bypass its limits.

The default face is asleep. Standby cycles through bored/drowsy, dozing, long
sleep and a brief waking peek. After microphone permission is granted, foreground
startup enables listening while visually asleep. On first use, tap the face and
grant microphone access. Speech activity wakes Milo and enables calibrated face
following. Twenty-five seconds without conversation returns to standby. Active
stories, speech, thinking and visual actions keep Milo awake. “Bye Milo” (also
“bye my love” from ASR) is handled locally, gives a short goodbye, then looks
bored and sleeps while listening remains available. Ending the call manually
stops listening; tapping the face starts it again.

When calibrated, standby can slowly lower the head by up to 24 degrees within
the configured down limit, hold a nap, and return home for a wake/peek. Face
animation still works without calibration; no gimbal motion is sent before
calibration or after losing the connection/angle feedback. Face-lock resumes
after the wake return. The new supplied SVG expressions are compiled into the
same vector face renderer, including all six thinking variants, drowsy, dozing,
waking-looking-around and calm-new. The video-demo build remains separate.

The production app retains subject-focused observation, protected face uploads,
front/rear camera choices, bounded adaptive visual retries and local stop
handling. GPT currently serves conversation and vision; this APK does not
claim to be a fully offline language model.

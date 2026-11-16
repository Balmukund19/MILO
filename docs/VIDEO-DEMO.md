# Milo Video Demo 1.1.0

Separate Android app: **Milo Video Demo** (`com.balmukund.milo.videodemo`).
The regular Milo APK, its package and saved Desktop versions are retained.

## Filming setup

1. Install the Video Demo APK. Grant camera, microphone and Bluetooth permissions.
2. Pair the balanced Osmo Mobile 2, Connect, Mark rest with a stationary visible
   face, and Calibrate. A separate installation starts with movement locked.
3. Enable Camera / Follow face / Live behavior as desired. The existing travel
   limits, protected photo upload and follow restoration remain in force.
4. In the hamburger menu enable **Actor mode**. Tap the face to start a call.
5. Say **Milo action**. Milo introduces itself in the first person, includes its
   creator credits, then asks **How do you feel talking to me?** Respond naturally;
   it answers and asks one relevant follow-up question to carry the interview.
6. **Start interview take** is the menu alternative to the spoken cue. **Stop
   story / cut**, **Milo cut**, or turning Actor mode off ends the take.

Actor mode is remembered, but an active interview or bedtime loop never resumes
after restarting the app. Tap the face again to end the call. The existing Stop
button still stops/locks physical motion and requires recalibration.

## Story behavior

- Default: at most **25 spoken words**, with an open ending. Ask **What happens
  next?**, **Continue**, or **Go on** to continue the same story.
- Clear longer-listening intent, for example **Tell me a longer story**, permits
  **50–60 spoken words**. Mere enthusiasm does not request a long story.
- **Tell me a bedtime story** starts continuous **50-word sections**. Sections
  introduce, continue and peacefully finish one story; the next three-section
  story then begins. No confirmation is required between sections.
- During a call, every spoken response listens for **Milo stop**, including
  ordinary conversation, interview, visual descriptions and movement narration.
  Addressed stop commands use partial results when the Android recognizer
  supplies them, without waiting for final transcription. Stop is handled
  locally: it cancels voice, the active demonstration, the story/take and pending
  replies. A recognizer that only supplies final results still supports stop.
  Bedtime mode also
  leaves a short listening gap between sections. Say **Milo stop**, **Stop the
  story**, **That's enough**, or use **Stop story / cut** at any time. Recognition
  depends on the installed Android service and actual speaker/microphone setup;
  the menu stop remains the immediate alternative. With typed requests and no
  active call, use the menu or type a stop request.
- Bedtime continuation is canceled by Stop, ending a call, leaving the app,
  turning Actor mode off, provider failure or TTS failure. Queued/stale results
  cannot restart it. No paid requests are issued after cancellation.

The app checks actual spoken-word counts, permits one bounded rewrite when
needed, caps overlong output, and closes a small remaining gap of up to twelve
words with a gentle night-time bridge. A response still far below the requested
length is rejected instead of advancing an empty story loop. Word limits include the complete drawing description plus its story;
control/emotion tags are excluded. Length validation does not guarantee perfect
narrative quality or exact recognition of the user's intent.

## Drawing and visual conversation

Show a sketch and say **Look at my drawing**. Milo recognizes the closest
supported subject briefly as a character/world, then tells a tiny continuation.
It avoids shape counts and grading. Ambiguous drawings receive a tentative
interpretation; drawings with no usable clues receive a question instead of an
invented identification. Real objects retain factual subject-only descriptions.

Here, table, behind and three-view look-around captures remain available. All
still images pass through the existing all-detected-faces protection before
upload. Camera errors fail rather than upload an original unprotected fallback.

## Movement through conversation

### Purposeful observations

The video version now lets the model choose a combined yaw/tilt and camera,
inspect the protected view, then choose another useful angle. Examples include
**Look who is on the right**, **What's on the left side of the table?**, and
**Look at what I am pointing at**. A direction-only turn still moves without a
photo. New visual requests ask for a fresh view instead of treating an older
attached view as current evidence.

Each request allows up to three captured views. The model gets all views with
their actual bearings and may stop as soon as the subject is clear. If the
subject is missing it may check a different side; repeated/clamped views and a
fourth capture are rejected. The final answer should describe the requested
subject, or ask for clarification when it remains unclear. This can use up to
four main conversation/vision calls, plus one word-count rewrite if needed.
Final observed answers require the model to confirm that the requested subject
is visible/resolved. A missing or unconfirmed target becomes a short clarification
instead of a description or story about an unrelated substitute.

The saved forward pose represents the conversational direction. Milo addresses
the conversational partner as **you** when supported by context, and describes
other people by location and visible clothing/accessories without identifying
an anonymized face. Pointing is inferred from visible gesture clues; an unclear
gesture calls for a question, rather than an invented target.

For a table/scene answer the model may request a slow glance between the areas
already observed while speaking. It keeps the original home pose and resumes
the earlier follow setting afterward. New observations still pass through the
all-face privacy filter. Calibration, gyro freshness, configured pitch travel,
yaw limits, motor ownership, cancellation and **Milo stop** remain enforced.
Stop also listens during adaptive observation movement and API waits in a call.
This is a finite observation loop, not continuous video or biometric identity
tracking. Phone microphone, physical pointing recognition and movement quality
still require a mounted-device acceptance check.

Video Demo routes movement intent through the conversation API, including
paraphrases such as **Could you face a little more to your right?** The API can
request left/right/up/down, yes/no head gestures, a left/right/up/down
demonstration, or existing visual actions. It selects from an allowlist; it
cannot send arbitrary raw motor rates or bypass calibration, sensor freshness,
angle limits or the final motor guard. Conflicting physical actions are rejected.

Explicit nod/shake/demonstration temporarily own both axes, return to their saved
pose, and leave the Follow face switch unchanged. Direction-only steps and photo
sequences restore their previous follow setting. Local one-shot clarification,
negative/cancel handling and a fast Stop remain available.

Demonstrations narrate four separate cues: **I can look left**, **I can look
right**, **I can look up**, **And I can look down**. Each outward movement waits
for Android's actual voice playback callback. Milo finishes that phrase and
reaches the target before returning to its saved pose, then starts the next
cue. A voice failure or missing/stale angle feedback cancels the demonstration.
The original 1.0.0 Desktop APK is preserved beside the update.

## Identity and actual runtime

Milo uses a curious, engaged expression when talking about itself, its creators,
its abilities and its technology. The actor introduction's creator credits are
also curious. Gentle story and bedtime endings retain their calm expressions.

Credits remain **Balmukund built me; Shradha designed my face; Vidhi discovered
the model that helps me see**. The persona knows its Motorola Edge 2024, Osmo
Mobile 2, phone screen/cameras/voice, movement and storytelling capabilities.

This APK uses **GPT-4.1 mini for conversation and vision**, Android ASR/TTS, and
on-phone face detection/rendering/motor control. It does **not** implement
verified phone-local Qwen conversation. The separate local browser demo uses
Qwen3.5-2B. The new persona therefore does not claim this phone APK is completely
offline except for camera analysis. Ordinary visual wording stays natural rather
than announcing photo captures.

## Validation

Build/check tasks:

```
:core:test
:app:testSimulatorDebugUnitTest
:app:testVideoDemoDebugUnitTest
:app:assembleVideoDemoDebug
:app:lintVideoDemoDebug
:app:assembleRobotDebug
:app:lintRobotDebug
```

Opt-in `VideoDemoLiveTest` additionally exercises the actual provider and a
synthetic non-person rabbit drawing. Enable `MILO_VIDEO_LIVE_TESTS=1` and select
that class explicitly; default tests skip provider calls. Unit tests use a fake
transport and never activate physical hardware. Filming-room ASR/TTS, mounted
clearance, gimbal response and full end-to-end phone behavior still require a
physical acceptance test.

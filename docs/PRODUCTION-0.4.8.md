# Milo 0.4.8 production

Scene memory retains up to three compact factual observation summaries for the
current conversation. Summaries include visible objects, location and readable
screen details, separate from spoken words and invented story events. Follow-up
questions use these notes with zero images and zero new motion/capture actions.
Unknown details stay unknown; a closer look can be offered and explicit user
confirmation authorizes it. Explicit look/scan/photo/new-subject requests retain
the existing new-observation route. New rear/table regions are not guessed from
unrelated memories. Ending/resetting the session clears the text-only memory.

Adaptive search attaches only the latest new image with earlier observation notes.
Look-around still analyses its three images together once. Production follow-ups
no longer resend the cached photo. Hidden factual notes are limited to120 words
and generated in the same vision response. Ordinary text responses still incur
text tokens, and savings depend on how many follow-ups occur. Vision output
budget permits the summary without lengthening spoken replies.

Version code33. Saved only following the latest installation preference.

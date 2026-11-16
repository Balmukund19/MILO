# Milo 0.4.9 production

Table, desk, tabletop object and drawing requests now use one fixed downward
look (70 degrees, clamped to the configured calibrated travel limit). Look down
uses that same route. There is no automatic left/right table search, no retry
from a missing object, and no scanning while describing the table. The head
returns to its previous position after the spoken answer and restores following.
Turn down remains a movement-only command. An explicitly held-up drawing still
uses the forward view.

The single-view response contract blocks model-requested extra bearings. A
format correction uses text from the first response without uploading the same
image again; repeated invalid actions produce a short honest fallback. A missing
object gets a brief answer asking the user to bring it into view, without a search.

Explicit look around retains its three left/right/front captures. Rear and other
directional requests retain their existing routes. Session scene memory and
text-only follow-ups remain enabled. Camera privacy filtering, calibrated motion
limits, voice and story behavior remain in place.

Version code 34. APK saved only; earlier Desktop versions preserved.

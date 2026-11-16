# Milo 0.4.5 production

Fixes the concerned talking mouth switching to the normal mouth renderer at
rounding 0.5 and the discrete closed/small/wide frame switches. A single contour
now blends the source frown-mouth design continuously with opening and rounding.
Rounded sounds remain inside the same mouth renderer. Width, baseline, upper
and lower edges and closing lip weight change continuously. Eyes and brows retain
the story emotion. Other expression mouths are unchanged.

Version code 30. Saved only; previous APKs preserved. Automated geometry checks
cover the old thresholds, closed lips and rounded vowels. Visual preview checks
cover the blend range; on-device aesthetic evaluation is still needed.

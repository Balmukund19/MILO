# Milo 0.4.2 production

Generated conversation and vision replies wait for an initiated local thinking
clip to finish before changing to the response and starting speech. Future
fillers are suppressed once the response is ready. No delay is added when no
clip has started. Playback errors release the waiting response. Stop, new
requests, call termination and app shutdown cancel pending replies immediately.

Previous production behavior is retained. Package com.balmukund.milo, version
code 27. The 0.4.1 APK remains available as the previous release.

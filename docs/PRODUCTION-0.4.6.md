# Milo 0.4.6 production

Milo reads the installed device manufacturer, model, Android version/API, SoC
manufacturer/model where exposed, hardware identifier, OS-reported RAM, app-data
volume capacity, current display pixel dimensions and available camera sensor
metadata. Facts are refreshed for each model request and supplied as authoritative
device context. Previous hardcoded phone specifications were removed. No extra
permissions or network hardware lookup are requested; unavailable fields remain
unknown. No serial, IMEI or advertising/account IDs are included.

OS-reported values are distinguished from marketed RAM/storage/camera specs.
Physical microphone counts and other unreported hardware must not be guessed.
Version code 31. Saved only following the latest installation preference.

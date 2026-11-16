"""Record the local story preview on the connected development phone (no microphone)."""
from pathlib import Path
import subprocess
import time

root=Path(__file__).resolve().parents[1]
adb=[str(root/'.tools/android-sdk/platform-tools/adb.exe'),'-s','ZD222V92CM']
out=root/'.tools/android-verification/prosody-038'
out.mkdir(parents=True,exist_ok=True)
# The Story test coordinates are read from the app's current UI hierarchy.
import xml.etree.ElementTree as ET
import re
ui=ET.parse(root/'.tools/android-verification/milo-face-menu.xml')
button=next(n for n in ui.iter('node') if n.get('text')=='Story test')
x1,y1,x2,y2=map(int,re.findall(r'\d+',button.get('bounds')))
video=subprocess.Popen(adb+['shell','screenrecord','--time-limit','28','/sdcard/milo-prosody-038.mp4'],stdout=subprocess.DEVNULL,stderr=subprocess.PIPE)
time.sleep(.5)
subprocess.run(adb+['shell','input','tap',str((x1+x2)//2),str((y1+y2)//2)],check=True)
for i in range(18):
    (out/f'frame-{i:02}.png').write_bytes(subprocess.check_output(adb+['exec-out','screencap','-p']))
    time.sleep(.7)
video.wait(timeout=35)
subprocess.run(adb+['pull','/sdcard/milo-prosody-038.mp4',str(out/'milo-prosody-038.mp4')],check=True)
pid=subprocess.check_output(adb+['shell','pidof','com.balmukund.milo'],text=True).strip()
logs=subprocess.check_output(adb+['logcat','-d','--pid='+pid,'-s','Milo:I','AndroidRuntime:E','*:S'],text=True,encoding='utf-8')
(out/'voice-log.txt').write_text(logs,encoding='utf-8')
print('\n'.join(logs.splitlines()[-30:]))
print(out)

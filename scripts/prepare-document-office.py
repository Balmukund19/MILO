"""Download and extract a document converter inside the project tool directory."""
from pathlib import Path
import urllib.request,re,subprocess,json
root=Path(__file__).resolve().parents[1]
base='https://download.documentfoundation.org/libreoffice/stable/'
html=urllib.request.urlopen(base,timeout=60).read().decode()
versions=sorted(set(re.findall(r'href="(\d+\.\d+\.\d+)/"',html)),key=lambda x:tuple(map(int,x.split('.'))),reverse=True)
for version in versions:
    try:
        folder=base+version+'/win/x86_64/'
        listing=urllib.request.urlopen(folder,timeout=60).read().decode()
        names=re.findall(r'href="(LibreOffice_[^"]+_Win_x86-64\.msi)"',listing)
        if names:break
    except Exception:continue
else:raise RuntimeError('No official Windows converter package found')
target=root/'.tools/document-office';target.mkdir(exist_ok=True)
msi=target/names[0]
if not msi.exists():
    print('Downloading official document converter',flush=True)
    urllib.request.urlretrieve(folder+names[0],msi)
print('Extracting converter into project tools',flush=True)
startup=subprocess.STARTUPINFO();startup.dwFlags|=subprocess.STARTF_USESHOWWINDOW;startup.wShowWindow=0
result=subprocess.run(['msiexec.exe','/a',str(msi),'/qn','TARGETDIR='+str(target/'runtime'),'/l*v',str(target/'extract.log')],startupinfo=startup,timeout=300)
paths=list((target/'runtime').rglob('soffice.exe'))
(target/'converter.json').write_text(json.dumps({'version':version,'path':str(paths[0]) if paths else '', 'exit_code':result.returncode}),encoding='utf-8')
print('Converter extraction:',result.returncode,'available:',bool(paths),flush=True)

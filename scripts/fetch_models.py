"""Build-time only. Fetch exact assets, verify hashes, package offline models."""
from pathlib import Path
import hashlib, json, shutil, subprocess, tarfile
from onnx_metadata import metadata

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'app/src/main/assets'

def sha(path):
    h=hashlib.sha256()
    with path.open('rb') as stream:
        for block in iter(lambda:stream.read(1024*1024),b''): h.update(block)
    return h.hexdigest()

def main():
    sources=json.loads((ROOT/'models/sources.lock.json').read_text())
    for name,source in sources.items():
        path=ROOT/source['path']; path.parent.mkdir(parents=True,exist_ok=True)
        if not path.exists():
            temporary=path.with_suffix(path.suffix+'.download')
            subprocess.run(['curl.exe','-L','--fail','--retry','2','-o',str(temporary),source['url']],check=True)
            if sha(temporary)!=source['sha256']: raise ValueError(f'Checksum mismatch: {name}')
            temporary.replace(path)
        if sha(path)!=source['sha256']: raise ValueError(f'Checksum mismatch: {name}; refusing to package')
        print(f'Verified {name}',flush=True)
        if 'archive_root' in source:
            stage=ROOT/'.tools/model-staging'
            source_dir=stage/source['archive_root']
            verified=source_dir/'.archive-verified'
            if not verified.exists() or verified.read_text()!=source['sha256']:
                stage.mkdir(parents=True,exist_ok=True)
                with tarfile.open(path) as archive: archive.extractall(stage,filter='data')
                verified.write_text(source['sha256'])
            destination=ASSETS/'models'/name
            for item in source_dir.rglob('*'):
                relative=item.relative_to(source_dir)
                if not item.is_file() or 'test_wavs' in relative.parts or item.name.startswith('.'): continue
                target=destination/relative; target.parent.mkdir(parents=True,exist_ok=True)
                shutil.copyfile(item,target)
        elif name=='qwen':
            target=ASSETS/'models/qwen/model.gguf'; target.parent.mkdir(parents=True,exist_ok=True)
            # Avoid recopying the 1.3 GB checked model on every development build.
            if not target.exists() or target.stat().st_size != path.stat().st_size or sha(target) != source['sha256']:
                shutil.copyfile(path,target)
    kokoro=ASSETS/'models/kokoro'
    info=metadata(kokoro/'model.int8.onnx')
    voices={k:int(v) for k,v in (entry.split('->') for entry in info['speaker2id'].split(','))}
    assert 'af_bella' in voices and 'am_michael' in voices
    (kokoro/'voices.json').write_text(json.dumps(voices,sort_keys=True,indent=2)+'\n')
    files=[{'path':str(p.relative_to(ASSETS/'models')).replace('\\','/'),'size':p.stat().st_size,'sha256':sha(p)}
           for p in sorted((ASSETS/'models').rglob('*')) if p.is_file()]
    (ASSETS/'model-manifest.json').write_text(json.dumps({'version':1,'files':files},indent=2)+'\n')
    print(f'Packaged {len(files)} verified model files. Voice IDs read from ONNX metadata.',flush=True)

if __name__=='__main__': main()

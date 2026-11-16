"""Exercise the running real model services with non-personal test data."""
import base64,json,time,urllib.request,wave,io,uuid
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
URL='http://127.0.0.1:8000'
status=json.load(urllib.request.urlopen(URL+'/api/status'))
assert all(status[k]=='ready' for k in ('llm','asr','tts')),status
key=str(uuid.uuid4())
def post(route,data):
    request=urllib.request.Request(URL+'/api/'+route,json.dumps({'session':key,**data}).encode(),{'Content-Type':'application/json','X-Milo-Token':status['token']})
    return json.load(urllib.request.urlopen(request,timeout=240))
report={'runtime':'Windows local CPU; not phone benchmarks','checks':[]}
for voice in ('af_bella','am_michael'):
    result=post('speak',{'voice':voice,'text':'Hello, I am Milo. Let us tell a story about a little dragon.'})
    with wave.open(io.BytesIO(base64.b64decode(result['audio'])),'rb') as audio:
        assert audio.getnframes()>2400 and audio.getframerate()==24000
    report['checks'].append({'test':voice,'passed':True,'metrics':result['metrics']})
    print(voice,'passed',result['metrics'],flush=True)
sample=ROOT/'.tools/model-staging/sherpa-onnx-moonshine-tiny-en-int8/test_wavs/0.wav'
result=post('transcribe',{'audio':base64.b64encode(sample.read_bytes()).decode()})
assert len(result['text'])>10,result
report['checks'].append({'test':'Moonshine reference WAV','passed':True,**result})
print('ASR',result,flush=True)
for prompt in ('My story hero is a blue dragon named Pip. He is afraid of cats. Start our story.', 'What is our dragon called, and what scares him?'):
    result=post('chat',{'text':prompt,'mode':'story','voice':'af_bella','speak':False})
    assert result['response']['schema_version']==1
    assert len(result['response']['speech'].split())<=50
    report['checks'].append({'test':'Qwen story turn','passed':True,**result})
    print('CHAT',result['response']['speech'],result['metrics'],flush=True)
(ROOT/'docs/browser-smoke-results.json').write_text(json.dumps(report,indent=2)+'\n')
print('All local model smoke tests passed.',flush=True)

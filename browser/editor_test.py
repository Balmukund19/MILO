"""Browser integration checks. Uses an isolated browser storage profile."""
import json
from pathlib import Path
from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[1]
with sync_playwright() as p:
    browser = p.chromium.launch(channel='msedge', headless=True, args=['--no-proxy-server'])
    page = browser.new_page(viewport={'width':1440,'height':950}, accept_downloads=True)
    errors=[]
    page.on('pageerror', lambda e: errors.append(str(e)))
    page.goto('http://127.0.0.1:8000/')
    page.wait_for_selector('#pan-number')
    def number(selector, value):
        page.locator(selector).fill(str(value))
        page.locator(selector).dispatch_event('change')
    page.locator('#clip-name').fill('Integration clip')
    number('#time-input',2)
    number('#pan-number',60)
    number('#tilt-number',30)
    number('#roll-number',20)
    number('#x-number',80)
    page.locator('[data-emotion=happy]').click()
    page.locator('#add-key').click()
    assert page.locator('.key').count()==2
    number('#time-input',1)
    assert float(page.locator('#pan-number').input_value())==30
    assert float(page.locator('#x-number').input_value())==0 # Placement does not animate
    assert page.locator('#pan-joint').evaluate('(e)=>e.style.transform')=='rotateY(30deg)'
    page.locator('#save-clip').click()
    page.reload()
    page.wait_for_selector('#pan-number')
    assert page.locator('#clip-name').input_value()=='Integration clip'
    assert page.locator('.key').count()==2
    page.locator('[aria-label="Key at 2 seconds"]').click()
    assert 'happy' in page.locator('#robot').get_attribute('class')
    number('#key-time',3)
    page.locator('#move-key').click()
    assert page.locator('[aria-label="Key at 3 seconds"]').count()==1
    number('#duration',90)
    assert page.locator('#duration').input_value()=='60'
    number('#duration',2)
    assert page.locator('#duration').input_value()=='60'
    number('#duration',4)
    number('#time-input',3.9)
    page.locator('#play-clip').click()
    page.wait_for_timeout(350)
    assert page.locator('#play-clip').inner_text()=='Play'
    assert float(page.locator('#time-input').input_value())==4
    page.locator('#stop-clip').click()
    assert float(page.locator('#time-input').input_value())==0
    page.locator('#loop').check()
    number('#time-input',3.9)
    page.locator('#play-clip').click()
    page.wait_for_timeout(350)
    page.locator('#play-clip').click()
    assert float(page.locator('#time-input').input_value())<1
    page.locator('#save-clip').click()
    with page.expect_download() as download:
        page.locator('#export-clips').click()
    payload=json.loads(Path(download.value.path()).read_text())
    assert payload['clips'][0]['name']=='Integration clip'
    page.locator('#import-file').set_input_files({'name':'roundtrip.json','mimeType':'application/json','buffer':json.dumps(payload).encode()})
    page.wait_for_function("document.querySelectorAll('.clip-row').length===2")
    page.locator('#import-file').set_input_files({'name':'invalid.json','mimeType':'application/json','buffer':b'{"version":1,"clips":[{"name":"bad","duration":999}]}'})
    page.wait_for_function("document.querySelector('#editor-status').textContent.startsWith('Import failed')")
    assert page.locator('.clip-row').count()==2
    page.locator('#front-view').click()
    screen=page.locator('#screen').bounding_box()
    page.mouse.move(screen['x']+screen['width']/2,screen['y']+screen['height']/2)
    page.mouse.down()
    page.mouse.move(screen['x']+screen['width']/2+30,screen['y']+screen['height']/2-20,steps=5)
    page.mouse.up()
    assert float(page.locator('#x-number').input_value())!=0
    page.locator('#add-key').click()
    page.locator('#save-clip').click()
    page.locator('#perspective-view').click()
    page.screenshot(path=str(ROOT/'.tools/browser-logs/editor-tested.png'))
    page.set_viewport_size({'width':390,'height':844})
    assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
    page.screenshot(path=str(ROOT/'.tools/browser-logs/editor-mobile.png'),full_page=True)
    assert not errors,errors
    print('PASS: interpolation, joints, expressions, persistence, key retiming, duration bounds, playback, loop, export/import, invalid import, drag, responsive layout, JS errors')
    browser.close()

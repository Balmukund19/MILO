"""Update Word indexes and export the complete handbook to DOC/DOCX/PDF."""
from pathlib import Path
import sys,time,subprocess,json
import uno
from com.sun.star.beans import PropertyValue
ROOT=Path(__file__).resolve().parents[1];OUT=ROOT/'docs/Milo-Handbook'
info=json.loads((ROOT/'.tools/document-office/converter.json').read_text())
def prop(name,value):p=PropertyValue();p.Name=name;p.Value=value;return p
startup=subprocess.STARTUPINFO();startup.dwFlags|=subprocess.STARTF_USESHOWWINDOW;startup.wShowWindow=0
profile=uno.systemPathToFileUrl(str(ROOT/'.tools/document-office/export-profile'))
process=subprocess.Popen([info['path'],'--headless','--norestore','--nodefault','--nofirststartwizard','-env:UserInstallation='+profile,'--accept=socket,host=127.0.0.1,port=2014;urp;StarOffice.ComponentContext'],startupinfo=startup)
local=uno.getComponentContext();resolver=local.ServiceManager.createInstanceWithContext('com.sun.star.bridge.UnoUrlResolver',local)
for attempt in range(120):
    try:ctx=resolver.resolve('uno:socket,host=127.0.0.1,port=2014;urp;StarOffice.ComponentContext');break
    except Exception:time.sleep(.5)
else:process.terminate();raise RuntimeError('Document converter did not start')
desktop=ctx.ServiceManager.createInstanceWithContext('com.sun.star.frame.Desktop',ctx)
base=OUT/'Milo-Complete-Handbook-2026-10-14'
doc=None
try:
    print('Loading complete handbook',flush=True)
    doc=desktop.loadComponentFromURL(uno.systemPathToFileUrl(str(base.with_suffix('.docx'))),'_blank',0,(prop('Hidden',True),prop('UpdateDocMode',3)))
    if doc is None:raise RuntimeError('Unable to open handbook')
    search=doc.createSearchDescriptor();search.SearchString='MILO_CONTENTS_INDEX'
    location=doc.findFirst(search)
    if location is not None:
        location.setString('')
        content_index=doc.createInstance('com.sun.star.text.ContentIndex')
        content_index.CreateFromOutline=True;content_index.Level=2;content_index.Title=''
        doc.Text.insertTextContent(location,content_index,False)
    doc.getTextFields().refresh()
    indexes=doc.getDocumentIndexes()
    print('Updating contents indexes:',indexes.getCount(),flush=True)
    for i in range(indexes.getCount()):indexes.getByIndex(i).update()
    doc.calculateAll() if hasattr(doc,'calculateAll') else None
    for ext,filter_name in [('.docx','Office Open XML Text'),('.doc','MS Word 97'),('.pdf','writer_pdf_Export')]:
        print('Exporting',ext,flush=True)
        doc.storeToURL(uno.systemPathToFileUrl(str(base.with_suffix(ext))),(prop('FilterName',filter_name),prop('Overwrite',True)))
    print('Export complete',flush=True)
finally:
    if doc is not None:doc.close(True)
    desktop.terminate()
    try:process.wait(timeout=15)
    except subprocess.TimeoutExpired:process.terminate()

"""Validate the final standalone Word documents and illustrated PDF."""
from pathlib import Path
import re,json,zipfile,hashlib,xml.etree.ElementTree as ET
import pymupdf
ROOT=Path(__file__).resolve().parents[1];OUT=ROOT/'docs/Milo-Handbook';base=OUT/'Milo-Complete-Handbook-2026-10-14'
pdf=pymupdf.open(base.with_suffix('.pdf'))
text='\n'.join(page.get_text() for page in pdf)
excluded=re.compile(r'(?i)\b(?:codex|agents?|agentic|vibe[ -]?coding|copilot|claude[ -]?code)\b')
assert not excluded.search(text),'Excluded reference found in PDF'
assert 'MILO_CONTENTS_INDEX' not in text,'Unpopulated contents marker'
assert len(pdf[1].get_text())>1000,'Contents not populated'
assert len(pdf.get_toc())>100,'Missing navigation bookmarks'
assert base.with_suffix('.doc').read_bytes()[:8]==bytes.fromhex('d0cf11e0a1b11ae1'),'DOC is not a binary Word file'
with zipfile.ZipFile(base.with_suffix('.docx')) as z:
    all_xml='\n'.join(z.read(n).decode('utf-8') for n in z.namelist() if n.endswith('.xml'))
    assert not excluded.search(all_xml),'Excluded reference found in Word package'
    assert not re.search(r'sk-[A-Za-z0-9_-]{12,}',all_xml),'Credential pattern found'
    assert 'MILO_CONTENTS_INDEX' not in all_xml,'Unpopulated Word contents marker'
    embedded_images=[n for n in z.namelist() if n.startswith('word/media/')]
    doc_xml=ET.fromstring(z.read('word/document.xml'));ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main'}
    word_text=' '.join(n.text or '' for n in doc_xml.findall('.//w:t',ns))
    assert '0.3.22-follow-restore' in word_text
    assert 'gpt-4.1-mini' in word_text and 'Qwen3.5-2B' in word_text
    assert len(embedded_images)>=20,'Insufficient embedded illustrations'
private=ROOT/'local.properties'
if private.exists():
    for line in private.read_text(encoding='utf-8-sig').splitlines():
        if '=' in line and re.search('(?i)key|secret|password|token',line.split('=',1)[0]):
            value=line.split('=',1)[1].strip()
            if len(value)>10:assert value not in all_xml and value not in text,'Configured secret found'
sparse=[i+1 for i,page in enumerate(pdf) if len(page.get_text().split())<30 and not page.get_images()]
assert not sparse,'Unexpected nearly empty pages: '+str(sparse)
report=json.loads((OUT/'document-validation.json').read_text())
report.update({'pdf_pages':len(pdf),'pdf_navigation_bookmarks':len(pdf.get_toc()),'exported_word_words':len(word_text.split()),'embedded_image_files':len(embedded_images),'contents_populated':True,'binary_doc_verified':True,'excluded_reference_scan':'passed','configured_secret_scan':'passed','nearly_empty_pages':sparse,'formats':{ext:{'bytes':base.with_suffix(ext).stat().st_size,'sha256':hashlib.sha256(base.with_suffix(ext).read_bytes()).hexdigest()} for ext in ['.doc','.docx','.pdf']}})
(OUT/'document-validation.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
print(json.dumps({k:report[k] for k in ['pdf_pages','exported_word_words','modules','indexed_named_declarations','figures','embedded_image_files','pdf_navigation_bookmarks','contents_populated','binary_doc_verified','excluded_reference_scan','configured_secret_scan']},indent=2))
# A compact final visual-review sheet is retained separately from the deliverable.
from PIL import Image,ImageOps,ImageDraw
ids=[0,1,12,17,25,33,40,50,70,100,150,len(pdf)-1]
sheet=Image.new('RGB',(1500,2720),'#DDD');draw=ImageDraw.Draw(sheet)
for i,page in enumerate(ids):
    pix=pdf[page].get_pixmap(matrix=pymupdf.Matrix(1,1),alpha=False)
    image=Image.frombytes('RGB',(pix.width,pix.height),pix.samples)
    sheet.paste(ImageOps.contain(image,(490,640)),((i%3)*500,(i//3)*680))
    draw.text(((i%3)*500+10,(i//3)*680+650),'Page '+str(page+1),fill='black')
sheet.save(OUT/'page-review-final.png')

s=open('web/index.html',encoding='utf-8').read()
def r(a,b):
    global s
    assert s.count(a)==1,(a,s.count(a)); s=s.replace(a,b)
r('<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Barlow:wght@400;500;600;700&display=swap">',
 "<script>document.documentElement.dataset.theme=location.hash==='#dark'?'dark':'light'</script>\n<style>"+''.join("@font-face{font-family:Barlow;font-weight:%d;src:url(fonts/barlow-latin-%d-normal.woff2)}"%(w,w) for w in(400,500,600,700))+"</style>")
r("font:17px/1.5 Barlow","-webkit-tap-highlight-color:transparent;font:17px/1.5 Barlow")
import sys,json;sys.path.insert(0,'tools')
from rezepte import lade
r('@@REZEPTE@@',json.dumps(lade(),ensure_ascii=False).replace('<','\\u003c'))
r('@@ALLTAG@@',open('data/alltag.txt',encoding='utf-8').read())
r('@@BLS@@',open('data/bls.txt',encoding='utf-8').read())
open('app/index.html','w',encoding='utf-8').write(s)
import re,json,hashlib,shutil
g=lambda n:int(re.search('name="%s" content="(\\d+)"'%n,s).group(1))
json.dump({"version":g('ww-version'),"native":g('ww-native'),"sha256":hashlib.sha256(s.encode()).hexdigest()},open('app/version.json','w'))
shutil.copy('app/index.html','assets/index.html')
shutil.copy('app/version.json','assets/version.json')

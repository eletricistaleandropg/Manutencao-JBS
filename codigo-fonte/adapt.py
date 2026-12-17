from pathlib import Path
s=Path('index.original.html').read_text()
s=s.replace('<link rel="manifest" href="manifest.webmanifest">','')
start='<script>'
assert s.count(start)==1
adapter="""
const appStorage = {
  getItem(key) {return window.AndroidApp ? AndroidApp.getPreference(key) : localStorage.getItem(key)},
  setItem(key,value) {
    if(window.AndroidApp){if(!AndroidApp.setPreference(key,value))throw new Error('Falha ao salvar')}
    else localStorage.setItem(key,value)
  }
};
// Fallback for updated Android WebViews which lack structuredClone.
if(!window.structuredClone)window.structuredClone=value=>JSON.parse(JSON.stringify(value));
"""
# replace only original accesses, then add fallback / bridge.
s=s.replace('localStorage.getItem(', 'appStorage.getItem(').replace('localStorage.setItem(', 'appStorage.setItem(')
s=s.replace(start,start+adapter)
s=s.replace("localStorage", "localStorage") # explicit fallback in browser-only tests
s=s.replace("$('print').onclick=()=>window.print();","$('print').onclick=()=>window.AndroidApp?AndroidApp.print():window.print();")
s=s.replace("if(meta)meta.content=light?'#f2f7fb':'#183153';}","if(meta)meta.content=light?'#f2f7fb':'#183153';if(window.AndroidApp)AndroidApp.appearance(light);}")
old="if(location.protocol==='file:'){"
new="""if(window.AndroidApp){
    updateMessage('Verificando atualizações…');
    updateButton.disabled=true;
    window.AndroidApp.checkUpdates();
    return;
  }
  if(location.protocol==='file:'){"""
assert old in s
s=s.replace(old,new,1)
s=s.replace("function updateMessage(message){if(updateStatus)updateStatus.textContent=message;}","""function updateMessage(message){if(updateStatus)updateStatus.textContent=message;}
window.onAndroidUpdateResult=(message,hasUpdate)=>{
  updateMessage(message);
  updateButton.disabled=false;
  if(hasUpdate){
    const download=document.createElement('button');
    download.className='secondary';
    download.type='button';
    download.textContent='Baixar atualização';
    download.style.marginTop='8px';
    download.onclick=()=>AndroidApp.openUpdate();
    updateStatus.append(document.createElement('br'),download);
  }
};""")
# display explicit feedback on native storage errors; avoid claiming success
key="appStorage.setItem(KEY,JSON.stringify(config));"
assert s.count(key)==2
s=s.replace(key,"try{"+key+"}catch(e){alert('Não foi possível salvar as configurações. Tente novamente.');return;}")
# Ensure reset actually uses native storage and no external service worker on installation.
s=s.replace("if('serviceWorker'in navigator&&location.protocol.startsWith('http'))", "if(!window.AndroidApp&&'serviceWorker'in navigator&&location.protocol.startsWith('http'))")
s=s.replace("if('serviceWorker' in navigator && location.protocol==='https:')", "if(!window.AndroidApp&&'serviceWorker' in navigator && location.protocol==='https:')")
Path('appsrc/assets/index.html').write_text(s)
# Apply 2.0.1 calendar name fitting and APK share bridge after adapting the original PWA.
import subprocess,sys
subprocess.run([sys.executable,'apply_patch201.py'],check=True)
# Keep APK text scale at the original CSS percentages.
subprocess.run([sys.executable,'apply_patch202.py'],check=True)

# APK 2.1: persist calendar filter; check APK updates at startup.
subprocess.run([sys.executable,"apply_patch21.py"],check=True)

from pathlib import Path
p=Path('appsrc/assets/index.html')
s=p.read_text()
def replace(old,new,count=1):
    global s
    assert s.count(old)==count, (old[:80],s.count(old))
    s=s.replace(old,new)
replace("const APP_VERSION='2.0.2';","const APP_VERSION='2.1';")
replace("Versão 2.0.2</div>","Versão 2.1</div>")
replace("let calendarTeam=config.mine;", """const CALENDAR_TEAM_KEY='escala-jbs-calendar-team-v1';
const validCalendarTeam=value=>['all','0','1','2','3'].includes(value);
let calendarTeam=configured&&validCalendarTeam(config.mine)?config.mine:'all';
try{const last=appStorage.getItem(CALENDAR_TEAM_KEY);if(configured&&validCalendarTeam(last))calendarTeam=last}catch(e){}
function persistCalendarTeam(){try{appStorage.setItem(CALENDAR_TEAM_KEY,calendarTeam)}catch(e){alert('Não foi possível salvar a seleção do calendário. Tente novamente.')}}
""")
replace("$('filter').onchange=e=>{calendarTeam=e.target.value;render()};","$('filter').onchange=e=>{calendarTeam=e.target.value;persistCalendarTeam();render()};")
replace("appStorage.setItem(KEY,JSON.stringify(config));}catch(e){alert('Não foi possível salvar as configurações. Tente novamente.');return;}","appStorage.setItem(KEY,JSON.stringify(config));}catch(e){alert('Não foi possível salvar as configurações. Tente novamente.');return;}persistCalendarTeam();",2)
replace("window.onAndroidUpdateResult=(message,hasUpdate)=>{\n  updateMessage(message);","window.onAndroidUpdateResult=(message,hasUpdate,automatic)=>{\n  if(automatic&&!hasUpdate)return;\n  updateMessage(message);")
replace("window.AndroidApp.checkUpdates();","window.AndroidApp.checkUpdates(false);")
replace("setTimeout(()=>{splash.classList.add('dismissed');setTimeout(()=>splash.remove(),550)},4000);","setTimeout(()=>{splash.classList.add('dismissed');setTimeout(()=>{splash.remove();if(window.AndroidApp)AndroidApp.checkUpdates(true)},550)},4000);")
p.write_text(s)

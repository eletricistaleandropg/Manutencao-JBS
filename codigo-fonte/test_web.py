from pathlib import Path
from datetime import date,timedelta
from playwright.sync_api import sync_playwright
import json, re
root=Path.cwd()
URL=(root/'appsrc/assets/index.html').as_uri()
ORIG=(root/'index.original.html').as_uri()
results=[]
def check(condition,message):
    if not condition: raise AssertionError(message)
    results.append(message)
    print('OK:',message,flush=True)
def mock(state=None):
    return """
    (()=>{const native=STATE;
    window.nativeStore=native;window.calls=[]; window.mockUpdate={message:'Você está usando a última versão.',hasUpdate:false};
    window.AndroidApp={
      getPreference:key=>native[key]??null,
      setPreference:(key,value)=>{native[key]=value;return true},
      print:()=>calls.push(['print']),
      appearance:light=>calls.push(['appearance',light]),
      checkUpdates:automatic=>{calls.push(['update',automatic]);window.onAndroidUpdateResult(mockUpdate.message,mockUpdate.hasUpdate,automatic)},
      openUpdate:()=>calls.push(['download'])
    };
    window.AndroidShare={shareApk:()=>calls.push(['shareApk'])};
    })();
    """.replace('STATE',json.dumps(state or {}))
def openapp(browser,initial=None,theme='dark',offline=True,wait_splash=True):
    ctx=browser.new_context(viewport={'width':390,'height':844},is_mobile=True,has_touch=True,device_scale_factor=1,color_scheme=theme,locale='pt-BR',timezone_id='America/Sao_Paulo',offline=offline)
    ctx.add_init_script(mock(initial))
    page=ctx.new_page()
    page.errors=[]
    page.on('pageerror',lambda e:page.errors.append(str(e)))
    page.goto(URL,wait_until='load')
    if wait_splash:page.wait_for_selector('#splashJBS',state='detached',timeout=8000)
    return ctx,page
def show_settings(p):
    if p.locator('#settings').evaluate("(e)=>e.classList.contains('hidden')"):
        p.locator('#toggle').click()
def hide_settings(p):
    if not p.locator('#settings').evaluate("(e)=>e.classList.contains('hidden')"):
        p.locator('#toggle').click()
def configure(p,mode,mine,start,entry='18:00',name=None,color=None):
    show_settings(p)
    p.locator('#mode').select_option(mode)
    p.locator('#mine').select_option(mine)
    p.locator('#start').fill(start)
    p.locator('#entry').fill(entry)
    if name is not None:p.locator('#name'+mine).fill(name)
    if color is not None:p.locator('#color'+mine).fill(color)
    p.locator('#save').click()
    assert p.locator('#saveNotice').inner_text().startswith('Configurações salvas')
    hide_settings(p)
def jump(p,year,month):
    p.locator('#month').click()
    p.locator('#jumpYear').fill(str(year))
    p.locator('#jumpMonth').select_option(str(month-1))
    p.locator('#jumpGo').click()
def working(p,d,mine):
    return p.evaluate("([s,mine])=>teams(parse(s)).includes(Number(mine))",[str(d),mine])
with sync_playwright() as pw:
    browser=pw.chromium.launch(headless=True,executable_path=str(root/'sdk/chrome-headless-shell-linux64/chrome-headless-shell'),args=['--no-sandbox','--disable-dev-shm-usage'])
    ctx,p=openapp(browser)
    check(p.locator('#modeTitle').inner_text()=='12h alternada' and p.locator('#filter').is_disabled() and p.locator('#days .shift').all_text_contents()==['']*p.locator('#days .shift').count(),'Primeira abertura offline: escala alternada e calendário sem equipes')
    check(p.evaluate("calls.some(x=>x[0]==='update'&&x[1]===true)"),'Verificação automática iniciada após a abertura')
    check(p.locator('#updateStatus').inner_text()=='','Verificação automática sem atualização não altera a interface')
    check(p.locator('#appearance').input_value()=='auto'  and 'theme-dark' in p.locator('body').get_attribute('class'),'Tema automático escuro')
    # Verify exact 14-day expectations independently for all four teams, 84 days each.
    ref=date(2027,1,2)
    for i,label in enumerate(['N1','D1','N2','D2']):
        configure(p,'alternada',str(i),str(ref),entry='18:00' if i%2==0 else '06:00')
        check(p.locator('#filter').input_value()==str(i) and p.locator('#filter option:checked').inner_text()==label,'Seleção e rótulo '+label)
        check(all(working(p,ref+timedelta(days=k),str(i))==(k%14 in {0,1,3,5,6,9,11}) for k in range(-42,42)),'Ciclo de 84 dias '+label+' (inclusive antes da referência)')
    configure(p,'alternada','2',str(ref),'18:00','N2 - Leandro','#ffbb55')
    jump(p,2027,1)
    p.locator('#days button.day').nth(1).click()
    check('18:00 às 06:00 (dia seguinte)' in p.locator('#detail').inner_text(),'Horário noturno: 18:00–06:00 dia seguinte')
    p.locator('#days button.day').nth(3).click()
    check('Folga' in p.locator('#detail').inner_text(),'Consulta de folga')
    p.locator('#filter').select_option('all')
    check(p.locator('#days button.day').nth(1).locator('.shift').all_text_contents()==['D2','N2 - Leandro'],'Todas equipes: D2/N2 e nome personalizado')
    p.locator('#filter').select_option('2')
    check(p.locator('#days button.day').nth(1).locator('.shift').evaluate("(e)=>getComputedStyle(e).backgroundColor")=='rgb(255, 187, 85)','Cor personalizada no calendário')
    show_settings(p)
    p.locator('#appearance').select_option('light')
    check('theme-light' in p.locator('body').get_attribute('class'),'Tema manual claro')
    p.locator('#appearance').select_option('dark')
    check('theme-dark' in p.locator('body').get_attribute('class'),'Tema manual escuro')
    p.locator('#checkUpdates').click()
    check('última versão' in p.locator('#updateStatus').inner_text() and not p.locator('#checkUpdates').is_disabled(),'Botão de atualização: callback simulado e desbloqueio')
    check(p.evaluate("calls.some(x=>x[0]==='update'&&x[1]===false)"),'Botão solicita verificação manual')
    for message in ['Nenhuma atualização APK publicada. Versão instalada: 2.1.','Não foi possível conectar ao servidor de atualizações.','O servidor de atualizações está limitando as consultas.']:
        p.evaluate("message=>mockUpdate={message,hasUpdate:false}",message)
        p.locator('#checkUpdates').click()
        check(p.locator('#updateStatus').inner_text()==message and not p.locator('#checkUpdates').is_disabled(),'Resultado manual: '+message)
    p.evaluate("mockUpdate={message:'Nova versão APK disponível (2.2).',hasUpdate:true}")
    p.locator('#checkUpdates').click()
    check(p.locator('#updateStatus button').inner_text()=='Baixar atualização','Botão de download somente quando existe APK mais recente')
    p.locator('#updateStatus button').click()
    check(p.evaluate("calls.some(x=>x[0]==='download')"),'Download chama ponte nativa')
    p.evaluate("window.onAndroidUpdateResult('Versão 2.2 disponível',true,true)")
    check(p.locator('#updateStatus button').count()==1,'Atualização automática disponível deixa botão no painel')
    p.evaluate("mockUpdate={message:'Você está usando a última versão.',hasUpdate:false}")
    p.locator('#checkUpdates').click()
    check(p.locator('#updateStatus button').count()==0,'Resultado sem atualização remove botão antigo')
    # Verify invalid reference validation retains saved settings.
    p.locator('#start').fill('2027-01-03')
    dialogs=[]
    p.on('dialog',lambda d:(dialogs.append(d.message),d.accept()))
    p.locator('#save').click()
    check(any('sábado' in x for x in dialogs),'Validação de referência não sábado')
    p.locator('#start').fill(str(ref))
    hide_settings(p)
    p.locator('#share').click()
    check(p.evaluate("calls.some(x=>x[0]==='shareApk')"),'Compartilhamento: comando de envio do APK chamado pela interface')
    p.locator('#print').click()
    check(p.evaluate("calls.some(x=>x[0]==='print')"),'Impressão: chamada à ponte Android')
    # Render PDF of original print CSS in Chromium.
    p.pdf(path='build/calendario_teste.pdf',format='A4',print_background=True)
    check(Path('build/calendario_teste.pdf').stat().st_size>1000,'PDF de calendário renderizado no Chromium')
    state=p.evaluate('nativeStore')
    check(json.loads(state['escala2x2-exemplo2-v1'])['altNames'][2]=='N2 - Leandro','Configuração enviada à persistência nativa')
    # New browser context no localStorage/history, simulated native pref storage only.
    ctx.close()
    ctx,p=openapp(browser,state,theme='light')
    check(p.locator('#filter').input_value()=='2' and p.locator('#filter option:checked').inner_text()=='N2 - Leandro' and 'theme-dark' in p.locator('body').get_attribute('class'),'Nova sessão sem histórico restaura equipe, nome e tema através da ponte')
    check(p.evaluate("config.entry==='18:00'&&config.colors[2]==='#ffbb55'&&personalAltStart(config.altStart,config.mine)==='2027-01-02'"),'Horário, cor e referência restaurados')
    # Migration from 2.0.2 and every last-used filter; native settings remain unchanged.
    filter_key='escala-jbs-calendar-team-v1'
    migration=dict(state);migration.pop(filter_key,None)
    mc,mp=openapp(browser,migration,wait_splash=False)
    check(mp.locator('#filter').input_value()=='2','Migração 2.0.2 sem chave nova mantém equipe configurada')
    mc.close()
    for choice,label in [('all','Todas'),('3','D2'),('2','N2 - Leandro'),('0','N1'),('1','D1')]:
        p.locator('#filter').select_option(choice)
        saved=p.evaluate('nativeStore')
        check(saved[filter_key]==choice and saved['escala2x2-exemplo2-v1']==state['escala2x2-exemplo2-v1'],'Filtro '+choice+' gravado sem alterar a configuração')
        nc,np=openapp(browser,saved,wait_splash=False)
        check(np.locator('#filter').input_value()==choice and label.lower() in np.locator('#filter option:checked').inner_text().lower(),'Reabertura mantém filtro '+label)
        nc.close()
    corrupted=dict(state);corrupted[filter_key]='invalido'
    nc,np=openapp(browser,corrupted,wait_splash=False)
    check(np.locator('#filter').input_value()=='2','Filtro inválido retorna à equipe configurada')
    nc.close()
    p.locator('#filter').select_option('2')
    # Calendar search, years leap/nonleap, month navigation, today.
    jump(p,2028,2)
    check(p.locator('#days button.day').count()==29,'Busca mês/ano: fevereiro bissexto')
    p.locator('#next').click()
    check(p.locator('#days button.day').count()==31 and 'março' in p.locator('#month').inner_text().lower(),'Próximo mês')
    p.locator('#prev').click()
    check(p.locator('#days button.day').count()==29,'Mês anterior')
    p.locator('#today').click()
    check(p.locator('#days button.today.selected').count()==1,'Botão Hoje')
    for mode in ['2x2','12x36']:
        for i in range(4):
            configure(p,mode,str(i),'2027-01-02','17:00')
            expected=lambda k: ((k%(4 if mode=='2x2' else 2))<(2 if mode=='2x2' else 1)) == (i<2)
            check(all(working(p,ref+timedelta(days=k),str(i))==expected(k) for k in range(-14,14)),f'Ciclo {mode} equipe {i+1}, 28 dias')
    show_settings(p)
    check(p.locator('#exit').input_value()=='05:00','Saída calculada automaticamente 17:00–05:00')
    p.locator('#reset').click()
    p.locator('#resetCancel').click()
    check(p.locator('#mode').input_value()=='12x36','Cancelamento de restauração preserva configuração')
    show_settings(p)
    p.locator('#reset').click()
    p.locator('#resetConfirm').click()
    check(p.locator('#mode').input_value()=='alternada' and p.locator('#filter').is_disabled(),'Restauração retorna ao padrão aprovado')
    check(p.evaluate("nativeStore['escala-jbs-calendar-team-v1']==='all'"),'Restaurar padrão redefine filtro persistido')
    hide_settings(p)
    check(not p.errors,'Sem erros JavaScript em todos os fluxos')
    # Compare visible layouts exactly with original for fresh configuration.
    ctx2=browser.new_context(viewport={'width':390,'height':844},is_mobile=True,has_touch=True,device_scale_factor=1,color_scheme='dark',locale='pt-BR',timezone_id='America/Sao_Paulo',offline=True)
    q=ctx2.new_page()
    q.goto(ORIG)
    q.wait_for_selector('#splashJBS',state='detached',timeout=8000)
    q.screenshot(path='build/pwa_original.png')
    p.screenshot(path='build/apk_web.png')
    # Fresh APK context for equivalent state, compare pixel output.
    ctx3,r=openapp(browser)
    r.screenshot(path='build/apk_fresh.png')
    from PIL import Image,ImageChops
    a=Image.open('build/pwa_original.png').convert('RGB');b=Image.open('build/apk_fresh.png').convert('RGB')
    check(ImageChops.difference(a,b).getbbox() is None,'Comparação de pixels PWA 2.0 x tela APK, abertura (390×844): idêntica')
    # Verify every line of the personal name fits within its badge.
    def visible_names(page,label):
        return page.evaluate("""label=>[...document.querySelectorAll('#days .shift')].filter(el=>el.textContent===label).every(el=>{
          const range=document.createRange();range.selectNodeContents(el);
          const bounds=el.getBoundingClientRect();
          return [...range.getClientRects()].every(rect=>rect.left>=bounds.left-.5&&rect.right<=bounds.right+.5&&rect.top>=bounds.top-.5&&rect.bottom<=bounds.bottom+.5);
        })&&[...document.querySelectorAll('#days .shift')].some(el=>el.textContent===label)""",label)
    for width in [320,360,390,412,480]:
        r.set_viewport_size({'width':width,'height':844})
        r.wait_for_timeout(100)
        for label in ['Leandro','Ricardo Piacentini','LeandroPachecoGonçalves']:
            configure(r,'alternada','2','2027-01-02','18:00',label)
            jump(r,2027,1)
            check(visible_names(r,label),f'Nome integral "{label}" em {width}px (equipe individual)')
            r.locator('#filter').select_option('all')
            check(visible_names(r,label),f'Nome integral "{label}" em {width}px (todas as equipes)')
        configure(r,'alternada','2','2027-01-02','18:00','N2')
        jump(r,2027,1)
        check(r.evaluate("Array.from(document.querySelectorAll('#days .shift')).filter(e=>e.textContent==='N2').every(e=>!e.classList.contains('name-fit'))"),f'Rótulo N2 não alterado em {width}px')
    r.set_viewport_size({'width':360,'height':844})
    configure(r,'alternada','2','2027-01-02','18:00','Leandro')
    jump(r,2027,1)
    r.screenshot(path='build/calendario_leandro_360.png')
    # Test dynamic resizing of an already configured calendar.
    r.set_viewport_size({'width':320,'height':844});r.wait_for_timeout(150)
    check(visible_names(r,'Leandro'),'Redimensionamento de 360 para 320 px mantém o nome inteiro')
    browser.close()
Path('build/web_tests.json').write_text(json.dumps(results,ensure_ascii=False,indent=2))
print(f'{len(results)} verificações aprovadas.')

(function(){
 'use strict';
 if(window.AndroidApp)return;
 const keys=['escala2x2-exemplo2-v1','escala-jbs-aparencia-v1','escala-jbs-calendar-team-v1','escala-jbs-agenda-v1','escala-jbs-ponto-v1'];
 const byId=id=>document.getElementById(id);
 const notice=s=>{byId('backupMessage').textContent=s;showSaveNotice(s);};
 const makeBackup=()=>{window.flushEscalaSettings?.();return {
  format:'escala-jbs-backup',version:1,createdAt:Date.now(),
  values:Object.fromEntries(keys.map(k=>[k,localStorage.getItem(k)]))
 };};
 function downloadBackup(){
  try{
   const body=JSON.stringify(makeBackup());
   if(!window.validateEscalaBackup(body)){notice('Confira as configurações antes de exportar.');return;}
   const url=URL.createObjectURL(new Blob([body],{type:'application/json'}));
   const a=document.createElement('a');a.href=url;a.download='Escala JBS Backup '+new Date().toISOString().slice(0,10)+'.json';document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),30000);
   try{localStorage.setItem('escala-jbs-web-backup-start',String(Date.now()));}catch{}
   window.onEscalaBackupSaved?.();notice('Exportação iniciada. Guarde o arquivo em local privado.');
  }catch{notice('Não foi possível exportar o backup.');}
 }
 function restoreBackup(){
  const input=document.createElement('input');input.type='file';input.accept='.json,application/json';
  input.onchange=async()=>{
   const file=input.files?.[0];if(!file)return;
   try{
    if(file.size>2097152)throw Error('Tamanho inválido');
    const raw=await file.text();if(!window.validateEscalaBackup(raw))throw Error('Formato inválido');
    const vals=JSON.parse(raw).values;
    if(keys.some(k=>vals[k]!==null&&vals[k].length>(k==='escala-jbs-ponto-v1'?524288:65536)))throw Error('Dados grandes demais');
    const dialog=document.createElement('div');dialog.id='webRestoreDialog';dialog.style.cssText='position:fixed;inset:0;z-index:100000;display:grid;place-items:center;background:#0009;padding:16px';
    const card=document.createElement('div');card.className='panel';card.style.maxWidth='400px';
    const title=document.createElement('h3');title.textContent='Restaurar backup?';
    const msg=document.createElement('p');msg.textContent='Os dados atuais serão substituídos pelo arquivo escolhido. Exporte uma cópia antes.';
    const cancel=document.createElement('button');cancel.className='secondary';cancel.textContent='Cancelar';cancel.onclick=()=>dialog.remove();
    const ok=document.createElement('button');ok.textContent='Restaurar';ok.style.marginLeft='8px';
    ok.onclick=()=>{
     const previous=Object.fromEntries(keys.map(k=>[k,localStorage.getItem(k)]));
     try{for(const k of keys){if(vals[k]===null)localStorage.removeItem(k);else localStorage.setItem(k,vals[k]);}}
     catch(e){try{for(const k of keys){if(previous[k]===null)localStorage.removeItem(k);else localStorage.setItem(k,previous[k]);}}catch{}dialog.remove();notice('Falha ao restaurar. Confira o espaço disponível.');return;}
     dialog.remove();location.reload();
    };
    card.append(title,msg,cancel,ok);dialog.append(card);document.body.append(dialog);cancel.focus();
   }catch{notice('Não foi possível restaurar: arquivo de backup inválido.');}
  };input.click();
 }
 byId('pontoBackup').onclick=downloadBackup;byId('pontoRestore').onclick=restoreBackup;
 byId('print').onclick=()=>{
  try{const w=window.open('','_blank');if(!w){showSaveNotice('Permita abrir a página de impressão.');return;}
   w.document.open();w.document.write(window.createEscalaPrintHtml());w.document.close();
   setTimeout(()=>{try{w.focus();w.print();}catch{}},300);
  }catch{showSaveNotice('Não foi possível abrir a impressão.');}
 };
 if('serviceWorker' in navigator&&location.protocol==='https:'){
  let last=0;
  async function check(){
   if(!navigator.onLine||Date.now()-last<15*60*1000)return;
   last=Date.now();
   try{const reg=await navigator.serviceWorker.register('./sw.js',{updateViaCache:'none'});await reg.update();}catch{}
  }
  window.addEventListener('load',check);
  document.addEventListener('visibilitychange',()=>{if(!document.hidden)check();});
  window.addEventListener('online',()=>{last=0;check();});
 }
})();

from pathlib import Path
p=Path('appsrc/assets/index.html')
s=p.read_text()
css="""
/* Ajuste apenas dos nomes personalizados que nao cabem na celula. */
@media screen{
  .shift.name-fit{font-size:var(--name-font);line-height:var(--name-line);min-height:var(--name-height)}
  .shift.name-wrap{white-space:normal;overflow-wrap:anywhere;word-break:normal;text-overflow:clip}
}
@media print{
  .shift:not(.off-shift){white-space:normal;overflow-wrap:anywhere;text-overflow:clip}
}
"""
# Last style wins over existing media rules but changes only calendar badges.
assert '</style>' in s
style_end=s.rfind('</style>')
s=s[:style_end]+css+s[style_end:]
fit="""
function fitCalendarNames(){
  if(window.matchMedia&&window.matchMedia('print').matches)return;
  const labels=document.querySelectorAll('#days .shift:not(.off-shift)');
  for(const label of labels){
    label.classList.remove('name-fit','name-wrap');
    label.style.removeProperty('--name-font');
    label.style.removeProperty('--name-line');
    label.style.removeProperty('--name-height');
  }
  for(const label of labels){
    if(!label.textContent.trim())continue;
    const style=getComputedStyle(label);
    const available=label.clientWidth-parseFloat(style.paddingLeft)-parseFloat(style.paddingRight);
    if(available<=0)continue;
    const range=document.createRange();
    range.selectNodeContents(label);
    const width=range.getBoundingClientRect().width;
    if(width<=available-.1)continue;
    const defaultFont=parseFloat(style.fontSize);
    const height=label.getBoundingClientRect().height;
    const lineHeight=height-parseFloat(style.paddingTop)-parseFloat(style.paddingBottom);
    const minFont=Math.min(defaultFont,8);
    const target=Math.max(minFont,Math.floor(defaultFont*(available-.3)/width*10)/10);
    label.style.setProperty('--name-font',target+'px');
    label.style.setProperty('--name-line',lineHeight+'px');
    label.style.setProperty('--name-height',height+'px');
    label.classList.add('name-fit');
    // For names too long even at the minimum font, show every character on more lines.
    if(range.getBoundingClientRect().width>available-.1)label.classList.add('name-wrap');
  }
}
let nameFitFrame=0;
window.addEventListener('resize',()=>{
  cancelAnimationFrame(nameFitFrame);
  nameFitFrame=requestAnimationFrame(fitCalendarNames);
});
"""
assert s.count('function render(){')==1
s=s.replace('function render(){',fit+'function render(){',1)
needle="days.append(cell)}const filter=$('filter');"
assert s.count(needle)==1
s=s.replace(needle,"days.append(cell)}fitCalendarNames();const filter=$('filter');")
old="if(window.AndroidShare){window.AndroidShare.share(SHARE_TEXT);return;}"
assert s.count(old)==1
s=s.replace(old,"if(window.AndroidShare){window.AndroidShare.shareApk();return;}")
assert s.count("const APP_VERSION='2.0';")==1 and s.count('Versão 2.0</div>')==1
s=s.replace("const APP_VERSION='2.0';","const APP_VERSION='2.0.1';").replace('Versão 2.0</div>','Versão 2.0.1</div>')
p.write_text(s)

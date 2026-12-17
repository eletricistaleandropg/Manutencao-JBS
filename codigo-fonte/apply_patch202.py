from pathlib import Path
p=Path('appsrc/assets/index.html')
s=p.read_text()
needle=':root{font-family:'
assert s.count(needle)==1
s=s.replace(needle,':root{-webkit-text-size-adjust:100%;text-size-adjust:100%;font-family:',1)
assert s.count("const APP_VERSION='2.0.1';")==1
assert s.count('Versão 2.0.1</div>')==1
s=s.replace("const APP_VERSION='2.0.1';","const APP_VERSION='2.0.2';").replace('Versão 2.0.1</div>','Versão 2.0.2</div>')
p.write_text(s)

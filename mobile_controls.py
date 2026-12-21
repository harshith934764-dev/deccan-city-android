from pathlib import Path
p=Path("app/src/main/assets/index.html")
s=p.read_text()
icon='<svg viewBox="0 0 32 32" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="21" cy="5" r="3" fill="currentColor" stroke="none"/><path d="m11 12 6-4 5 6 5 1M17 9l-4 10 7 3-1 7M13 19l-5 7H3"/></svg>'
for old,new in [('id="runBtn" data-k="shift" hidden>Run','id="runBtn" data-k="shift" aria-label="Sprint" hidden>'+icon),('class="run28">Run','class="run28" aria-label="Sprint">'+icon)]:
    assert old in s
    s=s.replace(old,new)
css='<style>@media (pointer:coarse){body.walking #joy13{display:block!important;width:clamp(112px,30vmin,146px);height:clamp(112px,30vmin,146px);touch-action:none;z-index:9}#stick13{pointer-events:none}body.walking #runBtn{display:inline-flex!important;align-items:center;justify-content:center;width:64px;height:64px;border-radius:50%;touch-action:none}#runBtn svg,.run28 svg{pointer-events:none}}</style>'
s=s.replace('</head>',css+'</head>',1)
old='Ct+=o*(1-Math.exp(-n*18))'
assert old in s
s=s.replace(old,'Ct+=o*(1-Math.exp(-n*(G.joyId!==null?24:18)))',1)
old='G.joyX=Math.hypot(t,i)<.10?0:t/s,G.joyY=Math.hypot(t,i)<.10?0:i/s'
assert old in s
s=s.replace(old,'G.joyX=Math.hypot(t,i)<.06?0:t/s,G.joyY=Math.hypot(t,i)<.06?0:i/s',1)
p.write_text(s)

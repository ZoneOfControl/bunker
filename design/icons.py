import subprocess
from logos import SPRAY, WALL, word, arrow, R, PL, Y, INK
S = 1024
def wrap(inner, bg=PL, wall=True):
    w = f'<rect width="{S}" height="{S}" filter="url(#wall)" opacity=".45"/>' if wall else ''
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{S}" height="{S}" viewBox="0 0 {S} {S}"><defs>{SPRAY}{WALL}<clipPath id="c"><rect width="{S}" height="{S}" rx="190"/></clipPath></defs>
<g clip-path="url(#c)"><rect width="{S}" height="{S}" fill="{bg}"/>{w}{inner}</g></svg>'''
def save(n, svg):
    open(f'out/{n}.svg','w').write(svg); subprocess.run(['rsvg-convert','-w','512','-o',f'out/{n}.png',f'out/{n}.svg'],check=True)
# 1 — велика «У» і стрілка
p, w = word('У', 0, 0, 520, 0, 1.05); p, _ = word('У', (S-w)/2 - 60, 170, 520, 0, 1.05)
save('ic1', wrap(f'<g fill="{R}" filter="url(#sp)">{p}<path d="{arrow(250, 760, 600, 130)}"/></g>'))
# 2 — велика стрілка, «17» над нею
p, w = word('17', 0, 0, 300, 60, 1.05); p, _ = word('17', (S-w)/2, 190, 300, 60, 1.05)
save('ic2', wrap(f'<g fill="{R}" filter="url(#sp)">{p}<path d="{arrow(150, 580, 724, 240)}"/></g>'))
# 3 — смуги «обережно», на них табличка «№17 →»
st = ''.join(f'<path d="M{x} 0 l130 0 l-1024 1024 l-130 0z" fill="{INK}"/>' for x in range(-100, 2200, 260))
p, w = word('№17', 0, 0, 200, 50, 1.05); p, _ = word('№17', (S-w)/2, 330, 200, 50, 1.05)
plate = f'<rect x="150" y="250" width="724" height="524" fill="{PL}" stroke="{INK}" stroke-width="22"/><rect x="150" y="250" width="724" height="524" filter="url(#wall)" opacity=".4"/>'
save('ic3', wrap(f'{st}{plate}<g fill="{R}" filter="url(#sp)">{p}<path d="{arrow(240, 580, 544, 120)}"/></g>', bg=Y, wall=False))
# 4 — «УКРИТТЯ» дрібно, під ним великі «№17» і стрілка
p1, w1 = word('УКРИТТЯ', 0, 0, 130, 60, 1.0); p1, _ = word('УКРИТТЯ', (S-w1)/2, 180, 130, 60, 1.0)
p2, w2 = word('№17', 0, 0, 280, 50, 1.05); p2, _ = word('№17', (S-w2)/2, 370, 280, 50, 1.05)
save('ic4', wrap(f'<g fill="{R}" filter="url(#sp)">{p1}{p2}<path d="{arrow((S-w2)/2, 720, w2, 120)}"/></g>'))

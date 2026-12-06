import subprocess
import stencil
from stencil import text_svgd
R = '#D22B20'; PL = '#E8E2D8'; Y = '#F2C230'; INK = '#121110'
SPRAY = '''<filter id="sp" x="-10%" y="-20%" width="120%" height="140%">
 <feGaussianBlur in="SourceGraphic" stdDeviation="9" result="halo"/>
 <feComponentTransfer in="halo" result="halo2"><feFuncA type="linear" slope="0.35"/></feComponentTransfer>
 <feTurbulence type="fractalNoise" baseFrequency="0.6" numOctaves="2" seed="4" result="n"/>
 <feDisplacementMap in="SourceGraphic" in2="n" scale="4" result="d"/>
 <feTurbulence type="fractalNoise" baseFrequency="0.035" numOctaves="3" seed="9" result="m"/>
 <feColorMatrix in="m" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -1.2 1.55" result="ma"/>
 <feComposite in="d" in2="ma" operator="in" result="paint"/>
 <feMerge><feMergeNode in="halo2"/><feMergeNode in="paint"/></feMerge>
</filter>'''
WALL = '''<filter id="wall"><feTurbulence type="fractalNoise" baseFrequency="0.008" numOctaves="4" seed="5"/>
 <feColorMatrix type="matrix" values="0 0 0 0 0.5  0 0 0 0 0.47  0 0 0 0 0.43  0 0 0 -1.5 0.8"/></filter>'''
def arrow(x, y, w, h):
    sh = h*0.34; hl = h*0.75
    return f'M{x} {y+h/2-sh/2}H{x+w-hl}V{y}L{x+w} {y+h/2}L{x+w-hl} {y+h}V{y+h/2+sh/2}H{x}Z'
def word(t, x, y, h, track=140, sx=1.0):
    stencil.TRACK = track; stencil.SX = sx
    d, w = text_svgd(t, 0, 810)
    k = h/810
    return f'<path transform="translate({x} {y}) scale({k})" d="{d}"/>', w*k
def render(name, svg, width):
    open(f'out/{name}.svg','w').write(svg)
    subprocess.run(['rsvg-convert','-w',str(width),'-o',f'out/{name}.png',f'out/{name}.svg'],check=True)

# A — як на фото: «УКРИТТЯ» з широкими проміжками + довга стрілка, «№17» менше під стрілкою
p1, w1 = word('УКРИТТЯ', 40, 40, 160, track=150, sx=1.05)
ax = 40 + w1 + 50; aw = 420
p2, w2 = word('№17', ax + aw - 230, 225, 70, track=90, sx=1.05)
W = ax + aw + 40
svgA = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W:.0f} 330"><defs>{SPRAY}{WALL}</defs>
<rect width="100%" height="100%" fill="{PL}"/><rect width="100%" height="100%" filter="url(#wall)" opacity=".4"/>
<g fill="{R}" filter="url(#sp)">{p1}<path d="{arrow(ax, 70, aw, 100)}"/>{p2}</g></svg>'''
render('logoA', svgA, 1400)

# B — табличка: «УКРИТТЯ →» червоним, під ним жовта смуга «обережно» з чорним «№17»
p1, w1 = word('УКРИТТЯ', 50, 40, 150, track=130, sx=1.05)
aw = 300; ax = 50 + w1 + 40; W = ax + aw + 50
p2, w2 = word('№17', 0, 0, 70, track=80, sx=1.05)
nx = (W - w2) / 2
stripes = ''.join(f'<path d="M{x} 230 l40 0 l-40 80 l-40 0z" fill="{INK}"/>' for x in range(0, int(W)+80, 80))
svgB = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W:.0f} 330"><defs>{SPRAY}{WALL}</defs>
<rect width="100%" height="230" fill="{PL}"/><rect width="100%" height="230" filter="url(#wall)" opacity=".4"/>
<g fill="{R}" filter="url(#sp)">{p1}<path d="{arrow(ax, 65, aw, 100)}"/></g>
<rect y="230" width="100%" height="100" fill="{Y}"/>{stripes.replace('230','230')}
<rect x="{nx-30:.0f}" y="230" width="{w2+60:.0f}" height="100" fill="{Y}"/>
<g fill="{INK}"><path transform="translate({nx:.0f} 245)" d=""/>{word('№17', nx, 245, 70, 80, 1.05)[0]}</g></svg>'''
render('logoB', svgB, 1400)

# C — знак цивільного захисту: червона рамка, «УКРИТТЯ» і стрілка, «№17» у колі
p1, w1 = word('УКРИТТЯ', 0, 0, 120, track=110, sx=1.0)
W = w1 + 100 + 220
p1, _ = word('УКРИТТЯ', 50, 55, 120, track=110, sx=1.0)
cx = 50 + w1 + 40 + 90
p2, w2 = word('17', 0, 0, 90, 60, 1.0)
p2, _ = word('17', cx - w2/2, 105, 90, 60, 1.0)
svgC = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W:.0f} 330"><defs>{SPRAY}{WALL}</defs>
<rect width="100%" height="100%" fill="{PL}"/><rect width="100%" height="100%" filter="url(#wall)" opacity=".4"/>
<g filter="url(#sp)"><rect x="18" y="18" width="{W-36:.0f}" height="294" fill="none" stroke="{R}" stroke-width="12"/>
<g fill="{R}">{p1}<path d="{arrow(50, 205, w1, 75)}"/></g>
<circle cx="{cx:.0f}" cy="165" r="95" fill="none" stroke="{R}" stroke-width="14"/><g fill="{R}">{p2}</g></g></svg>'''
render('logoC', svgC, 1400)

# D — без таблички: червоний трафарет на темному, «№17» жовтим, стрілка через усю ширину
p1, w1 = word('УКРИТТЯ', 30, 30, 160, track=150, sx=1.05)
p2, w2 = word('№17', 0, 0, 160, 110, 1.05)
p2, _ = word('№17', 30 + w1 + 70, 30, 160, 110, 1.05)
W = 30 + w1 + 70 + w2 + 30
svgD = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W:.0f} 330"><defs>{SPRAY}</defs>
<rect width="100%" height="100%" fill="#181715"/>
<g filter="url(#sp)"><g fill="{R}">{p1}<path d="{arrow(30, 225, W-60, 70)}"/></g><g fill="{Y}">{p2}</g></g></svg>'''
render('logoD', svgD, 1400)

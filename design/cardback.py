import subprocess
from stencil import text_svgd
from brand import SPRAY, d_num, W_NUM, d_arrow, ARROW_W, R, PLASTER
Y = '#F2C230'; INK = '#121110'
W, H = 500, 700
def text(t, cx, y, h, fill):
    d, w = text_svgd(t, 0, 810)
    k = h/810
    return f'<path fill="{fill}" transform="translate({cx - w*k/2:.1f} {y}) scale({k})" d="{d}"/>'
def chamfer(x, y, w, h, c):
    return f'M{x} {y}H{x+w-c}L{x+w} {y+c}V{y+h}H{x}Z'
# смуги «обережно» всередині трикутника-щита
stripes = ''.join(f'<path d="M{x} 0 l60 0 l-260 360 l-60 0z" fill="{Y}"/>' for x in range(-100, 760, 110))
num_k = 150 / W_NUM
svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
<defs>{SPRAY}
<filter id="grain"><feTurbulence type="fractalNoise" baseFrequency="0.8" numOctaves="2" seed="2"/><feColorMatrix type="matrix" values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 0 0 0 0.06 0"/></filter>
<clipPath id="tri"><path d="M70 230 H430 L250 560 Z"/></clipPath>
<clipPath id="card"><rect width="{W}" height="{H}" rx="26"/></clipPath></defs>
<g clip-path="url(#card)">
<rect width="{W}" height="{H}" fill="{INK}"/><rect width="{W}" height="{H}" filter="url(#grain)"/>
<path d="{chamfer(26, 26, W-52, H-52, 34)}" fill="none" stroke="{Y}" stroke-width="4"/>
<path d="{chamfer(130, 120, 240, 64, 18)}" fill="{Y}"/>
{text('УКРИТТЯ', 250, 134, 40, INK)}
<g clip-path="url(#tri)"><rect x="0" y="200" width="{W}" height="400" fill="{INK}"/><g transform="translate(0 220)">{stripes}</g></g>
<path d="M70 230 H430 L250 560 Z" fill="none" stroke="{Y}" stroke-width="6"/>
<rect x="150" y="262" width="200" height="150" fill="{PLASTER}" stroke="{INK}" stroke-width="6"/>
<g fill="{R}" filter="url(#spray)"><path transform="translate({250-W_NUM*num_k/2:.1f} 282) scale({num_k:.4f})" d="{d_num}"/>
<g transform="translate({250-W_NUM*num_k/2:.1f} 357) scale({W_NUM*num_k/ARROW_W:.4f} {W_NUM*num_k/ARROW_W*0.45:.4f})"><path d="{d_arrow}"/></g></g>
{text('ДОВЕДИ, ЩО ТИ ПОТРІБЕН', 250, 604, 21, Y)}
<rect x="120" y="636" width="260" height="4" fill="{Y}"/>
</g></svg>'''
open('out/card_back.svg','w').write(svg)
subprocess.run(['rsvg-convert','-o','out/card_back.png','out/card_back.svg'],check=True)

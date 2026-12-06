import cairosvg, subprocess, os
from stencil import text_svgd
R = '#D22B20'; PLASTER = '#E8E2D8'
# Напис «УКРИТТЯ» і «№17» окремо: базова лінія 810, висота великих літер 810 → верх на 0
w_ukr = text_svgd('УКРИТТЯ', 0, 810)
w_num = text_svgd('№17', 0, 810)
d_ukr, W_UKR = w_ukr; d_num, W_NUM = w_num
# Стрілка як на стіні: довгий хвіст і гострий наконечник, висота 810
def arrow(x, w, h=810):
    sh = h * 0.30; y0 = h/2 - sh/2; y1 = h/2 + sh/2; hx = x + w - h*0.62
    return f'M{x:.0f} {y0:.0f}L{hx:.0f} {y0:.0f}L{hx-40:.0f} {h*0.08:.0f}L{x+w:.0f} {h/2:.0f}L{hx-40:.0f} {h*0.92:.0f}L{hx:.0f} {y1:.0f}L{x:.0f} {y1:.0f}Z'
ARROW_W = 1400
d_arrow = arrow(0, ARROW_W)
open('paths.txt','w').write(f'{W_UKR:.0f}\n{d_ukr}\n{W_NUM:.0f}\n{d_num}\n{ARROW_W}\n{d_arrow}\n')

def tr(d, x, y, s): return f'<path transform="translate({x} {y}) scale({s})" d="{d}"/>'
SPRAY = '''<filter id="spray" x="-5%" y="-5%" width="110%" height="110%">
 <feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="2" seed="3" result="n"/>
 <feDisplacementMap in="SourceGraphic" in2="n" scale="5" result="d"/>
 <feGaussianBlur in="d" stdDeviation="0.6" result="b"/>
 <feTurbulence type="fractalNoise" baseFrequency="0.05" numOctaves="3" seed="8" result="m"/>
 <feColorMatrix in="m" type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -2.2 2.1" result="ma"/>
 <feComposite in="b" in2="ma" operator="in"/>
</filter>'''
WALL = '''<filter id="wall"><feTurbulence type="fractalNoise" baseFrequency="0.012" numOctaves="4" seed="5"/>
 <feColorMatrix type="matrix" values="0 0 0 0 0.55  0 0 0 0 0.52  0 0 0 0 0.48  0 0 0 -1.6 0.85"/></filter>'''

def icon_svg(size=1024, rounded=True, pad=0):
    s = size
    rr = f'rx="{s*0.18}"' if rounded else ''
    k = 0.68*s/ W_NUM  # «№17» на 62% ширини
    nx = (s - W_NUM*k)/2; ny = s*0.27
    ak = (W_NUM*k)/ARROW_W; ay = ny + 810*k + s*0.07
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{s}" height="{s}" viewBox="0 0 {s} {s}"><defs>{SPRAY}{WALL}<clipPath id="c"><rect width="{s}" height="{s}" {rr}/></clipPath></defs>
<g clip-path="url(#c)"><rect width="{s}" height="{s}" fill="{PLASTER}"/><rect width="{s}" height="{s}" filter="url(#wall)" opacity=".35"/>
<g fill="{R}" filter="url(#spray)">{tr(d_num, nx, ny, k)}<g transform="translate({nx} {ay}) scale({ak} {ak*0.55})"><path d="{d_arrow}"/></g></g></g></svg>'''

def logo_svg():
    k = 0.1; gap = 60
    W = (W_UKR + gap + W_NUM + gap + ARROW_W*0.55) * k
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="-20 -20 {W+40:.0f} {810*k+40:.0f}"><defs>{SPRAY}</defs><g fill="{R}" filter="url(#spray)">
{tr(d_ukr,0,0,k)}{tr(d_num,(W_UKR+gap)*k,0,k)}<g transform="translate({(W_UKR+W_NUM+2*gap)*k} 0) scale({k*0.55} {k})"><path d="{d_arrow}"/></g></g></svg>'''

if __name__=='__main__':
    os.makedirs('out', exist_ok=True)
    svg = icon_svg(); open('out/icon.svg','w').write(svg)
    for n,sz,rnd in [('icon-1024',1024,False),('icon-512',512,False),('icon-192',192,False),('apple-touch-icon',180,False),('mac-1024',1024,True)]:
        open('/tmp/i.svg','w').write(icon_svg(sz, rnd)); subprocess.run(['rsvg-convert','-o',f'out/{n}.png','/tmp/i.svg'],check=True)
    open('out/logo.svg','w').write(logo_svg())
    subprocess.run(['rsvg-convert','-w','1400','-o','out/logo.png','out/logo.svg'],check=True)
    print(W_UKR, W_NUM)
    
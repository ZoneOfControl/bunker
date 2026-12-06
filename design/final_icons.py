import subprocess, re
from logos import SPRAY, WALL, word, arrow, R, PL
S = 1024
p1, w1 = word('УКРИТТЯ', 0, 0, 130, 60, 1.0)
p2, w2 = word('№17', 0, 0, 280, 50, 1.05)
x1 = (S - w1) / 2; x2 = (S - w2) / 2
def content():
    a, _ = word('УКРИТТЯ', x1, 180, 130, 60, 1.0)
    b, _ = word('№17', x2, 370, 280, 50, 1.05)
    return a + b + f'<path d="{arrow(x2, 720, w2, 120)}"/>'
def icon(size, rounded, pad=0):
    inner = S - 2 * pad
    rx = f'rx="{inner*0.2:.0f}"' if rounded else ''
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 {S} {S}"><defs>{SPRAY}{WALL}<clipPath id="c"><rect x="{pad}" y="{pad}" width="{inner}" height="{inner}" {rx}/></clipPath></defs>
<g clip-path="url(#c)"><rect width="{S}" height="{S}" fill="{PL}"/><rect width="{S}" height="{S}" filter="url(#wall)" opacity=".45"/>
<g transform="translate({S/2} {S/2}) scale({inner/S}) translate({-S/2} {-S/2})"><g fill="{R}" filter="url(#sp)">{content()}</g></g></g></svg>'''
def png(svg, out):
    open('/tmp/ic.svg', 'w').write(svg); subprocess.run(['rsvg-convert', '-o', out, '/tmp/ic.svg'], check=True)
W = '/home/claude/bunker/web/src/jsMain/resources/'
png(icon(512, False), W + 'icon-512.png'); png(icon(192, False), W + 'icon-192.png'); png(icon(180, False), W + 'apple-touch-icon.png')
png(icon(1024, True, pad=100), 'out/mac_icon.png')
png(icon(512, True), 'out/icon_final_preview.png')
from PIL import Image
im = Image.open('out/mac_icon.png')
im.save('/home/claude/bunker/desktop/icon.icns', sizes=[(16,16),(32,32),(64,64),(128,128),(256,256),(512,512),(1024,1024)]); im.save('/home/claude/bunker/desktop/icon.png')
# Android: ті самі контури у векторі, вписані в безпечну зону (~62 з 108)
top, bottom = 180, 840; left, right = min(x1, x2), max(x1 + w1, x2 + w2)
k = 50 / max(right - left, bottom - top)
tx = 54 - (left + right) / 2 * k; ty = 54 - (top + bottom) / 2 * k
paths = []
for m in re.finditer(r'<path transform="translate\(([-\d.]+) ([-\d.]+)\) scale\(([-\d.]+)\)" d="([^"]+)"/>', content()):
    x, y, s, d = m.groups()
    paths.append(f'    <group android:translateX="{x}" android:translateY="{y}" android:scaleX="{s}" android:scaleY="{s}">\n        <path android:fillColor="#FFD22B20" android:pathData="{d}"/>\n    </group>')
ar = re.search(r'<path d="([^"]+)"/>$', content()).group(1)
paths.append(f'    <path android:fillColor="#FFD22B20" android:pathData="{ar}"/>')
fg = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- «УКРИТТЯ №17 →» червоним трафаретом на штукатурці -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
  <group android:translateX="{tx:.3f}" android:translateY="{ty:.3f}" android:scaleX="{k:.5f}" android:scaleY="{k:.5f}">
{chr(10).join(paths)}
  </group>
</vector>
'''
open('/home/claude/bunker/app/src/main/res/drawable/ic_fg.xml', 'w').write(fg)
print(k, tx, ty, left, right)

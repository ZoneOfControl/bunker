from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
import pathops
from stencil import glyph_path, SX, TRACK
# «№17» у системі 108×108 (безпечна зона 66 по центру)
text = '№17'
paths = []; cx = 0
for ch in text:
    p, w = glyph_path(ch); paths.append((p, cx)); cx += w * SX + TRACK
total = cx - TRACK
k = 46 / total
x0 = (108 - total * k) / 2; base = 54 - (810 * k + 17) / 2 + 810 * k
out = []
for p, ox in paths:
    sp = SVGPathPen(None); p.draw(TransformPen(sp, (SX * k, 0, 0, -k, x0 + ox * k, base))); out.append(sp.getCommands())
num = ' '.join(out)
# стрілка під написом
ay = base + 6; ah = 11; aw = total * k
hx = x0 + aw - ah * 0.9
arrow = f'M{x0:.2f},{ay+ah*0.35:.2f}L{hx:.2f},{ay+ah*0.35:.2f}L{hx-1:.2f},{ay:.2f}L{x0+aw:.2f},{ay+ah/2:.2f}L{hx-1:.2f},{ay+ah:.2f}L{hx:.2f},{ay+ah*0.65:.2f}L{x0:.2f},{ay+ah*0.65:.2f}Z'
fg = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- «№17 →» червоним трафаретом, як напис «УКРИТТЯ →» на стіні -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFD22B20" android:pathData="{num}"/>
    <path android:fillColor="#FFD22B20" android:pathData="{arrow}"/>
</vector>
'''
bg = '''<?xml version="1.0" encoding="utf-8"?>
<!-- штукатурка з плямами -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFE8E2D8" android:pathData="M0,0h108v108h-108z"/>
    <path android:fillColor="#14000000" android:pathData="M8,14c10,-6 22,-2 26,6c3,7 -6,12 -15,10c-9,-2 -17,-11 -11,-16z"/>
    <path android:fillColor="#10000000" android:pathData="M72,80c9,-4 22,0 24,8c2,7 -9,12 -19,9c-8,-3 -12,-13 -5,-17z"/>
    <path android:fillColor="#0C000000" android:pathData="M84,10c6,-2 14,2 13,8c-1,5 -9,6 -13,3c-3,-3 -4,-9 0,-11z"/>
</vector>
'''
B='/home/claude/bunker/app/src/main/res/drawable/'
open(B+'ic_fg.xml','w').write(fg); open(B+'ic_bg.xml','w').write(bg)

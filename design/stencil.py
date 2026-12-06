from fontTools.ttLib import TTFont
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
import pathops

F = TTFont('Oswald-700.ttf'); GS = F.getGlyphSet(); CM = F.getBestCmap()
CUTS = {
    'К': [(238, 330, 274, 505)],
    'Р': [(236, 330, 270, 830)],
    'Т': [(120, 646, 330, 677)],
    'Я': [(336, 300, 368, 830)],
}
SX = 1.18  # ширше, як трафарет на стіні
TRACK = 40

def glyph_path(ch):
    g = CM[ord(ch)]
    p = pathops.Path(); pen = p.getPen(glyphSet=GS)
    GS[g].draw(pen)
    for (x0, y0, x1, y1) in CUTS.get(ch, []):
        r = pathops.Path(); rp = r.getPen()
        rp.moveTo((x0, y0)); rp.lineTo((x1, y0)); rp.lineTo((x1, y1)); rp.lineTo((x0, y1)); rp.closePath()
        p = pathops.op(p, r, pathops.PathOp.DIFFERENCE)
    return p, GS[g].width

def text_svgd(text, x=0, y=810, scale=1.0):
    """Path data у системі з віссю Y донизу; базова лінія на y."""
    out = []; cx = x
    for ch in text:
        if ch == ' ':
            cx += 180 * SX * scale; continue
        p, w = glyph_path(ch)
        sp = SVGPathPen(None)
        tp = TransformPen(sp, (SX * scale, 0, 0, -scale, cx, y))
        p.draw(tp)
        out.append(sp.getCommands())
        cx += (w * SX + TRACK) * scale
    return ' '.join(out), cx

if __name__ == '__main__':
    d, w = text_svgd('УКРИТТЯ №17', 40, 870)
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w+40:.0f} 920"><rect width="100%" height="100%" fill="#e9e4dc"/><path d="{d}" fill="#d22b20"/></svg>'
    open('test.svg', 'w').write(svg)
    import cairosvg; cairosvg.svg2png(bytestring=svg.encode(), write_to='test.png', output_width=1600)

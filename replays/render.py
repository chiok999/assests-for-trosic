"""Replay year cards, next-gen motion prototype.

Every frame is a pure function of t (seconds into the card), like SlideClock,
so hold-to-freeze and scrubbing keep working. Demo data and artwork are made up.
"""
import math, os, random, subprocess, sys, wave
from functools import lru_cache
import numpy as np
import skia
import imageio_ffmpeg

W, H, FPS = 720, 1280, 30
DUR = 6.0
TRANS = 0.6
ROOT = os.path.dirname(os.path.abspath(__file__))
FONTS = os.path.join(ROOT, "..", "BitChord", "app", "src", "main", "res", "font")
OUT = os.path.join(ROOT, "videos")
FF = imageio_ffmpeg.get_ffmpeg_exe()

# ───────────────────────── maths ─────────────────────────
def clamp(x, a=0.0, b=1.0): return max(a, min(b, x))
def win(t, s, d): return clamp((t - s) / d)
def lerp(a, b, p): return a + (b - a) * p
def out3(x): return 1 - (1 - x) ** 3
def io3(x): return 4 * x**3 if x < .5 else 1 - (-2 * x + 2) ** 3 / 2

def spring(t, freq=2.4, damping=0.55):
    """Closed-form damped spring 0 -> 1. No integration state, so it can freeze or scrub."""
    if t <= 0: return 0.0
    w = 2 * math.pi * freq
    wd = w * math.sqrt(1 - damping**2)
    return 1 - math.exp(-damping * w * t) * (math.cos(wd * t) + damping * w / wd * math.sin(wd * t))

# 120 BPM kick that starts on the reveal; drives every beat-reactive element.
def beat(t, reveal):
    if t < reveal: return 0.0
    return math.exp(-((t - reveal) % 0.5) * 9)

# ───────────────────────── paint, type ─────────────────────────
def rgb(h, a=1.0):
    return skia.Color4f((h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255, clamp(a)).toColor()
def white(a=1.0): return rgb(0xFFFFFF, a)
def black(a=1.0): return rgb(0x000000, a)

def paint(color=None, blur=0, stroke=0, **kw):
    p = skia.Paint(AntiAlias=True, **kw)
    if color is not None: p.setColor(color)
    if blur: p.setMaskFilter(skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, blur))
    if stroke:
        p.setStyle(skia.Paint.kStroke_Style); p.setStrokeWidth(stroke); p.setStrokeCap(skia.Paint.kRound_Cap)
    return p

@lru_cache(None)
def face(weight): return skia.Typeface.MakeFromFile(os.path.join(FONTS, f"sf_pro_display_{weight}.otf"))
@lru_cache(None)
def font(size, weight="heavy"):
    f = skia.Font(face(weight), size); f.setSubpixel(True); f.setEdging(skia.Font.Edging.kAntiAlias); return f

def tw(s, size, weight="heavy"): return font(size, weight).measureText(s)

def text(c, s, x, y, size, color=None, weight="heavy", center=False):
    if center: x -= tw(s, size, weight) / 2
    c.drawString(s, x, y, font(size, weight), paint(white() if color is None else color))

def glyphs_up(c, s, x, y, size, t, start, color=0xFFFFFF, stagger=.035, center=False, weight="heavy", alpha=1.0):
    """Per-letter spring rising out of a mask."""
    if center: x -= tw(s, size, weight) / 2
    c.save(); c.clipRect(skia.Rect(0, y - size * 1.05, W, y + size * .28))
    for i, ch in enumerate(s):
        p = spring(t - start - i * stagger, 2.3, .62)
        if t > start + i * stagger:
            text(c, ch, x, y + (1 - p) * size * 1.25, size, rgb(color, alpha), weight)
        x += tw(ch, size, weight)
    c.restore()

def fit(s, size, maxw):
    return min(size, size * maxw / max(tw(s, size), 1))

def setup_line(c, t, a, b):
    glyphs_up(c, a, 48, 190, 46, t, .12, stagger=.018, weight="semibold")
    glyphs_up(c, b, 48, 246, 46, t, .30, stagger=.018)

# ───────────────────────── fluid backdrop (SkSL ≈ AGSL) ─────────────────────────
SKSL = """
uniform float2 res; uniform float time; uniform float pulse;
uniform float3 c0; uniform float3 c1; uniform float3 c2; uniform float3 c3;
float hash(float2 p){ return fract(sin(dot(p,float2(127.1,311.7)))*43758.5453); }
float noise(float2 p){ float2 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f);
  return mix(mix(hash(i),hash(i+float2(1,0)),f.x), mix(hash(i+float2(0,1)),hash(i+float2(1,1)),f.x), f.y); }
float fbm(float2 p){ float v=0.0, a=0.5; for(int i=0;i<3;i++){ v+=a*noise(p); p=p*2.03+17.1; a*=0.5; } return v; }
half4 main(float2 xy){
  float2 uv = xy/res.y;
  float2 q = float2(fbm(uv*2.2+time*0.11), fbm(uv*2.2-time*0.09+5.2));
  float2 r = float2(fbm(uv*1.8+2.5*q+time*0.07), fbm(uv*1.8+2.5*q+9.1));
  float3 col = mix(c0, c1, smoothstep(0.25,0.75,r.x));
  col = mix(col, c2, smoothstep(0.35,0.80,q.y));
  col = mix(col, c3, smoothstep(0.45,0.85,r.y));
  float ridge = pow(1.0-abs(fbm(uv*3.0+3.0*r)-0.5)*2.0, 8.0);
  col += ridge*0.10*(1.0+2.0*pulse);
  float d = distance(uv, float2(res.x/res.y*0.5, 0.52));
  col *= (0.78 + 0.16*pulse) * (1.0 - 0.55*smoothstep(0.2,0.75,d));
  return half4(half3(col),1.0);
}
"""
EFFECT = skia.RuntimeEffect.MakeForShader(SKSL)
SW, SH = 180, 320

def backdrop(c, pal, t, pulse=0.0):
    data = np.array([SW, SH, t, pulse] + [v for h in pal for v in ((h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255)], np.float32)
    shader = EFFECT.makeShader(skia.Data.MakeWithCopy(data.tobytes()))
    s = skia.Surface(SW, SH); s.getCanvas().drawPaint(skia.Paint(Shader=shader))
    c.drawImageRect(s.makeImageSnapshot(), skia.Rect(0, 0, W, H), skia.SamplingOptions(skia.CubicResampler.Mitchell()))

# ───────────────────────── demo artwork ─────────────────────────
ALBUMS = [("NEON TIDE", 0xFF2D6F, 0x2B0A5E), ("GLASS HOURS", 0x00D1C1, 0x08204A), ("EMBER", 0xFF9A1F, 0x5A0F1E),
          ("LOW ORBIT", 0x7B5CFF, 0x05051F), ("SALT & SUN", 0xFFD23F, 0xD8432B), ("VELVET", 0xE0247A, 0x2A0630),
          ("MONSOON", 0x2FA8FF, 0x06283D), ("PAPER MOON", 0xF2E9D8, 0x41546B), ("WILDFIRE", 0xFF4B2B, 0x1C0505),
          ("JADE", 0x3DDC84, 0x04332A), ("AFTERGLOW", 0xFF7AA2, 0x3B1C74), ("STATIC", 0xC9D1D9, 0x14171C)]

@lru_cache(None)
def art(i, size=420):
    name, a, b = ALBUMS[i % 12]
    s = skia.Surface(size, size); c = s.getCanvas(); r = random.Random(i + 3); S = size
    c.drawPaint(skia.Paint(Shader=skia.GradientShader.MakeLinear([(0, 0), (S, S)], [rgb(a), rgb(b)])))
    kind = i % 4
    if kind == 0:
        for k in range(9, 0, -1):
            c.drawCircle(S * .62, S * .42, S * .07 * k, paint(white(.10 + .02 * (k % 2)), stroke=S * .012))
    elif kind == 1:
        for k in range(12):
            y = S * .18 + k * S * .06
            path = skia.Path(); path.moveTo(0, y)
            for x in range(0, size + 20, 20): path.lineTo(x, y + math.sin(x / S * 7 + k * .6) * S * .05)
            c.drawPath(path, paint(white(.08 + k * .04), stroke=S * .012))
    elif kind == 2:
        c.drawCircle(S * .5, S * .45, S * .27, paint(rgb(a, .95), blur=S * .012))
        for k in range(8): c.drawRect(skia.Rect(0, S * (.47 + k * .045), S, S * (.47 + k * .045) + S * .004 * (k + 1)), paint(rgb(b)))
    else:
        for _ in range(14):
            c.drawCircle(r.random() * S, r.random() * S, S * (.04 + r.random() * .18), paint(rgb(a if r.random() > .5 else 0xFFFFFF, .28), blur=S * .02))
    c.drawString(name, S * .07, S * .92, font(S * .085), paint(white(.95)))
    return s.makeImageSnapshot()

SAMP = skia.SamplingOptions(skia.FilterMode.kLinear, skia.MipmapMode.kNone)

@lru_cache(None)
def portrait(i, size=420):
    _, a, b = ALBUMS[i % 12]
    s = skia.Surface(size, size); c = s.getCanvas(); S = size
    c.drawPaint(skia.Paint(Shader=skia.GradientShader.MakeLinear([(0, 0), (S, S)], [rgb(a), rgb(b)])))
    c.drawCircle(S * .5, S * .36, S * .30, paint(white(.30), blur=S * .08))
    ink = paint(rgb(0x12061F, .93))
    c.drawCircle(S * .5, S * .42, S * .17, ink)                      # head
    c.drawOval(skia.Rect(S * .17, S * .64, S * .83, S * 1.30), ink)  # shoulders
    c.drawArc(skia.Rect(S * .29, S * .21, S * .71, S * .63), 180, 180, False, paint(rgb(a), stroke=S * .035))
    for x in (.29, .71): c.drawRoundRect(skia.Rect.MakeXYWH(S * x - S * .045, S * .36, S * .09, S * .14), S * .04, S * .04, paint(rgb(a)))
    return s.makeImageSnapshot()

def cover(c, i, cx, cy, w, radius=18, alpha=1.0, shadow=True, h=None, img=None):
    h = w if h is None else h
    rect = skia.Rect.MakeXYWH(cx - w / 2, cy - h / 2, w, h)
    if shadow: c.drawRoundRect(rect.makeOffset(0, w * .07), radius, radius, paint(black(.5 * alpha), blur=w * .07))
    c.save(); c.clipRRect(skia.RRect.MakeRectXY(rect, radius, radius), True)
    c.drawImageRect(img or art(i), rect, SAMP, paint(white(alpha))); c.restore()

def project(cx, cy, w, h, ry=0.0, rx=0.0, z=0.0, f=1100.0):
    """Corners of a card rotated in 3D, projected with perspective."""
    pts = []
    for x, y in ((-w/2, -h/2), (w/2, -h/2), (w/2, h/2), (-w/2, h/2)):
        X, Z = x * math.cos(ry), x * math.sin(ry)
        Y, Z = y * math.cos(rx) - Z * math.sin(rx), y * math.sin(rx) + Z * math.cos(rx)
        k = f / (f + Z + z)
        pts.append(skia.Point(cx + X * k, cy + Y * k))
    return pts

def quad(c, img, pts, alpha=1.0, shade=0.0):
    S = img.width()
    m = skia.Matrix()
    m.setPolyToPoly([skia.Point(0, 0), skia.Point(S, 0), skia.Point(S, S), skia.Point(0, S)], pts)
    c.save(); c.concat(m)
    c.drawImage(img, 0, 0, SAMP, paint(white(alpha)))
    if shade: c.drawRect(skia.Rect(0, 0, S, S), paint(black(shade * alpha)))
    c.restore()

# ───────────────────────── effects ─────────────────────────
def shockwave(c, t, at, cx, cy, color=0xFFFFFF):
    for k in range(3):
        p = win(t, at + k * .09, 1.0)
        if 0 < p < 1:
            c.drawCircle(cx, cy, 40 + out3(p) * 720, paint(rgb(color, (1 - p) ** 2 * .8), stroke=26 * (1 - p) + 1, blur=3))
    f = win(t, at, .35)
    if 0 < f < 1:
        c.drawPaint(paint(white(.55 * (1 - f) ** 3)))

def confetti(c, t, at, cx, cy, colors, n=130, seed=4):
    """Three depth layers: near pieces are big, fast and soft; far ones small and dim."""
    u = t - at
    if u < 0 or u > 2.6: return
    r = random.Random(seed)
    for i in range(n):
        ang, sp, z, spin = r.random() * math.tau, .35 + r.random(), r.random(), r.random() * math.tau
        drag = (1 - math.exp(-u * 3)) / 3
        x = cx + math.cos(ang) * sp * 1500 * drag * (.5 + z)
        y = cy + math.sin(ang) * sp * 1500 * drag * (.5 + z) - 120 * drag + 190 * u * u * (.4 + z)
        a = clamp((2.6 - u) / 1.0) * (.35 + .65 * z)
        s = 5 + 17 * z * z
        c.save(); c.translate(x, y); c.rotate(math.degrees(spin + u * (3 + 6 * z)))
        c.scale(1, abs(math.cos(u * 7 + spin)) * .9 + .1)     # tumbling in 3D
        c.drawRoundRect(skia.Rect(-s, -s * .45, s, s * .45), 2, 2, paint(rgb(colors[i % len(colors)], a), blur=3 if z > .85 else 0))
        c.restore()

def shake(c, t, at, amp=16):
    u = t - at
    if 0 <= u < .5:
        k = math.exp(-u * 9) * amp
        c.translate(math.sin(u * 90) * k, math.cos(u * 77) * k * .7)

# ───────────────────────── cards ─────────────────────────
def c_opener(c, t):
    R = 1.2
    backdrop(c, [0x1B0B3A, 0xE5245F, 0x5A2BD8, 0xFF8A3D], t, beat(t, R))
    # A tunnel of covers flying past the camera in real depth.
    items = []
    r = random.Random(11)
    for i in range(46):
        ang, rad, z0 = r.random() * math.tau, 330 + r.random() * 340, r.random() * 3200
        speed = 420 + 2600 * math.exp(-t * 2.2) + 900 * beat(t, R) * .15
        travel = 420 * t + 2600 / 2.2 * (1 - math.exp(-t * 2.2))
        z = (z0 - travel) % 3200 - 500
        items.append((z, i, ang, rad))
    for z, i, ang, rad in sorted(items, reverse=True):
        k = 800 / (800 + z)
        if k > 2.6 or k <= 0: continue
        x, y = W/2 + math.cos(ang) * rad * k, 650 + math.sin(ang) * rad * 1.5 * k
        a = clamp((2700 - z) / 900) * clamp((z + 420) / 200) * win(t, 0, .4) * .85
        cover(c, i, x, y, 190 * k, 14 * k, a, shadow=False)
    c.drawCircle(W/2, 640, 390, paint(black(.62), blur=120))
    setup_line(c, t, "This was your", "year in sound.")
    c.save(); shake(c, t, R)
    size = 252
    x = W/2 - tw("2026", size) / 2
    for i, ch in enumerate("2026"):
        st = R - .55 + i * .14
        p = spring(t - st, 1.9, .5)
        if t > st:
            gw = tw(ch, size)
            path = skia.Path()
            gl = font(size).textToGlyphs(ch)
            path = font(size).getPath(gl[0]); path.offset(x, 750)
            c.save(); c.translate(x + gw/2, 650); s = lerp(3.4, 1, p); c.scale(s, s); c.rotate((1 - p) * (-25 if i % 2 else 25)); c.translate(-(x + gw/2), -650)
            a = win(t, st, .12)
            c.drawPath(path, paint(black(.55 * a), blur=18))
            # Living gradient sweeping through the digits.
            off = (t * 320) % 900
            sh = skia.GradientShader.MakeLinear([(off - 900, 400), (off, 900)], [white(), rgb(0xFFD1E3), rgb(0xFFB25C), white()], None, skia.TileMode.kRepeat)
            c.drawPath(path, skia.Paint(AntiAlias=True, Shader=sh, Alphaf=a))
            c.restore()
        x += tw(ch, size)
    c.restore()
    shockwave(c, t, R, W/2, 650)
    confetti(c, t, R, W/2, 650, [0xFF4E8A, 0xFFB25C, 0x8E6BFF, 0xFFFFFF])
    glyphs_up(c, "Let's play it back.", W/2, 1040, 40, t, R + .5, center=True, weight="medium", stagger=.02)

def c_minutes(c, t):
    R, LAND = 1.6, 3.5
    backdrop(c, [0x03142E, 0x0067A5, 0x00B8A9, 0x3C1E8F], t, beat(t, R))
    # Minutes as particles: loose dust that is pulled into a ring as the number counts.
    r = random.Random(5)
    pull = io3(win(t, R - .2, LAND - R + .2))
    for i in range(1100):
        a0, rr, ph, z = r.random() * math.tau, r.random(), r.random() * math.tau, r.random()
        sx, sy = r.random() * W, r.random() * H
        ang = a0 + t * (.25 + .35 * z)
        wave_ = math.sin(ang * 8 - t * 6) * 26 * beat(t, R)
        rad = 270 + (rr - .5) ** 3 * 480 + wave_ + 90 * math.sin(win(t, LAND, .6) * math.pi) * (.4 + z)
        x = lerp(sx + math.sin(t * .7 + ph) * 30, W/2 + math.cos(ang) * rad, pull)
        y = lerp(sy + math.cos(t * .6 + ph) * 30, 650 + math.sin(ang) * rad, pull)
        col = [0x7CF7E4, 0x6FB6FF, 0xFFFFFF, 0xA98BFF][i % 4]
        c.drawCircle(x, y, 1.2 + 3.2 * z * z, paint(rgb(col, .25 + .7 * z)))
    setup_line(c, t, "You spent", "a lot of time here.")
    # Odometer: each column is a reel that rolls and settles with its own spring.
    digits, size = "48213", 172
    cell = tw("0", size) * 1.02
    total = cell * 5 + 44
    x = W/2 - total/2
    c.save(); shake(c, t, LAND, 12)
    punch = 1 + .10 * math.sin(win(t, LAND, .4) * math.pi)
    c.translate(W/2, 640); c.scale(punch, punch); c.translate(-W/2, -640)
    appear = win(t, R - .3, .3)
    for i, d in enumerate(digits):
        if i == 2:
            text(c, ",", x + 4, 700, size, white(appear)); x += 44
        settle = LAND - (4 - i) * .13
        def pos(u):
            p = win(u, R - .2, settle - R + .2)
            return (int(d) + 10 * (2 + i)) * (1 - (1 - p) ** 4)
        v = pos(t); speed = abs(pos(t) - pos(t - 1/FPS))
        c.save(); c.clipRect(skia.Rect(x - 6, 530, x + cell + 6, 730))
        n = 10 if speed > .12 else 1
        for m in range(n):                                  # motion blur by sub-frame sampling
            vv = v - speed * m / n
            frac = vv - math.floor(vv)
            for k in (0, 1):
                ch = str((int(math.floor(vv)) + k) % 10)
                text(c, ch, x + cell/2, 700 + (k - frac) * 205, size, white(appear * (1 if n == 1 else .17)), center=True)
        c.restore(); x += cell
    c.restore()
    glyphs_up(c, "minutes", W/2, 800, 72, t, R + .25, color=0x7CF7E4, center=True)
    shockwave(c, t, LAND, W/2, 650, 0x7CF7E4)
    confetti(c, t, LAND, W/2, 640, [0x7CF7E4, 0x6FB6FF, 0xFFFFFF], 110)
    glyphs_up(c, "That's 33.5 days of music.", W/2, 1090, 40, t, LAND + .4, center=True, weight="semibold", stagger=.018)

def c_clock(c, t):
    R = 1.6
    backdrop(c, [0x05061C, 0x2A1470, 0x6D2BD9, 0x0B4F8A], t, beat(t, R))
    r = random.Random(9)
    for i in range(130):
        x, y, z, ph = r.random() * W, r.random() * H, r.random(), r.random() * math.tau
        c.drawCircle((x + t * 8 * z) % W, y, .8 + 2 * z, paint(white((.25 + .5 * z) * (.6 + .4 * math.sin(t * 3 + ph)))))
    setup_line(c, t, "Your listening", "has a rhythm.")
    hours = [.78,.62,.40,.20,.08,.05,.08,.15,.22,.25,.24,.30,.34,.30,.28,.32,.38,.45,.52,.60,.68,.80,.92,1.0]
    cx, cy, inner, outer = W/2, 650, 122, 262
    def pt(h, rad):
        a = h / 24 * math.tau - math.pi/2
        return (cx + math.cos(a) * rad, cy + math.sin(a) * rad)
    # A liquid polar blob instead of 24 separate sticks.
    def blob(scale, phase):
        pts = []
        for k in range(144):
            h = k / 6
            i = int(h) % 24; f = h - int(h); f = f * f * (3 - 2 * f)
            v = lerp(hours[i], hours[(i + 1) % 24], f)
            g = spring(t - .25 - (k / 144) * .7, 1.7, .48)
            wob = math.sin(k * .35 + t * 5 + phase) * (3 + 14 * beat(t, R))
            pts.append(pt(h, inner + ((outer - inner) * v * scale + wob) * g))
        p = skia.Path(); p.moveTo(*pts[0])
        for x, y in pts[1:]: p.lineTo(x, y)
        p.close(); return p
    for scale, ph, col, a in ((1.12, 2.0, 0x3FD6FF, .22), (1.0, 0.0, 0xB56BFF, .85)):
        path = blob(scale, ph)
        sh = skia.GradientShader.MakeRadial((cx, cy), outer, [rgb(0x3D1E9E, a), rgb(col, a), rgb(0xFF7AC6, a)], [.35, .72, 1.0])
        c.drawPath(path, paint(rgb(col, a * .6), blur=26))
        c.drawPath(path, skia.Paint(AntiAlias=True, Shader=sh))
        c.drawPath(path, paint(white(.55 * a), stroke=2))
    for h in range(24):
        c.drawCircle(*pt(h, 290), 4 if h % 6 == 0 else 2, paint(white(.7 * win(t, .3 + h * .03, .2))))
    for h, lab in ((0, "12a"), (6, "6a"), (12, "12p"), (18, "6p")):
        x, y = pt(h, 320); text(c, lab, x, y + 8, 24, white(.6 * win(t, .6, .3)), "semibold", True)
    # Comet sweeps once round the dial and locks on the peak hour exactly at the reveal.
    ang = lerp(0, 24 + 23, io3(win(t, .3, R - .3)))
    for k in range(22):
        x, y = pt(ang - k * .22 * (1 - win(t, R - .15, .3)), 290)
        c.drawCircle(x, y, 13 - k * .5, paint(rgb(0xFFE08A, (1 - k / 22) * win(t, .3, .2)), blur=3))
    c.drawCircle(cx, cy, 104, paint(rgb(0x0A0826, .92)))
    s = spring(t - R, 2.2, .45)
    if t > R:
        c.save(); c.translate(cx, cy); k = lerp(2.6, 1, s) * (1 + .04 * beat(t, R)); c.scale(k, k)
        text(c, "11 PM", 0, 20, 62, white(win(t, R, .1)), center=True); c.restore()
    shockwave(c, t, R, cx, cy, 0xFFE08A)
    if t > R:
        px, py = pt(23, 290)
        c.drawCircle(px, py, 24 + 10 * beat(t, R), paint(rgb(0xFFE08A, .6), blur=14))
        c.drawCircle(px, py, 12, paint(rgb(0xFFF1C2)))
    glyphs_up(c, "Night Owl", W/2, 1100, 104, t, R + .55, color=0xD7B8FF, center=True, stagger=.05)
    glyphs_up(c, "The quiet hours were yours.", W/2, 1160, 34, t, R + 1.0, center=True, weight="medium", stagger=.015)

ARTISTS = ["Mara Vale", "Kofi Lumen", "The Night Ferries", "Aya Sol", "Juno Park"]
ART_OF = [0, 3, 6, 2, 9]

def c_artist(c, t):
    R = 3.4
    backdrop(c, [0x2A0630, 0xFF2D6F, 0x6B1FA8, 0x12063A], t, beat(t, R))
    setup_line(c, t, "One artist", "owned your year.")
    # Countdown: cards fly from deep space, pause in focus, then whip past the lens.
    for n, rank in enumerate((5, 4, 3, 2)):
        u = t - (.55 + n * .62)
        if not 0 < u < .9: continue
        z = lerp(2600, 0, out3(win(u, 0, .38))) - 850 * win(u, .55, .35) ** 2
        ry = lerp(1.1, 0, out3(win(u, 0, .42))) - .9 * win(u, .55, .35)
        a = win(u, 0, .12) * (1 - win(u, .68, .2))
        x = W/2 - 700 * win(u, .55, .35) ** 2
        quad(c, portrait(ART_OF[rank - 1]), project(x, 620, 390, 390, ry=ry, z=z), a)
        text(c, f"#{rank}", x, 920, 84, white(a), center=True)
        text(c, ARTISTS[rank - 1], x, 985, 44, white(a * .9), "semibold", True)
    # Charge-up: light collects into the centre just before the hit.
    ch = win(t, 2.9, .5)
    if 0 < ch < 1:
        r = random.Random(2)
        for i in range(90):
            a, d = r.random() * math.tau, 180 + r.random() * 500
            p = clamp(ch * 1.5 - r.random() * .5)
            d1, d2 = d * (1 - p ** 2), d * (1 - max(0, p - .09) ** 2)
            c.drawLine(W/2 + math.cos(a) * d1, 620 + math.sin(a) * d1, W/2 + math.cos(a) * d2, 620 + math.sin(a) * d2, paint(white(p), stroke=3))
        c.drawCircle(W/2, 620, 90 * ch, paint(white(ch), blur=40))
    if t < R: return
    c.save(); shake(c, t, R, 22)
    p = spring(t - R, 1.8, .46); b = beat(t, R)
    # Sunburst and a circular spectrum, both driven by the beat.
    c.save(); c.translate(W/2, 620); c.rotate(t * 14)
    for i in range(16):
        path = skia.Path(); path.moveTo(0, 0); a = i / 16 * math.tau
        path.lineTo(math.cos(a - .07) * 900, math.sin(a - .07) * 900); path.lineTo(math.cos(a + .07) * 900, math.sin(a + .07) * 900); path.close()
        c.drawPath(path, paint(white((.045 + .05 * b) * win(t, R, .4))))
    c.restore()
    for i in range(88):
        a = i / 88 * math.tau - math.pi/2
        v = abs(math.sin(i * 1.7 + t * 7) * math.sin(i * .41 - t * 3))
        L = (12 + 78 * v * (.35 + b)) * min(p, 1)
        r0 = 225 * p
        c.drawLine(W/2 + math.cos(a) * r0, 620 + math.sin(a) * r0, W/2 + math.cos(a) * (r0 + L), 620 + math.sin(a) * (r0 + L), paint(rgb(0xFF9CC2 if i % 2 else 0xFFFFFF, .85), stroke=6))
    d = 400 * lerp(.2, 1, p) * (1 + .035 * b)
    c.drawCircle(W/2, 620, d * .56, paint(rgb(0xFF2D6F, .7), blur=50))
    cover(c, 0, W/2, 620, d, d/2, img=portrait(0))
    c.drawCircle(W/2, 620, d/2, paint(white(.9), stroke=5))
    c.restore()
    glyphs_up(c, "Mara Vale", W/2, 1055, 116, t, R + .35, center=True, stagger=.05)
    glyphs_up(c, "6,904 minutes together", W/2, 1125, 38, t, R + .9, color=0xFFB3CE, center=True, weight="semibold", stagger=.015)
    shockwave(c, t, R, W/2, 620, 0xFF9CC2)
    confetti(c, t, R + .05, W/2, 620, [0xFF2D6F, 0xFFC0D6, 0x9B6BFF, 0xFFFFFF], 160)

def vinyl(c, cx, cy, r, angle, label):
    c.drawCircle(cx, cy + 16, r, paint(black(.55), blur=24))
    c.drawCircle(cx, cy, r, paint(rgb(0x0B0B0F)))
    k = r * .45
    while k < r - 6:
        c.drawCircle(cx, cy, k, paint(white(.07), stroke=1.2)); k += 7
    sh = skia.GradientShader.MakeSweep(cx, cy, [white(0), white(.22), white(0), white(0), white(.22), white(0), white(0)])
    c.drawCircle(cx, cy, r, skia.Paint(AntiAlias=True, Shader=sh))
    c.save(); c.rotate(angle, cx, cy); cover(c, label, cx, cy, r * .76, r * .38, shadow=False); c.restore()
    c.drawCircle(cx, cy, 7, paint(rgb(0x111111)))

def c_song(c, t):
    R = 3.0
    backdrop(c, [0x04222B, 0x00B3A4, 0x1E4FD8, 0x5A1486], t, beat(t, R))
    setup_line(c, t, "And the song you", "couldn't let go of?")
    b = beat(t, R)
    cy = 600
    if t < R:
        # The sleeve spins up faster and faster: the back is a mystery, the front is revealed on the hit.
        u = win(t, .5, R - .5)
        ry = 5 * math.pi * u ** 2.6
        z = lerp(900, 0, out3(win(t, .2, .8)))
        pts = project(W/2, cy + math.sin(t * 3) * 10, 430, 430, ry=ry, rx=math.sin(t * 2.1) * .12, z=z)
        a = win(t, .2, .3)
        for k in range(3, 0, -1):
            c.drawCircle(W/2, cy, 260 + k * 45 - 190 * u, paint(rgb(0x6FF5E6, .18 * u), stroke=3))
        s = skia.Surface(420, 420); sc = s.getCanvas()
        sc.drawPaint(skia.Paint(Shader=skia.GradientShader.MakeLinear([(0, 0), (420, 420)], [rgb(0x25404C), rgb(0x0C1420)])))
        sc.drawRect(skia.Rect(10, 10, 410, 410), paint(white(.35), stroke=3))
        sc.drawString("?", 210 - tw("?", 220)/2, 290, font(220), paint(white(.9)))
        quad(c, s.makeImageSnapshot(), pts, a)
    else:
        u = t - R
        p = spring(u, 1.7, .5)
        slide = spring(u - .35, 1.3, .72)
        c.save(); shake(c, t, R, 18)
        vinyl(c, W/2 + 150 * slide, cy, 208 * (1 + .02 * b), u * 200, 1)
        x = W/2 - 95 * slide
        pts = project(x, cy, 430 * (1 + .025 * b), 430 * (1 + .025 * b), ry=(1 - p) * 1.55, rx=math.sin(t * 1.4) * .08, z=lerp(-250, 0, p))
        c.drawCircle(x, cy, 230, paint(rgb(0x2BF0D8, .45 + .3 * b), blur=80))
        quad(c, art(1), pts)
        # Specular glint travelling over the sleeve.
        g = win(u, .45, .7)
        if 0 < g < 1:
            path = skia.Path(); path.addPoly(pts, True)
            c.save(); c.clipPath(path, True)
            gx = lerp(x - 500, x + 500, io3(g))
            sh = skia.GradientShader.MakeLinear([(gx - 90, cy - 45), (gx + 90, cy + 45)], [white(0), white(.65), white(0)])
            c.drawPaint(skia.Paint(Shader=sh)); c.restore()
        c.restore()
    # Live spectrum under the sleeve.
    for i in range(48):
        v = abs(math.sin(i * .9 + t * 8) * math.sin(i * .23 - t * 4.3))
        hgt = 6 + 84 * v * (.3 + b) * win(t, R, .4)
        c.drawRoundRect(skia.Rect.MakeXYWH(58 + i * 12.7, 900 - hgt/2, 7, hgt), 4, 4, paint(rgb(0x7CF7E4, .9 * win(t, R - .1, .3))))
    if t > R:
        glyphs_up(c, "Glass Hours", W/2, 1055, 104, t, R + .3, center=True, stagger=.045)
        glyphs_up(c, "Kofi Lumen", W/2, 1115, 46, t, R + .7, color=0x7CF7E4, center=True, weight="semibold")
        glyphs_up(c, f"Played {int(212 * out3(win(t, R + 1.1, 1.0)))} times", W/2, 1175, 34, t, R + 1.1, center=True, weight="medium", stagger=.012)
    shockwave(c, t, R, W/2, cy, 0x7CF7E4)
    confetti(c, t, R + .03, W/2, cy, [0x2BF0D8, 0x5B8CFF, 0xD36BFF, 0xFFFFFF], 170, 8)

def c_months(c, t):
    R = 1.6
    backdrop(c, [0x1A0A05, 0xC2461B, 0x7A1E5C, 0xE39B22], t, beat(t, .6))
    setup_line(c, t, "Twelve months,", "twelve obsessions.")
    months = ["JAN","FEB","MAR","APR","MAY","JUN","JUL","AUG","SEP","OCT","NOV","DEC"]
    titles = ["Neon Tide","Glass Hours","Ember","Low Orbit","Salt & Sun","Velvet","Monsoon","Paper Moon","Wildfire","Jade","Afterglow","Static"]
    # Carousel with momentum: one detent per month, a small spring snap on each.
    def pos(u):
        x = clamp((u - .9) / 4.4) * 11
        i = math.floor(x); f = x - i
        return i + io3(f) * .7 + f * .3
    cur = pos(t)
    intro = spring(t - .25, 1.4, .65)
    order = sorted(range(12), key=lambda i: -abs(i - cur))
    for i in order:
        d = i - cur
        if abs(d) > 3.4: continue
        side = clamp(d, -1, 1)
        x = W/2 + side * 215 + (d - side) * 95 + (1 - intro) * 900
        ry = side * 1.0
        z = abs(side) * 260 + (abs(d) - abs(side)) * 60
        pts = project(x, 630, 390, 390, ry=ry, z=z)
        refl = project(x, 630 + 405, 390, 390, ry=ry, z=z)
        c.saveLayer(None, None)
        quad(c, art(i), [refl[3], refl[2], refl[1], refl[0]], .35)
        sh = skia.GradientShader.MakeLinear([(0, 830), (0, 1060)], [black(1), black(0)])
        c.drawRect(skia.Rect(0, 800, W, H), skia.Paint(Shader=sh, BlendMode=skia.BlendMode.kDstIn))
        c.restore()
        quad(c, art(i), pts, 1.0, shade=clamp(abs(d) * .28, 0, .7))
    i = int(round(cur)); near = 1 - min(1, abs(cur - i) * 2.4)
    c.save(); c.translate(W/2, 360); k = 1 + .12 * near; c.scale(k, k)
    text(c, months[i], 0, 20, 92, rgb(0xFFD08A, intro), center=True); c.restore()
    text(c, titles[i], W/2, 1115, 56, white(.35 + .65 * near), center=True)
    # Year timeline.
    for m in range(12):
        x = 82 + m * 50.5
        on = clamp(1 - abs(cur - m))
        c.drawRoundRect(skia.Rect.MakeXYWH(x - 5, 1180 - 8 - 22 * on, 10, 16 + 44 * on), 5, 5, paint(white(.3 + .7 * on) if m > cur + .5 else rgb(0xFFD08A, .5 + .5 * on)))

CARDS = [("1_opener", c_opener, 1.2), ("2_minutes", c_minutes, 1.6), ("3_clock", c_clock, 1.6),
         ("4_artist_reveal", c_artist, 3.4), ("5_song_reveal", c_song, 3.0), ("6_months", c_months, 1.6)]

# ───────────────────────── chrome, frames, transitions ─────────────────────────
def chrome(c, idx, p):
    n = len(CARDS); seg = (W - 80 - (n - 1) * 8) / n
    for i in range(n):
        x = 40 + i * (seg + 8)
        c.drawRoundRect(skia.Rect.MakeXYWH(x, 52, seg, 6), 3, 3, paint(white(.28)))
        f = 1 if i < idx else (p if i == idx else 0)
        if f: c.drawRoundRect(skia.Rect.MakeXYWH(x, 52, seg * f, 6), 3, 3, paint(white()))
    text(c, "Replay 26", 40, 108, 30, weight="bold")
    text(c, "BitChord", W - 40 - tw("BitChord", 30, "bold"), 108, 30, white(.9), "bold")

def card_image(i, t):
    s = skia.Surface(W, H); c = s.getCanvas(); c.clear(black())
    CARDS[i][1](c, t)
    return s.makeImageSnapshot()

STEP = DUR - TRANS
REEL = STEP * len(CARDS) + TRANS

def reel_frame(c, T):
    i = min(int(T / STEP), len(CARDS) - 1); t = T - i * STEP
    if i > 0 and t < TRANS:
        p = io3(t / TRANS)
        prev = card_image(i - 1, STEP + t)          # outgoing card keeps its own real time
        nxt = card_image(i, t)
        # Outgoing pushes into the lens; incoming opens through a growing portal.
        c.save(); c.translate(W/2, H/2); c.scale(1 + .35 * p, 1 + .35 * p); c.translate(-W/2, -H/2)
        c.drawImage(prev, 0, 0, SAMP); c.restore()
        rad = p * 800
        c.save(); clip = skia.Path(); clip.addCircle(W/2, 630, rad); c.clipPath(clip, True)
        c.translate(W/2, 630); k = lerp(.82, 1, p); c.scale(k, k); c.translate(-W/2, -630)
        c.drawPaint(paint(black())); c.drawImage(nxt, 0, 0, SAMP); c.restore()
        c.drawCircle(W/2, 630, rad, paint(white((1 - p) * .9), stroke=22 * (1 - p) + 2, blur=6))
    else:
        c.drawImage(card_image(i, t), 0, 0, SAMP)
    chrome(c, i, clamp(t / STEP))

def single_frame(i):
    def f(c, t):
        CARDS[i][1](c, t); chrome(c, i, t / DUR)
    return f

# ───────────────────────── sound (synthesised, so the sync is audible) ─────────────────────────
SR = 44100
def track(reveal, dur=DUR, root=55.0):
    n = int(SR * dur); t = np.arange(n) / SR; rng = np.random.default_rng(1)
    pad = sum(np.sin(2 * np.pi * root * m * t) for m in (2, 3, 4.0, 5.04)) * .035
    out = pad * np.minimum(1, t / .5)
    rise = np.clip((t - (reveal - 1.0)) / 1.0, 0, 1) * (t < reveal)
    out += rng.standard_normal(n) * rise**3 * .09 + np.sin(2*np.pi*np.cumsum(200 + 900 * rise**2) / SR) * rise**2 * .08
    u = t - reveal; on = u >= 0
    k = np.where(on, u % .5, 0)
    out += on * np.sin(2*np.pi*(48*k + 60*(1 - np.exp(-k*30))/30)) * np.exp(-k*9) * .55
    h = np.where(on, (u + .25) % .5, 0)
    out += on * rng.standard_normal(n) * np.exp(-h*60) * .05
    notes = np.array([4, 5, 6, 8, 6, 5])
    step = np.floor(np.clip(u, 0, None) / .25).astype(int)
    s = np.clip(u, 0, None) % .25
    out += on * np.sin(2*np.pi*root*notes[step % 6]*2*t) * np.exp(-s*14) * .10
    out += on * rng.standard_normal(n) * np.exp(-np.clip(u, 0, None)*5) * .18     # impact
    fade = np.minimum(1, (dur - t) / .4)
    return np.tanh(out * fade)

def write_wav(path, x):
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 30000).astype(np.int16).tobytes())

def reel_audio():
    x = np.zeros(int(SR * REEL) + 1)
    fade = int(SR * TRANS)
    for i, (_, _, rv) in enumerate(CARDS):
        a = track(rv, root=[55, 49, 46.25, 55, 61.74, 49][i])
        a[:fade] *= np.linspace(0, 1, fade)
        s = int(i * STEP * SR); x[s:s + len(a)] += a[:len(x) - s]
    return np.clip(x, -1, 1)

def encode(path, frame_fn, dur, audio, size=(W, H)):
    wav = path + ".wav"; write_wav(wav, audio)
    proc = subprocess.Popen([FF, "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", f"{size[0]}x{size[1]}", "-r", str(FPS), "-i", "-",
                             "-i", wav, "-c:v", "libx264", "-preset", "veryfast", "-crf", "21", "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "128k", "-shortest", "-movflags", "+faststart", path], stdin=subprocess.PIPE)
    surf = skia.Surface(*size)
    for f in range(round(dur * FPS)):
        c = surf.getCanvas(); c.clear(black())
        frame_fn(c, f / FPS)
        proc.stdin.write(surf.makeImageSnapshot().tobytes() if False else surf.toarray(colorType=skia.kRGBA_8888_ColorType).tobytes())
    proc.stdin.close(); assert proc.wait() == 0; os.remove(wav)
    print("done", path, flush=True)

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    what = sys.argv[1]
    if what == "stills":
        times = [float(x) for x in sys.argv[2:]] or [2.6, 4.4]
        sheet = skia.Surface(360 * len(CARDS), 640 * len(times)); sc = sheet.getCanvas()
        for i in range(len(CARDS)):
            for j, t in enumerate(times):
                s = skia.Surface(W, H); single_frame(i)(s.getCanvas(), t)
                sc.drawImageRect(s.makeImageSnapshot(), skia.Rect.MakeXYWH(i * 360, j * 640, 360, 640), SAMP)
        sheet.makeImageSnapshot().save("/tmp/sheet.png", skia.kPNG)
    elif what == "reel":
        encode(os.path.join(OUT, "replay_next_reel.mp4"), reel_frame, REEL, reel_audio())
    else:
        for a in sys.argv[1:]:
            i = int(a); name, _, rv = CARDS[i]
            encode(os.path.join(OUT, f"{name}.mp4"), single_frame(i), DUR, track(rv))

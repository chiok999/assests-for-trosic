"""The other seven cards. Same rules as render.py: every frame is a pure function of t."""
import math, random
import skia
from render import *

R = 1.6   # the app's revealAtMs for these cards

def glass(c, rect, radius=26, a=1.0, tint=0.10):
    rr = skia.RRect.MakeRectXY(rect, radius, radius)
    c.drawRRect(rr.makeOffset(0, 14), paint(black(.35 * a), blur=18))
    c.drawRRect(rr, paint(black(.28 * a)))
    sh = skia.GradientShader.MakeLinear([(rect.left(), rect.top()), (rect.right(), rect.bottom())],
                                        [white((tint + .10) * a), white(tint * .4 * a), white(tint * a)])
    c.drawRRect(rr, skia.Paint(AntiAlias=True, Shader=sh))
    c.drawRRect(rr, paint(white(.24 * a), stroke=1.5))

def fitted(c, s, x, y, size, maxw, color=None, weight="heavy", center=False):
    text(c, s, x, y, fit(s, size, maxw) if weight == "heavy" else size, color, weight, center)

# ───────────── 3. Busiest day: the year as a city, one tower per day ─────────────
MLEN = [31,28,31,30,31,30,31,31,30,31,30,31]
def day_heights():
    r = random.Random(21)
    return [[(r.random() ** 2.2) * (.55 + .45 * math.sin(m / 12 * math.pi)) if d < MLEN[m] else -1 for d in range(31)] for m in range(12)]
HEIGHTS = day_heights()

def c_busiest(c, t):
    backdrop(c, [0x06122E, 0x1D4ED8, 0x6D28D9, 0x0E7490], t, beat(t, R))
    setup_line(c, t, "One day went", "harder than the rest.")
    yaw = lerp(1.05, .62, out3(win(t, 0, 3.0))) + .05 * math.sin(t * .6)
    tilt, cell = .56, 19.5
    ca, sa = math.cos(yaw), math.sin(yaw)
    zoom = lerp(.82, 1.0, out3(win(t, 0, 2.0)))
    def P(x, y, z):
        X, Y = x * ca - y * sa, x * sa + y * ca
        return skia.Point(W/2 + X * zoom, 750 + (Y * tilt - z) * zoom)
    def poly(pts, p):
        path = skia.Path(); path.addPoly(pts, True); c.drawPath(path, p)
    BM, BD = 7, 13                                              # 14 August
    cells = [(m, d) for m in range(12) for d in range(31) if HEIGHTS[m][d] >= 0]
    def depth(md):
        x, y = (md[1] - 15) * cell, (md[0] - 5.5) * cell * 1.5
        return x * sa + y * ca
    hit = spring(t - R, 1.8, .42)
    for m, d in sorted(cells, key=depth):
        x, y = (d - 15) * cell, (m - 5.5) * cell * 1.5
        best = (m, d) == (BM, BD)
        grow = spring(t - .2 - m * .06 - d * .008, 1.7, .55)
        dist = math.hypot(d - BD, (m - BM) * 1.5)
        ring = math.exp(-((dist - (t - R) * 22) ** 2) / 6) if t > R else 0      # ripple through the city
        h = (8 + 100 * HEIGHTS[m][d]) * grow + 45 * ring
        if best: h = 80 * grow + 230 * hit + 8 * beat(t, R)
        w, dp = cell * .38, cell * .55
        q = [(x - w, y - dp), (x + w, y - dp), (x + w, y + dp), (x - w, y + dp)]
        top = [P(a, b, h) for a, b in q]
        base = [P(a, b, 0) for a, b in q]
        col = 0xFFD166 if best and t > R else [0x4F7DFF, 0x8B5CF6, 0x22D3EE][int(HEIGHTS[m][d] * 7) % 3]
        def shade(k): return skia.Color4f((col >> 16 & 255)/255*k, (col >> 8 & 255)/255*k, (col & 255)/255*k, 1).toColor()
        poly([top[3], top[2], base[2], base[3]], paint(shade(.45 + .3 * ring)))
        poly([top[1], top[2], base[2], base[1]], paint(shade(.62 + .3 * ring)))
        poly(top, paint(shade(1.0)))
        if best and t > R:
            tx, ty = (top[0].x() + top[2].x()) / 2, (top[0].y() + top[2].y()) / 2
            sh = skia.GradientShader.MakeLinear([(tx, ty), (tx, 320)], [rgb(0xFFD166, .85), rgb(0xFFD166, 0)])
            c.drawRect(skia.Rect(tx - 13, 320, tx + 13, ty), skia.Paint(Shader=sh, MaskFilter=skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, 9)))
            c.drawCircle(tx, ty, 26 + 10 * beat(t, R), paint(rgb(0xFFF1C2, .8), blur=18))
    if t > R:
        c.save(); shake(c, t, R)
        c.translate(W/2, 370); k = lerp(2.4, 1, spring(t - R, 2.2, .5)); c.scale(k, k)
        text(c, "14 August", 0, 20, 100, rgb(0xFFD166, win(t, R, .1)), center=True); c.restore()
        a = spring(t - R - .7, 1.8, .65)
        rect = skia.Rect.MakeXYWH(60, 1090 + (1 - a) * 240, 600, 120)
        glass(c, rect, 28)
        cover(c, 6, 130, rect.centerY(), 86, 14, shadow=False)
        text(c, f"{int(612 * out3(win(t, R + .7, 1.2)))} minutes", 196, rect.top() + 54, 40)
        text(c, "with Monsoon on repeat", 196, rect.top() + 94, 28, white(.75), "medium")
    shockwave(c, t, R, W/2, 600, 0xFFD166)
    confetti(c, t, R, W/2, 420, [0xFFD166, 0x22D3EE, 0x8B5CF6, 0xFFFFFF], 100, 12)

# ───────────── 5. Genres: glossy orbs that fly in and jostle ─────────────
GENRES = [("Indie Pop", 34, 0xFF4D8D, 360, 570, 190), ("Afrobeats", 24, 0xFF9F1C, 535, 850, 148),
          ("Electronic", 18, 0x3A86FF, 205, 880, 132), ("R&B", 14, 0x9B5DE5, 137, 345 + 40, 92), ("Amapiano", 10, 0x00BBA7, 360, 1080, 106)]

def c_genres(c, t):
    backdrop(c, [0x1F0A33, 0xB5179E, 0x3A0CA3, 0xF77F00], t, beat(t, R))
    # Giant outlined marquee of the top genre drifting behind everything.
    a = .16 * win(t, R, .5)
    if a > 0:
        for row in range(6):
            s = "INDIE POP  " * 4
            off = (t * 90 * (1 if row % 2 else -1)) % tw("INDIE POP  ", 120)
            c.drawString(s, -off - (200 if row % 2 else 0), 400 + row * 160, font(120), paint(white(a), stroke=2))
    order = [4, 3, 2, 1, 0]
    for n, i in enumerate(order):
        name, pct, col, tx, ty, rad = GENRES[i]
        st = R - .9 + n * .22 if i else R
        u = t - st
        if u <= 0: continue
        p = spring(u, 1.35, .5)
        ang = i * 2.4
        x = tx + (1 - p) * math.cos(ang) * 700 + math.sin(t * 1.3 + i) * 7
        y = ty + (1 - p) * math.sin(ang) * 900 + math.cos(t * 1.1 + i * 2) * 9
        squash = 1 + .09 * math.exp(-u * 3) * math.sin(u * 18)
        r = rad * (1 + .045 * beat(t, R) * (1 if i == 0 else .5))
        c.save(); c.translate(x, y); c.scale(squash, 2 - squash)
        c.drawCircle(0, 24, r, paint(black(.4), blur=30))
        def k(v): return skia.Color4f(min(1, (col >> 16 & 255)/255*v), min(1, (col >> 8 & 255)/255*v), min(1, (col & 255)/255*v), 1).toColor()
        sh = skia.GradientShader.MakeRadial((-r * .35, -r * .45), r * 1.7, [k(1.5), k(1.0), k(.35)], [0, .42, 1])
        c.drawCircle(0, 0, r, skia.Paint(AntiAlias=True, Shader=sh))
        c.drawOval(skia.Rect(-r * .55, -r * .86, r * .18, -r * .48), paint(white(.34), blur=r * .07))
        c.drawCircle(0, 0, r - 2, paint(white(.3), stroke=2))
        size = fit(name, r * .46, r * 1.62)
        text(c, name, 0, size * .15, size, center=True)
        text(c, f"{int(pct * out3(win(u, .2, 1.0)))}%", 0, size * .15 + r * .36, r * .27, white(.82), "bold", True)
        if i == 0:
            text(c, "#1", 0, -r * .34, 34, white(.9), center=True)
        c.restore()
    setup_line(c, t, "Your ears had", "a type.")
    shockwave(c, t, R, 360, 570, 0xFF9CC2)
    confetti(c, t, R, 360, 570, [0xFF4D8D, 0xFF9F1C, 0x3A86FF, 0xFFFFFF], 110, 14)

# ───────────── 7. Top artists: a podium ─────────────
def c_top_artists(c, t):
    backdrop(c, [0x14063A, 0xE11D74, 0x4C1D95, 0x0EA5E9], t, beat(t, R))
    # Stage spotlights sweeping.
    for i, x0 in enumerate((80, 360, 640)):
        ang = math.sin(t * (.9 + i * .2) + i * 2) * .28
        path = skia.Path(); path.moveTo(x0, 260)
        path.lineTo(x0 + math.sin(ang - .09) * 800, 260 + math.cos(ang - .09) * 800)
        path.lineTo(x0 + math.sin(ang + .09) * 800, 260 + math.cos(ang + .09) * 800); path.close()
        sh = skia.GradientShader.MakeLinear([(x0, 260), (x0, 960)], [white(.22 * win(t, .2, .6)), white(0)])
        c.drawPath(path, skia.Paint(AntiAlias=True, Shader=sh, MaskFilter=skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, 12)))
    setup_line(c, t, "Your top artists", "take the stage.")
    base = 930
    for rank, x, height, col, st in ((3, 578, 150, 0xCD7F4B, .55), (2, 142, 215, 0xC7D2E0, 1.0), (1, 360, 300, 0xFFC93C, R)):
        rise = spring(t - st + .25, 1.6, .6)
        top = base - height * rise
        rect = skia.Rect(x - 100, top, x + 100, base)
        sh = skia.GradientShader.MakeLinear([(0, top), (0, base)], [rgb(col, .95), rgb(col, .12)])
        if rise > 0:
            c.drawRoundRect(rect, 14, 14, skia.Paint(AntiAlias=True, Shader=sh))
            c.drawRect(skia.Rect(x - 100, top, x + 100, top + 5), paint(white(.8)))
            text(c, str(rank), x, top + 100, 96, white(.92 * rise), center=True)
        u = t - st
        if u <= 0: continue
        p = spring(u, 2.0, .42)
        d = 190 if rank == 1 else 160
        y = top - d/2 - 62 - (1 - p) * 520
        land = 1 + .12 * math.exp(-u * 5) * math.sin(u * 22)
        c.save(); c.translate(x, y); c.scale(land, 2 - land); c.translate(-x, -y)
        c.drawCircle(x, y, d * .55, paint(rgb(col, .55 + .3 * beat(t, R)), blur=34))
        cover(c, 0, x, y, d, d/2, img=portrait(ART_OF[rank - 1]))
        c.drawCircle(x, y, d/2, paint(rgb(col), stroke=6))
        c.restore()
        a = win(u, .15, .25)
        fitted(c, ARTISTS[rank - 1], x, top - 24, 30, 200, white(a), center=True)
        if rank == 1:                                    # crown drops on last
            cp = spring(u - .35, 2.2, .4)
            if u > .35:
                cy_ = y - d/2 - 26 - (1 - cp) * 300
                path = skia.Path()
                path.addPoly([skia.Point(x + a_, cy_ + b_) for a_, b_ in ((-52, 20), (-62, -32), (-26, -6), (0, -46), (26, -6), (62, -32), (52, 20))], True)
                c.drawPath(path, paint(rgb(0xFFC93C, .7), blur=14)); c.drawPath(path, paint(rgb(0xFFE08A)))
    for n, rank in enumerate((4, 5)):
        p = spring(t - R - .55 - n * .18, 1.8, .65)
        if p <= 0: continue
        rect = skia.Rect.MakeXYWH(52 + (1 - p) * 720, 975 + n * 112, 616, 96)
        glass(c, rect, 48)
        text(c, str(rank), rect.left() + 40, rect.top() + 62, 40, white(.8))
        cover(c, 0, rect.left() + 126, rect.centerY(), 74, 37, shadow=False, img=portrait(ART_OF[rank - 1]))
        text(c, ARTISTS[rank - 1], rect.left() + 184, rect.top() + 60, 34)
    shockwave(c, t, R, W/2, 520, 0xFFC93C)
    confetti(c, t, R + .1, W/2, 480, [0xFFC93C, 0xFF5C9A, 0x7DD3FC, 0xFFFFFF], 150, 15)

# ───────────── 9. Top songs (2 to 5): records dealt from a deck ─────────────
SONGS = [("Glass Hours", "Kofi Lumen", 212, 1), ("Neon Tide", "Mara Vale", 188, 0), ("Monsoon", "Aya Sol", 171, 6),
         ("Ember", "The Night Ferries", 154, 2), ("Velvet", "Juno Park", 139, 5)]

def c_top_songs(c, t):
    backdrop(c, [0x041F1E, 0x059669, 0x1E40AF, 0x7E22CE], t, beat(t, R))
    setup_line(c, t, "And right behind", "your number one.")
    b = beat(t, R)
    for n, (title, artist, plays, art_i) in enumerate(SONGS[1:]):
        st = .55 + n * .35
        u = t - st
        # Waiting cards sit in a deck at the bottom, then deal up into place.
        p = spring(u, 1.5, .62)
        deck = spring(t - .15 - n * .04, 1.6, .7)
        cy = lerp(1500 - 320 * deck + n * 10, 386 + n * 215, p)
        ry = lerp(0, 0, p) + math.sin(min(max(u, 0), 1) * math.pi) * (1.2 if n % 2 else -1.2)
        k = 1 + (.018 * b if u > .8 else 0)
        c.save(); c.translate(W/2, cy); c.scale(max(.2, math.cos(ry)) * k, k); c.rotate((1 - p) * (n - 1.5) * 7)
        rect = skia.Rect(-320, -96, 320, 96)
        c.drawRoundRect(rect, 30, 30, paint(rgb(0x0A1620, .72)))
        glass(c, rect, 30)
        if u > 0:
            slide = spring(u - .3, 1.3, .7)
            vinyl(c, -215 + 66 * slide, 0, 70, t * 160 + n * 40, art_i)
        cover(c, art_i, -224, 0, 150, 16)
        text(c, str(n + 2), 280, -28, 66, white(.35), center=True)
        text(c, title, -68, -28, 40)
        text(c, artist, -68, 10, 28, rgb(0x6EE7B7), "semibold")
        fill = out3(win(u, .35, 1.0))
        c.drawRoundRect(skia.Rect.MakeXYWH(-68, 36, 270, 10), 5, 5, paint(white(.16)))
        c.drawRoundRect(skia.Rect.MakeXYWH(-68, 36, max(1, 270 * plays / 212 * fill), 10), 5, 5, paint(rgb(0x6EE7B7)))
        text(c, f"{int(plays * fill)} plays", -68, 76, 24, white(.7), "medium")
        for j in range(5):
            h = 8 + 36 * abs(math.sin(t * 9 + j * 1.7 + n)) * (.35 + b)
            c.drawRoundRect(skia.Rect.MakeXYWH(240 + j * 13, 70 - h, 8, h), 4, 4, paint(rgb(0x6EE7B7, .9 * win(u, .4, .3))))
        c.restore()
    shockwave(c, t, R, W/2, 700, 0x6EE7B7)
    confetti(c, t, R + .1, W/2, 700, [0x6EE7B7, 0x60A5FA, 0xC084FC, 0xFFFFFF], 90, 16)

# ───────────── 10. Albums: a spinning ring that stops on your number one ─────────────
ALB = [("Low Orbit", "Mara Vale", 3), ("Glass Hours", "Kofi Lumen", 1), ("Paper Moon", "The Night Ferries", 7),
       ("Salt & Sun", "Aya Sol", 4), ("Afterglow", "Juno Park", 10)]

def c_albums(c, t):
    backdrop(c, [0x2B0B06, 0xD9480F, 0x9D174D, 0x312E81], t, beat(t, R))
    setup_line(c, t, "Albums you lived", "inside of.")
    spin = -3 * math.tau * (1 - out3(win(t, .1, R + .25)))
    wob = (1 - spring(t - R - .3, 1.6, .35)) * .10 if t > R + .3 else 0
    cy = 530
    # Floor glow and turntable rings.
    for k in range(3):
        c.drawOval(skia.Rect(W/2 - 300 + k*40, cy + 150 + k*8, W/2 + 300 - k*40, cy + 250 - k*8), paint(rgb(0xFFB067, .28 - k*.06), stroke=3))
    items = []
    for i in range(5):
        a = i / 5 * math.tau + spin + wob
        items.append((math.cos(a), i, a))
    enter_ = spring(t - .1, 1.4, .7)
    for front, i, a in sorted(items):
        x = W/2 + math.sin(a) * 255 * enter_
        z = (1 - front) * 330
        lift = spring(t - R, 1.8, .45) if i == 0 else 0
        size = 290 + 60 * lift + (8 * beat(t, R) if i == 0 else 0)
        pts = project(x, cy - 16 * (1 - front) - 14 * lift, size, size, ry=-math.sin(a) * .9, z=z - 60 * lift)
        if i == 0 and t > R:
            c.drawCircle(x, cy, 190, paint(rgb(0xFF8A4C, .6 + .3 * beat(t, R)), blur=60))
        quad(c, art(ALB[i][2]), pts, 1.0, shade=clamp((1 - front) * .34, 0, .68))
    p = spring(t - R - .25, 1.9, .6)
    if p > 0:
        glyphs_up(c, "Low Orbit", W/2, 822, 78, t, R + .25, center=True)
        text(c, "Mara Vale  ·  1,906 minutes", W/2, 866, 30, rgb(0xFFC59B, win(t, R + .5, .3)), "semibold", True)
    for n in range(1, 5):
        title, artist, art_i = ALB[n]
        q = spring(t - R - .45 - n * .14, 1.8, .66)
        if q <= 0: continue
        x = 44 + (n - 1) % 2 * 322
        y = 912 + (n - 1) // 2 * 160 + (1 - q) * 460
        rect = skia.Rect.MakeXYWH(x, y, 310, 142)
        glass(c, rect, 24)
        cover(c, art_i, x + 66, y + 71, 102, 12, shadow=False)
        text(c, str(n + 1), x + 130, y + 46, 30, rgb(0xFFC59B))
        text(c, title, x + 130, y + 84, fit(title, 28, 168))
        text(c, artist, x + 130, y + 114, min(20, 20 * 168 / tw(artist, 20, "medium")), white(.7), "medium")
    shockwave(c, t, R, W/2, cy, 0xFFB067)
    confetti(c, t, R + .05, W/2, cy, [0xFFB067, 0xFF5C9A, 0xFFE08A, 0xFFFFFF], 110, 17)

# ───────────── 12. Discovery: warp speed ─────────────
def c_discovery(c, t):
    backdrop(c, [0x02030F, 0x1E1B8F, 0x0891B2, 0x6B21A8], t, beat(t, R))
    # Stars stretch into streaks while travelling fast, then settle to points.
    def travel(u): return 160 * u + 2800 / 1.5 * (1 - math.exp(-max(u, 0) * 1.5)) + 500 * out3(win(u, R - .25, .6))
    r = random.Random(31)
    cx, cy = W/2, 690
    for i in range(330):
        ang, rad, z0 = r.random() * math.tau, 60 + r.random() * 700, r.random() * 2000
        z = (z0 - travel(t)) % 2000 + 40
        z2 = z + max(4, (travel(t) - travel(t - .06)) * 1.1)
        k, k2 = 260 / z, 260 / z2
        if k > 6: continue
        col = [0xFFFFFF, 0x9BE8FF, 0xC9B6FF][i % 3]
        c.drawLine(cx + math.cos(ang) * rad * k2, cy + math.sin(ang) * rad * k2, cx + math.cos(ang) * rad * k, cy + math.sin(ang) * rad * k,
                   paint(rgb(col, clamp((2000 - z) / 900)), stroke=1 + min(4, k * 1.4)))
    # Newly found covers hurtle past.
    for i in range(12):
        ang, z0 = i * 2.399, i * 170
        z = (z0 - travel(t) * .55) % 2040 - 300
        k = 700 / (700 + z)
        if k <= 0 or k > 2.2: continue
        cover(c, i, cx + math.cos(ang) * 390 * k, cy + math.sin(ang) * 640 * k, 130 * k, 12 * k,
              clamp((1700 - z) / 700) * clamp((z + 280) / 200) * .9, shadow=False)
    setup_line(c, t, "You went", "exploring.")
    for n, (num, word, col) in enumerate(((1284, "different songs", 0x7DF9FF), (312, "artists", 0xC4A8FF), (476, "albums", 0xFF9BD2))):
        st = R + n * .55
        p = spring(t - st, 1.9, .52)
        if t <= st: continue
        y = 400 + n * 270
        c.save(); c.translate(W/2, y); k = lerp(.15, 1, p) * (1 + .025 * beat(t, R)); c.scale(k, k)
        rect = skia.Rect(-290, -110, 290, 120)
        glass(c, rect, 46, win(t, st, .2))
        c.drawRoundRect(rect, 46, 46, paint(rgb(col, .55 * math.exp(-(t - st) * 2.5) + .2), stroke=4))
        s = f"{int(num * out3(win(t, st, 1.2))):,}"
        text(c, s, 0, 34, 138, rgb(col), center=True)
        text(c, word, 0, 88, 34, white(.9), "semibold", True)
        c.restore()
        shockwave(c, t, st, W/2, y, col) if n == 0 else None
    confetti(c, t, R + 1.1, W/2, 940, [0x7DF9FF, 0xC4A8FF, 0xFF9BD2, 0xFFFFFF], 90, 18)

# ───────────── 13. Summary: a holographic collector's poster ─────────────
def poster(t):
    PW, PH = 640, 1040
    s = skia.Surface(PW, PH); c = s.getCanvas()
    rr = skia.RRect.MakeRectXY(skia.Rect(0, 0, PW, PH), 40, 40)
    c.clipRRect(rr, True)
    sh = skia.GradientShader.MakeLinear([(0, 0), (PW, PH)], [rgb(0x2A0E55), rgb(0x8A1253), rgb(0x0F172A)])
    c.drawPaint(skia.Paint(Shader=sh))
    for k in range(10):
        c.drawCircle(PW * .92, PH * .06, 60 + k * 46, paint(white(.055), stroke=14))
    def arrive(st): return spring(t - st, 1.9, .65)
    p = arrive(.55)
    c.save(); c.translate(130, 145); c.scale(max(0, p), max(0, p))
    cover(c, 0, 0, 0, 180, 90, img=portrait(0)); c.drawCircle(0, 0, 90, paint(rgb(0xFFC93C), stroke=6)); c.restore()
    glyphs_up(c, "My 2026", 252, 138, 82, t, .7)
    glyphs_up(c, "in sound", 252, 214, 70, t, .9, color=0xFF9BD2)
    for col, (head, names, x, st) in enumerate((("Top artists", ARTISTS, 36, 1.15), ("Top songs", [s_[0] for s_ in SONGS], 338, 1.3))):
        text(c, head, x, 322, 27, white(.65 * win(t, st, .3)), "bold")
        for i, name in enumerate(names):
            q = arrive(st + .1 + i * .11)
            if q <= 0: continue
            y = 378 + i * 62 + (1 - q) * 40
            a = clamp(q)
            text(c, str(i + 1), x, y, 30, rgb(0xFF9BD2, a))
            text(c, name, x + 30, y, fit(name, 30, 238), white(a))
    for i, art_i in enumerate((1, 0, 6, 2, 5)):
        q = arrive(1.9 + i * .08)
        if q > 0: cover(c, art_i, 92 + i * 114, 732 + (1 - q) * 120, 104, 14, clamp(q))
    c.drawRect(skia.Rect(36, 818, PW - 36, 820), paint(white(.22 * win(t, 2.0, .4))))
    a = win(t, 2.1, .3)
    text(c, "Minutes", 36, 872, 27, white(.65 * a), "bold")
    text(c, f"{int(48213 * out3(win(t, 2.1, 1.2))):,}", 36, 942, 68, white(a))
    text(c, "Top genre", 338, 872, 27, white(.65 * a), "bold")
    text(c, "Indie Pop", 338, 942, 58, white(a))
    text(c, "Night Owl  ·  BitChord Replay 26", PW/2, 1006, 26, white(.6 * a), "semibold", True)
    return s.makeImageSnapshot()

def c_summary(c, t):
    backdrop(c, [0x12062E, 0xDB2777, 0x6D28D9, 0x0E7490], t, beat(t, R))
    img = poster(t)
    p = spring(t - .1, 1.2, .6)
    settle = 1 - io3(win(t, 3.6, 1.2))              # ends dead flat, ready to share
    ry = (1 - p) * 2.6 + math.sin(t * 1.7) * .16 * settle
    rx = math.sin(t * 1.25 + 1) * .08 * settle
    cx, cy, pw, ph = W/2, 682, 600, 975
    pts = project(cx, cy, pw, ph, ry=ry, rx=rx, z=(1 - p) * 700, f=1500)
    path = skia.Path(); path.addPoly(pts, True)
    c.drawPath(path, paint(rgb(0xFF5CB0, .55 + .3 * beat(t, R)), blur=44))
    m = skia.Matrix()
    m.setPolyToPoly([skia.Point(0, 0), skia.Point(640, 0), skia.Point(640, 1040), skia.Point(0, 1040)], pts)
    c.save(); c.concat(m); c.drawImage(img, 0, 0, SAMP); c.restore()
    # Holographic foil: a rainbow band that follows the tilt.
    foil = win(t, 1.0, .4) * settle
    if foil > 0:
        c.save(); c.clipPath(path, True)
        g = W/2 + math.sin(t * 1.7) * 520
        sh = skia.GradientShader.MakeLinear([(g - 240, 400), (g + 240, 900)],
              [white(0), rgb(0x5EEAD4, .20 * foil), rgb(0xFDE68A, .28 * foil), rgb(0xF0ABFC, .20 * foil), white(0)])
        c.drawPaint(skia.Paint(Shader=sh, BlendMode=skia.BlendMode.kScreen)); c.restore()
    c.drawPath(path, paint(white(.45), stroke=2.5))
    confetti(c, t, R, W/2, 300, [0xFF5CB0, 0xFDE68A, 0x5EEAD4, 0xFFFFFF], 170, 19)
    confetti(c, t, R + .5, W/2, 500, [0xC4B5FD, 0xFDE68A, 0xFFFFFF], 80, 20)

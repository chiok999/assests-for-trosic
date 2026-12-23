"""All 13 cards, in YearSlide order. usage: build13.py stills T.. | reel | clips [n..]"""
import os, sys
import numpy as np
import skia
import render as V
import more_cards as M

V.CARDS = [
    ("01_opener", V.c_opener, 1.2), ("02_minutes", V.c_minutes, 1.6), ("03_busiest_day", M.c_busiest, 1.6),
    ("04_clock", V.c_clock, 1.6), ("05_genres", M.c_genres, 1.6), ("06_artist_reveal", V.c_artist, 3.4),
    ("07_top_artists", M.c_top_artists, 1.6), ("08_song_reveal", V.c_song, 3.0), ("09_top_songs", M.c_top_songs, 1.6),
    ("10_albums", M.c_albums, 1.6), ("11_months", V.c_months, 1.6), ("12_discovery", M.c_discovery, 1.6),
    ("13_summary", M.c_summary, 1.6),
]
N = len(V.CARDS)
V.REEL = V.STEP * N + V.TRANS
W, H = V.W, V.H

def reel_frame(c, T):
    i = min(int(T / V.STEP), N - 1); t = T - i * V.STEP
    if i > 0 and t < V.TRANS:
        p = V.io3(t / V.TRANS)
        prev, nxt = V.card_image(i - 1, V.STEP + t), V.card_image(i, t)
        kind = i % 3
        if kind == 0:                      # portal
            c.save(); c.translate(W/2, H/2); c.scale(1 + .35*p, 1 + .35*p); c.translate(-W/2, -H/2); c.drawImage(prev, 0, 0, V.SAMP); c.restore()
            clip = skia.Path(); clip.addCircle(W/2, 630, p * 800)
            c.save(); c.clipPath(clip, True); c.drawImage(nxt, 0, 0, V.SAMP); c.restore()
            c.drawCircle(W/2, 630, p * 800, V.paint(V.white((1 - p) * .9), stroke=22*(1 - p) + 2, blur=6))
        elif kind == 1:                    # cube turn
            a = p * 1.5708
            for img, ang, shade in ((prev, -a, p * .6), (nxt, 1.5708 - a, (1 - p) * .6)):
                half = W / 2
                pts = []
                for x, y in ((-half, -H/2), (half, -H/2), (half, H/2), (-half, H/2)):
                    X = x * V.math.cos(ang) + half * V.math.sin(ang)
                    Z = -x * V.math.sin(ang) + half * V.math.cos(ang) - half
                    k = 1800 / (1800 - Z)
                    pts.append(skia.Point(W/2 + X * k, H/2 + y * k))
                if abs(ang) > 1.56: continue
                m = skia.Matrix(); m.setPolyToPoly([skia.Point(0, 0), skia.Point(W, 0), skia.Point(W, H), skia.Point(0, H)], pts)
                c.save(); c.concat(m); c.drawImage(img, 0, 0, V.SAMP); c.drawRect(skia.Rect(0, 0, W, H), V.paint(V.black(shade))); c.restore()
        else:                              # vertical whip with motion blur
            speed = (V.io3(V.clamp((t + 1/V.FPS) / V.TRANS)) - p) * H
            blur = V.paint(ImageFilter=skia.ImageFilters.Blur(.01, max(.01, speed * .35)))
            c.drawImage(prev, 0, -H * p, V.SAMP, blur)
            c.drawImage(nxt, 0, H * (1 - p), V.SAMP, blur)
    else:
        c.drawImage(V.card_image(i, t), 0, 0, V.SAMP)
    V.chrome(c, i, V.clamp(t / V.STEP))

def reel_audio():
    x = np.zeros(int(V.SR * V.REEL) + 1)
    fade = int(V.SR * V.TRANS)
    roots = [55, 49, 46.25, 55, 61.74, 49]
    for i, (_, _, rv) in enumerate(V.CARDS):
        a = V.track(rv, root=roots[i % 6]); a[:fade] *= np.linspace(0, 1, fade)
        s = int(i * V.STEP * V.SR); n = min(len(a), len(x) - s); x[s:s+n] += a[:n]
    return np.clip(x, -1, 1)

if __name__ == "__main__":
    os.makedirs(V.OUT, exist_ok=True)
    what = sys.argv[1]
    if what == "stills":
        times = [float(v) for v in sys.argv[2:]]
        new = [2, 4, 6, 8, 9, 11, 12]
        sheet = skia.Surface(360 * len(new), 640 * len(times)); sc = sheet.getCanvas()
        for col, i in enumerate(new):
            for row, t in enumerate(times):
                s = skia.Surface(W, H); V.single_frame(i)(s.getCanvas(), t)
                sc.drawImageRect(s.makeImageSnapshot(), skia.Rect.MakeXYWH(col*360, row*640, 360, 640), V.SAMP)
        sheet.makeImageSnapshot().save(os.path.join(V.ROOT, "preview", f"new_{times[0]}.png"), skia.kPNG)
    elif what == "reel":
        V.encode(os.path.join(V.OUT, "replay_13_cards_reel.mp4"), reel_frame, V.REEL, reel_audio())
    else:
        for i in [int(a) - 1 for a in sys.argv[2:]] or range(N):
            name, _, rv = V.CARDS[i]
            V.encode(os.path.join(V.OUT, f"{name}.mp4"), V.single_frame(i), V.DUR, V.track(rv))

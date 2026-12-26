# PROMPT — BUILD THIS APP

> **How to use this document:** give the whole of this document to the builder (a senior Android engineer or an AI coding assistant) as one prompt. Everything the builder needs is in this file. The builder must not ask for anything else and must not invent anything that is not written here. Section 0 below is part of the prompt and applies word for word.

## ROLE

You are a senior native Android engineer with expert-level Kotlin, Jetpack Compose, and custom Canvas rendering. You build production-quality, complete, runnable projects — never fragments, never pseudocode, never "implement this part yourself" placeholders.

## TASK — BUILD THIS EXACT APP

Build a brand-new, complete, runnable **native Android app** called **"Trosic"** — its year-recap feature is titled "Replay 26": a **Spotify-Wrapped-style music year recap** — a full-screen, portrait, auto-playing story of **12 scenes in 3D** that tells the user's year in music, exactly as specified below. It must **look and feel like a modern music year recap**: bold oversized typography, saturated animated 3D scenes, segmented progress bars at the top, tap-to-skip navigation, and a shareable summary card at the end (the Wrapped pattern). It must play the full 72-second film (§1, §11, §12) with the exact data, text, colours, cameras and timings in this document.

## WHAT "DONE" LOOKS LIKE

- The app **launches straight into Scene 1** (no login, no onboarding, no network, no backend) and auto-plays all 12 scenes in order, 72.0 seconds total.
- Segmented progress bars at the top fill as each scene plays; tapping segments, tapping left/right, holding to pause, and the end-screen **Replay** and **Share** buttons all work.
- Every scene is recognisably 3D (real perspective cameras, lit boxes, rotating discs, a tunnel you fly through — §4, §7, §12), at a smooth 60 fps.
- It runs **completely offline** on the bundled demo data (§2) — the exact numbers in this document — through a data layer designed so real listening history can replace the demo data later without touching any scene.
- The final scene is a shareable summary card that can be exported as a 1080×1920 PNG and shared/saved.

## HARD RULES

1. **Native Android only:** Kotlin + Jetpack Compose (no WebView apps, no cross-platform frameworks, no game engines). One Gradle module (`:app`) is enough. Package name: `app.trosic`. Match the real Trosic stack (§11C): minSdk 26, targetSdk 37, compileSdk 37.1, JDK 17 language level, Gradle 9.6.0 wrapper, built-in Kotlin 2.5.0 + Compose compiler plugin 2.5.0, Compose BOM 2026.12.00 (Compose 1.13 / Material3 1.5).
2. **This document alone is the spec.** If a value is not written here, do not invent it — it is here; look again (§0 applies).
3. **Exactness:** scene order, scene durations, camera moves, colours, easing curves, text strings, sizes and positions follow §1–§13 exactly. Bounce overshoots and stagger timings are load-bearing, not decoration.
4. **Wrapped look, original branding:** copy the *format and feel* of a modern music year recap (full-bleed vertical scenes, progress segments, tap navigation, bold type, share card). Do **not** use the Spotify name, logo, or any trademarked assets. Branding is `Trosic` / `Replay 26` (§2, §9).
5. **Deterministic:** the same scene time always draws the identical frame (§0) — no wall-clock, no unseeded randomness, no draw-order dependence.
6. **Complete delivery:** hand back a project that builds with `./gradlew assembleDebug` (see "Deliverables" and "How you must respond" at the end of this document).
7. **The name is Trosic.** App name and brand are **Trosic** everywhere (top-right brand mark, summary-card footer, manifest label). The recap feature is titled "Replay 26". The measurements of the real Trosic app shell (§11C) apply.
8. **You own flow & alignment quality (§11D) and may use your own engineering knowledge where the prescribed technique has bugs (§11E).** Watching over the flow between scenes and the alignment of words, animation and screen is your mandatory responsibility — and where a technique in §11B misbehaves on a real device, you must fix it with your own knowledge rather than ship the bug. The result must still be 3D animation and clean work in all 12 scenes (§11E limits).

---

# REPLAY 26 — COMPLETE BUILD REQUIREMENTS (12 SCENES, IN 3D)

## 0. CONTRACT FOR WHOEVER BUILDS THIS

**If this document is given to even a small AI on its own, that AI must be able to build the complete film from this document alone, without asking for anything else and without inventing anything.**

- Every value needed — every number, colour, timing, size, camera move, easing curve and line of text — is written in this file. If a value is not written here, do not guess it; look again, it is here.
- Do not ask for other files. Do not rely on any other document, repo, or prior conversation.
- The only allowed external inputs are: (1) the two named fonts (Anton and Montserrat), and (2) optionally, real artwork images using the texture names in §8. If real artwork is absent, generate stand-in art procedurally from the palettes in §8.
- Build in this order: §1–§7 first (the shared engine), then the 12 scenes in §12 in order, then check with the checklist in §14.
- The film is deterministic: the same timestamp `t` must always produce the identical frame. No wall-clock time, no unseeded randomness, no dependence on draw order.

---

## 1. FILM FACTS

| Item | Value |
|---|---|
| Total duration | 72.0 seconds |
| Layout canvas | 1080 × 1920 px (portrait, aspect 9/16) |
| Master render | 1080 × 1920 at 60 fps |
| Preview render | 540 × 960 at 30 fps |
| Motion blur | average of N sub-frames per output frame (default N=1), sub-frame times `t + (k/N)·0.5/fps` for k=0..N−1 |
| Time model | absolute film time `t` in seconds drives everything; there is **no** per-scene local time |
| Frame pipeline | scene(t) → (3D tiles, camera, look, 2D overlay) → render 3D → composite 2D overlay on top → apply cut punch/wipe effects |
| Structure | 12 scenes, hard cuts at boundaries listed in §11, most cuts covered by a wipe |

## 2. CONTENT DATA (every word and number the film shows)

```
BRAND  = Trosic
TITLE  = Replay 26
YEAR   = 2026
MINUTES = 48213
BIGGEST_DAY = 14 August        (month 8, day 14, zero-based month index 7, day index 13)
BIGGEST_DAY_MINUTES = 612
PEAK_HOUR = 23                 (11 PM)
DAILY_AVERAGE = round(48213 / 365) = 132
DAYS_NONSTOP = 48213 / 1440 = 33.48   → displayed as "33½" (rule: if fractional part in [0.25, 0.75): "{whole}½", else round)
LISTENER_TYPE = Night owl
TOP_ALBUM = Low Orbit
TOTAL_SONGS = 1284
TOTAL_ALBUMS = 476
TOTAL_ARTISTS = 312
TOP_ARTIST_MINUTES = 6904
CALL_TO_ACTION = Drop your #1 artist below    → shown uppercased: DROP YOUR #1 ARTIST BELOW

HOURS (relative listening per hour, midnight first, 24 values):
[78, 56, 36, 20, 12, 10, 18, 40, 52, 46, 40, 42, 55, 50, 44, 46, 55, 66, 70, 72, 78, 86, 94, 100]

GENRES (name, percent, colour), largest first:
Indie Pop 34% #ff4d6d | Afrobeats 24% #2f5bff | Electronic 18% #ffc400 | R&B 14% #00b978 | Amapiano 10% #1c1b2e

ARTISTS (#1 first; key picks texture artist_<key>):
#1 mara    Mara Vale          #ed2c1b
#2 kofi    Kofi Lumen         #08a69d
#3 ferries The Night Ferries  #2852df
#4 aya     Aya Sol            #f5c400
#5 juno    Juno Park          #09a85b

SONGS (#1 first; title, artist, plays, cover key → texture cover_<key>):
#1 Glass Hours     Kofi Lumen          212 plays  glass
#2 Neon Tide       Mara Vale           188 plays  wave
#3 Monsoon         Aya Sol             171 plays  monsoon
#4 Ember           The Night Ferries   154 plays  ember
#5 Velvet          Juno Park           139 plays  velvet

MONTHS (abbreviation, full name, song on repeat, background colour):
JAN January   Neon Tide    #ae0036
FEB February  Glass Hours  #08a69d
MAR March     Ember        #ed6508
APR April     Low Orbit    #2a1a63
MAY May       Salt & Sun   #f5c400
JUN June      Velvet       #710044
JUL July      Monsoon      #329bd4
AUG August    Paper Moon   #eee9dc
SEP September Wildfire      #e82916
OCT October   Jade         #54b900
NOV November  Afterglow    #df5e91
DEC December  Static       #12131c
```

Shared colours: `INK = (14, 13, 20, 255)` (near-black) and `PAPER = (255, 253, 247, 255)` (warm white) for 2D text. Gold = `#ffe14d`. Heat ramp (§12 Scene 3): `#2b4cff → #19c3ff → #2ee6a6 → #ffd23f → #ff6b4a → #ff2e93`.

## 3. COORDINATE SYSTEM & LAYOUT CONVENTION

- Right-handed world: **X right, Y up, Z toward the camera**.
- Layout grid is 1080×1920 px. Conversion: `at(px, py, z=0) = ((px−540)/100, (960−py)/100, z)`. So **100 px = 1 world unit** on the z=0 plane, frame centre is world origin, layout y grows downward on screen but world y grows upward.
- Example: layout (540, 790) → world (0, 1.7, 0). Layout (540, 910) → (0, 0.5, 0).
- A "front" camera is tuned so this mapping is exact at z=0 (see §4): 3D objects placed with `at()` and 2D overlay text at the same layout pixel land on top of each other. This alignment is a hard requirement.

## 4. CAMERAS

A camera has: `eye` (position), `target` (look-at point, default origin), `fov` (vertical, degrees), `shift` (lens shift in NDC, default (0,0)), `up` (default (0,1,0)).

Projection matrix (near=0.5, far=250, aspect=width/height=9/16):

```
f = 1 / tan(radians(fov)/2)
proj[0,0] = f/aspect ; proj[1,1] = f
proj[0,2] = −shift.x ; proj[1,2] = −shift.y
proj[2,2] = (far+near)/(near−far) ; proj[2,3] = 2·far·near/(near−far) ; proj[3,2] = −1
view = look_at(eye, target, up):
  z = normalize(eye − target); x = normalize(cross(up, z)); y = cross(z, x)
  rows are x, y, z; translation = (−x·eye, −y·eye, −z·eye)
MVP = proj @ view
```

`project(point)` = CPU evaluation of the same MVP: divide by w, then `px = (ndc.x+1)/2·1080`, `py = (1−ndc.y)/2·1920`. Scenes use it to anchor 2D text/glow to 3D points (calendar month letters + tower-top glow, clock centre + corner labels).

**Builder `front(fov=30, yaw=0, pitch=0, zoom=1)`** — camera orbits the origin and looks at it:

```
d = 9.6 / tan(radians(fov)/2) / zoom        (9.6 = half frame height in world units)
eye = (d·sin(yaw)·cos(pitch),  d·sin(pitch),  d·cos(yaw)·cos(pitch)),  target = (0,0,0)
```

Distances: front(30) ≈ 35.8 units, front(26) ≈ 41.6, front(24) ≈ 45.2, front(32) ≈ 33.5, front(34) ≈ 31.4 (all ÷ zoom). Smaller fov = longer lens = flatter image. `zoom > 1` = closer.

**Builder `orbit(target, distance, yaw, pitch, fov=30, shift=(0,0))`** — explicit distance around any target:

```
eye = target + (distance·sin(yaw)·cos(pitch),  distance·sin(pitch),  distance·cos(yaw)·cos(pitch))
```

All angles in radians unless stated. `shift` moves the rendered image (positive y-shift moves scene down) without rotating the camera.

Tile rotation Euler order is **Rz·Ry·Rx** (X applied first to the vector, then Y, then Z).

## 5. EASING & MATH PRIMITIVES (exact formulas)

```
clamp(x, a=0, b=1)        = max(a, min(b, x))
mix(a, b, p)              = a + (b − a)·p
prog(t, start, dur)       = clamp((t − start) / dur)          ← the universal animation window
smooth(x)                 = clamp(x)² · (3 − 2·clamp(x))      (smoothstep)
ease_in(x)                = clamp(x)³
ease_out(x)               = 1 − (1 − clamp(x))³
ease_in_out(x)            = 4x³ if x<0.5 else 1 − ((−2x+2)³)/2
ease_back(x, s=1.7)       = 1 + (s+1)(x−1)³ + s(x−1)²         (overshoot; s configurable)
spring(x)                 = 1.0 if x>=1 else 1 − exp(−6x)·cos(11x)·(1−x)   (soft bounces, settles at 1)
blend(c1, c2, p)          = per-channel mix, p clamped
shade(c, k)               = mix each channel toward white (k>0) or black (k<0) by |k|
luminance(c)              = 0.2126·r + 0.7152·g + 0.0722·b     (c channels in 0..1)
rgb('#rrggbb')            → float tuple 0..1 (3D)
rgba('#rrggbb', a=1.0)    → 8-bit RGBA tuple (2D)
rnd(index, salt=0)        = fract( sin(index·12.9898 + salt·78.233 + 0.5) · 43758.5453 )   ← stable noise
span(index, salt, lo, hi) = mix(lo, hi, rnd(index, salt))
```

`rnd/span` are time- and order-independent: a given (index, salt) always gives the same value. Seeded `Random(365)` is used once (summary histogram, Scene 12).

## 6. 3D OBJECT MODEL

Every 3D thing is a **Tile** (instanced):

| Field | Meaning | Default |
|---|---|---|
| `p` | centre position (world) | required |
| `s` | **full** size (x, y, z) | (1, 1, 0.2) |
| `r` | Euler rotation radians (rx, ry, rz), order Rz·Ry·Rx | (0,0,0) |
| `tex` | texture layer index, −1 = solid colour | −1 |
| `tint` | multiplies texture, or IS the colour if tex=−1 | (1,1,1) |
| `uv_offset`, `uv_scale` | texture sub-rectangle (for split-flap slices) | (0,0), (1,1) |
| `radius` | corner rounding, world units | 0.06 |
| `glow` | 0 = fully lit/shadowed → 1 = fully emissive flat base colour | 0.0 |
| `gloss` | specular/rim strength | 0.25 |
| `mesh` | `box` \| `sphere` \| `vinyl` \| `floor` | `box` |

Tiles with `min(s.x, s.y) ≤ 0.002` are skipped. Meshes: **rounded box** (bevel-sampled faces; 1-segment bevel normally, 4-segment "hd" when `radius > 0.12`), **sphere** (20 rings × 36 sectors), **vinyl** (96-sector cylinder along Z: front cap, back cap, rim), **floor** (a quad with up normal — a shadow-catcher only, see §7).

## 7. RENDERING / LOOK (how the 3D gets its light)

Per scene a **Look** supplies: `top`/`bottom` background colours, `light` direction (default (−0.45, −0.8, −0.55), normalised; the shadow camera sits at `target − lightDir·45` looking at the target), `ambient` (default 0.62), `shadow_extent` (default 16), `shadow_strength` (default 0.75), `fog` (start, end) default (1000, 1001) = off, `vignette` default 0.22, `punch` and `aberration` (post effects, default 0).

Helper `backdrop(colour)`: `top = shade(colour, +0.08)`, `bottom = shade(colour, −0.14)`, plus the scene's overrides.

**Background** (fragment, `p` = fragcoord/resolution, y up in GL):
```
c = mix(bottom, top, smoothstep(0, 1, p.y))
spot = 1 − smoothstep(0, 0.85, length((p − (0.5, 0.55)) · (0.8, 1.25)))
c = mix(c, c + (1−c)·0.16, spot)                                   (gentle centre spotlight)
edge = smoothstep(0.35, 0.95, length((p − 0.5) · (0.9, 1.1)))
return c · (1 − vignette·edge)
```

**Surface shading:**
```
base:  solid → tint
       textured → uv = uv_offset + clamp(local.xy + 0.5, 0.002, 0.998)·uv_scale
                  tex = texture(uv); face = smoothstep(0.55, 0.9, localNormal.z)
                  base = mix(tex·0.55, tex, face) · tint        (side faces at 55% brightness)
n, view, l = −lightDir normalised
diffuse = max(dot(n, l), 0);  hemi = 0.5 + 0.5·n.y
col = base · ( ambient·(0.86 + 0.14·hemi) + (1.05 − ambient)·diffuse·litShadow + 0.10·max(dot(n,view),0) )
spec = pow(max(dot(reflect(−l, n), view), 0), mix(12, 90, gloss)) · gloss · 0.75
rim  = pow(1 − clamp(dot(n, view), 0, 1), 3) · gloss · 0.45
col += (spec·litShadow + rim) · (1.0, 0.97, 0.92) · …  (+ vinyl sheen, below)
col  = mix(col, base, glow)
frag = mix(col, background(), haze)   where haze = smoothstep(fog.x, fog.y, distance(eye, worldPos))
```

**Shadows:** 2048×2048 depth map (1024 for small previews) from an ortho light camera of half-extent `shadow_extent`; 5×5 PCF, texel step ×1.3, depth bias 0.0009; fragments outside the shadow frustum are fully lit. The **floor** mesh renders only `background() · (1 − 0.34·shadow_strength·(1−shadow)·(1−haze))` — invisible except for the shadow it catches over the animated background.

**Vinyl shader:** with `r = length(local.xy)·2` (0 centre → 1 edge) and `a = atan(local.y, local.x)`:
- Label zone `r < 0.36` (front face only): full cover texture mapped by `local.xy/0.36 + 0.5` — the whole cover fits inside the label; spindle hole `r < 0.035` is near-black (0.02).
- Elsewhere: `groove = 0.5 + 0.5·sin(r·330)`; `base = tint·(0.75 + 0.45·groove)`; sheen streak `pow(|cos(a − 0.9)|, 14)·(0.20 + 0.10·groove)` for `r > 0.38` (rotates with the disc).

**Post pass:** `uv = (uv−0.5)/(1+punch) + 0.5`; `d = (uv−0.5)·aberration`; output `(tex(uv+d).r, tex(uv).g, tex(uv−d).b, 1)` — a zoom punch with radial RGB split.

**Framebuffers:** 4× MSAA colour+depth for the scene; textures are mipmapped (linear-mipmap-linear), anisotropic 8×, clamp-to-edge.

## 8. TEXTURES

Texture array, each 512×512, 22 layers, in this order:
`album_00 … album_11` (12), `artist_juno, artist_aya, artist_ferries, artist_kofi, artist_mara` (5), `cover_glass, cover_wave, cover_monsoon, cover_ember, cover_velvet` (5).

Real artwork files (if present) always win. Otherwise generated procedurally (drawn at 1024², downsampled to 512² for clean edges) from these 12 palettes (background, a, b, c), album_i uses palette i:
```
#1b1464/#ff5a5f/#ffd166/#fff4e0    #06373a/#08a69d/#f5c400/#f2eddf
#2a0a3d/#d6336c/#ff922b/#ffe8cc    #0b132b/#2439ed/#5bc0be/#efb5c8
#3d0c02/#ed2c1b/#ff9f1c/#fff1d0    #10240f/#54b900/#d9ed92/#f8fbe9
#1d1d2c/#7b2cbf/#e0aaff/#f5f0ff    #002147/#329bd4/#f5edda/#ff6b35
#3b0a2a/#df5e91/#f9c5d1/#2439ed    #111111/#e8e2d0/#f5c400/#ed2c1b
#052f5f/#06a77d/#f1a208/#d5c67a    #360568/#00f5d4/#f15bb5/#fee440
```

## 9. 2D OVERLAY & TYPOGRAPHY

Drawn after the 3D render, composited on top — **text is never occluded and never perspective-distorted**. Canvas 1080×1920 RGBA.

**Fonts:** face `display` = Anton Regular. Faces `medium`/`bold`/`black` = Montserrat variable font weights Medium / Bold / ExtraBold. All text `y` positions are the **top of the capitals** (cap-height anchored), whatever the font.

**Primitives:**
- `fit(text, size, face, max_width)`: `size` if measured width ≤ max_width else `int(size·max_width/width)`.
- `text(xy, s, size, fill, face, anchor l|m|r, alpha, scale, max_width, shadow, angle)`: cached sprite; optional scale (bilinear resize about centre) and rotation (bicubic). Shadow = blurred alpha (Gaussian radius `max(2, size·0.09)`) × shadow strength, offset down `size//22`.
- `headline(lines, t, start, fill, size, y, x=64, anchor='l', accent=None, shadow=0, max_width=920, out=None)`: uppercases all lines; shrinks `size` so the widest line fits `max_width`; words pop individually — word i starts at `start + i·0.065`, duration 0.34, lift `(1−ease_back(p))·0.6·size`, alpha `min(1, p·2.5)·leave`; row spacing `size·1.17`; word spacing = space-width ×1.1. `leave = 1 − ease_out(prog(t, out, 0.18))`. If `accent=(words, markerColour, textColour)`: any word whose text (stripped of `.,?!`, uppercased) is in `words` gets a marker rectangle behind it — from `(wx−10, wy+lift−0.14·size)` growing by `ease_out(prog(t, start+index·0.065+0.1, 0.3))` to width `wordWidth+20`, height to `wy+lift+1.02·size`, corner radius 10 — and the word is drawn in `textColour`.
- `pop(xy, s, size, t, start, …, out)`: `p=prog(t,start,0.55)`; scale `0.55+0.45·spring(p)`; alpha `min(1,p·5)·leave`.
- `rise(xy, s, size, t, start, …, out)`: `p=prog(t,start,0.4)`; drawn at `y + (1−ease_out(p))·0.7·size`, alpha `ease_out(p)·leave`.
- `pill(centre, s, size, t, start, fill, ink, face='bold')`: `p=prog(t,start,0.45)`, `k=ease_back(p)`; rounded rect width `(textWidth + 1.5·size)·k`, height `1.85·size·k`, radius = height/2; text centred, scale `k`, alpha `min(1, p·3)`.
- `odometer(xy, value, size, t, start, duration, fill, anchor='m')`: slot-machine digits for `f"{int(value):,}"`. Digit cell width = widest digit 0–9. Window height = `1.22 × capHeight`. Digit i settles with `prog(t, start, duration·(0.55 + 0.45·(i+1)/len))`; while settling it shows `roll = (1−ease_out(settle))·(7+2i) + digit` (two stacked digits `floor(roll)%10`, `(floor(roll)+1)%10` scrolling by the fraction). While the whole odometer is still rolling, sprite edges are soft-masked (ramp over 16% of window height). Non-digit characters (commas) are static.
- `rect(box, fill, radius, outline, width)`: rounded rect (radius clamped to half width/height).
- `image(art, box, radius, alpha)`: picture resized (Lanczos) with rounded-corner alpha mask (supersampled 2×).
- `layer(im, scale, offset, pivot)`: composite a full-frame overlay scaled about `pivot`.
- `glow(xy, radius, colour, strength)`: blurred radial halo sprite (64px ellipse, blur 8, upscaled).
- `dot(xy, radius, fill)`: supersampled filled circle.
- `brand(ink)`: dot at (76, 102) r=11; `TITLE.upper()` ("REPLAY 26") 27px at (100, 90) left; `BRAND.upper()` ("TROSIC") 27px at (1016, 90) right-anchored. Face `black`.

## 10. PARTICLES (shared systems)

**Confetti** — `confetti(t, start, origin, colours, n=120, seed=3, power=1.0, life=2.6)`: ballistic glossy chips. Empty if `age=t−start` ≤ 0 or > life. `drag = (1−exp(−2.2·age))/2.2`, `fade = clamp((life−age)/0.5)`. Per piece i: `a = span(i, seed, 0, 2π)`, `lift = span(i, seed+1, −0.2, 1.0)`, `speed = span(i, seed+2, 7, 19)·power`; position `x = ox + cos(a)·speed·drag`, `y = oy + (sin(a)·0.6 + lift)·speed·drag − 2.4·age²` (gravity), `z = oz + span(i, seed+3, −0.4, 0.9)·speed·drag`; size `s = span(i, seed+4, 0.13, 0.27)·fade`, tile `(s, 1.7s, 0.045)`; rotation `(age·span(i,seed+5,−9,9), age·span(i,seed+6,−9,9), a)`; colour cycles the given list; radius 0.02, gloss 0.6.

**Motes** — `motes(t, colour, n, seed, glow, sizeRange, depthRange, area=(8,12))`: slow rising bokeh spheres behind the action. Per mote: `x = span(i,seed,−area.x,area.x) + sin(0.4t+i)·0.25`; `y` wraps upward: `((span(i,seed+1,−area.y,area.y) + t·span(i,seed+2,0.15,0.6) + area.y) mod 2·area.y) − area.y`; size `span(i,seed+3,sizeRange)·(0.75+0.25·sin(3t+1.7i))`; `z = span(i,seed+4,depthRange)`; sphere mesh with the given glow.

## 11. TIMELINE, CUTS & WIPES

| # | Scene | Film time |
|---|---|---|
| 1 | Day — tiles spell 2026 | 0.00 – 6.00 |
| 2 | Minutes — flat vinyl + EQ ring | 6.00 – 12.35 |
| 3 | Calendar — city of day towers | 12.35 – 18.80 |
| 4 | Clock — sun/moon around the hours | 18.80 – 25.75 |
| 5 | Genres — bubbles with satellites | 25.75 – 31.95 |
| 6 | Artist countdown #5→#2 (split-flap) | 31.95 – 38.00 |
| 7 | Top artist winner #1 | 38.00 – 41.75 |
| 8 | Song of the year — spinning sleeve | 41.75 – 48.65 |
| 9 | Top 5 chart bars | 48.65 – 53.75 |
| 10 | Months — frame tunnel | 53.75 – 60.25 |
| 11 | Library totals | 60.25 – 64.00 |
| 12 | Summary share card | 64.00 – 72.00 |

Scenes 6 and 7 are one continuous shot (no cut at 38.0 — the split-flap flips to the winner); they are specified as two scenes because the overlay, confetti and exit behaviours differ.

**Cut punch (every cut):** for 0 ≤ age < 0.5s after a scene start: `punch += 0.045·exp(−10·age)`, `aberration += 0.010·exp(−12·age)`.

**Wipes** (drawn in the 2D overlay; active only for `cut−0.24 < t < cut+0.28`): 6 elements, `enter_i = ease_in_out(prog(t, cut−0.24+i·0.016, 0.16))`, `leave_i = ease_in_out(prog(t, cut+i·0.016, 0.19))`, covered fraction `[leave_i, enter_i]`.
- Style `bars`: column i = x `180i … 180(i+1)`, y from `1920·(1−enter)` to `1920·(1−leave)` (rises from the bottom); accent edge strip 26px tall at its top edge while entering.
- Style `slats`: band i = y `320i … 320(i+1)`, x from `1080·leave` to `1080·enter` (sweeps left→right); accent edge strip 26px wide at its right edge while entering.

Wipe map (cut: main colour, accent colour, style): 12.35 `#111a70/#ff2e93 bars` · 18.8 `#0b0b30/#ffe14d slats` · 25.75 `#f4b8cf/#2f5bff bars` · 31.95 `#09a85b/#ffe14d slats` · 41.75 `#0d0b2b/#08a69d bars` · 48.65 `#f4efe1/#b00038 slats` · 53.75 `#ae0036/#ffe14d bars` · 64.0 `#e8372a/#fffdf7 slats`. Cuts at 6.00 and 60.25 have punch only — no wipe.

---

## 11A. ANDROID APP REQUIREMENTS (PLAYER, CONTROLS, DATA)

Build the film as a Wrapped-style **story player** on top of the scene specs in §12:

**Project & app shell**
- Single-activity app (`MainActivity`), portrait-locked, edge-to-edge full screen, screen kept on while playing. No navigation graph, no login, no network calls, no analytics.
- App name "Trosic"; the recap feature inside it is titled "Replay 26". One screen: the recap player. After Scene 12 ends, show an end state over/under the summary: **Replay** (restart from Scene 1) and **Share** (export + share the summary card, §11A "Share export") buttons.
- Scene durations (seconds) — from the film boundaries in §11: S1 6.00, S2 6.35, S3 6.45, S4 6.95, S5 6.20, S6 6.05, S7 3.75, S8 6.90, S9 5.10, S10 6.50, S11 3.75, S12 8.00. Total 72.00. Each scene composable receives **local time** `tLocal = tAbsolute − sceneStart` (the §12 windows are written in absolute film time — convert by subtracting the scene start from every window, or equivalently pass absolute t minus start; the visual result must be identical).
- One master clock (`withFrameNanos` loop or equivalent): accumulate elapsed time **only while playing**; expose `sceneIndex`, `tLocal`, `sceneProgress` as state. Pausing freezes tLocal exactly; resuming continues with no jump. Auto-advance at each scene end; stopping after Scene 12 shows the end state.

**Wrapped player controls (required)**
- **Progress segments:** 12 segments across the top (with the scene's safe inset). Completed = full, current = grows with sceneProgress, upcoming = faint. Tapping a segment jumps to that scene.
- **Tap navigation:** tap right ~70% of the screen = next scene; tap left ~30% = previous scene (restart current scene if within its first 0.5s, Wrapped convention). Hold-press (long press) pauses while held, releases to resume. Also handle hardware back = exit player.
- Transitions between scenes are the film's own hard cuts + punch + wipes (§11), **not** platform page animations. Do not wrap scenes in a vertical pager that re-times them; the master clock owns timing.

**Haptics (required, subtle):** Tick = digit ticks flips/pops, Tap = scene changes and pill landings, Slam = headline slams, peak-tower spring, winner pop, month hits. Use platform haptic feedback; honour a "Haptics" off switch in the end-state/settings corner menu, mismatched intensity is a defect.

**Accessibility & settings (required)**
- Settings accessible from the end state (and a small gear affordance): **Reduce motion** toggle (flatten spins/orbits, remove punch/aberration, minimise confetti — timings and content unchanged), **Haptics** toggle.
- Content descriptions / semantics for progress segments and buttons; body text (stat card labels, summary card) large enough to meet contrast on every scene background (the ink/paper choices in §12 already encode this — keep them).

**Performance (required):** target 60 fps on a mid-range device/emulator. Precompute static layouts once per scene (year-glyph tiles, calendar towers, floating-library positions) and `remember` them; cache text measurements; allocate nothing per-item per-frame in draw loops; stop the clock when the app is backgrounded.

**Data layer (required)**
- Model the §2 content as typed data classes: `ReplayData(minutes, biggestDay, biggestDayMinutes, peakHour, hours[24], genres, artists, songs, months, totals, topArtistMinutes, dailyAverage, daysNonStop, listenerType, topAlbum, brand, title, year)`, with `Genre(name, percent, colour)`, `Artist(key, name, colour)`, `Song(title, artist, plays, coverKey)`, `Month(abbr, full, song, colour)`.
- A repository interface returns the demo data (§2 values verbatim) so the app runs standalone offline. Scenes read **only** through this model — no scene may hard-code a number that exists in §2.
- Artwork: each texture name in §8 maps to generated placeholder art (seeded gradients/patterns from the §8 palettes, drawn as `ImageBitmap`s or Compose brushes) unless real images are supplied as assets. Tiles must never render blank.

**Share export (required):** render Scene 12's summary card (§12, Scene 12 card layout) offscreen at 1080×1920 (e.g. draw the card composable to a bitmap) and share it via a file-provider share intent; also offer Save. The export must match the on-screen card (same texts, histogram seed 365, footer).

## 11B. HOW TO RENDER THE 3D ON ANDROID (COMPOSE TRANSLATION RULES)

There is no 3D engine in Compose — you will reproduce the film's 3D with a **custom camera + Canvas** implementation. This is the approach used successfully for ports of this film; follow it exactly:

1. **Implement the §4 camera math in Kotlin** (`front`, `orbit`, `project`, Euler Rz·Ry·Rx) as pure functions, and unit-test them: e.g. under any `front(fov, zoom=1)`, `at(540,960)` projects to (540,960) and `at(540,790)` to (540,790); projected points are independent of frame rate. Scenes position objects in world space (§12) and project corners/anchors through this math every frame.
2. **Painter's algorithm:** collect each scene's tiles, sort back-to-front by camera-space depth, draw in that order on one `Canvas` (or a few stacked Canvas layers: background → 3D tiles → particles → 2D text). 2D text (§9 rules: measure→fit→draw at cap-anchored positions) is always drawn last, directly with Compose `Text`/Canvas text — never warped.
3. **Textured tiles:** draw the texture clipped to the projected quad. For mild perspective, clip to the projected path and draw the image with the quad's affine approximation; for strong perspective/upright tiles, slice the quad into 16–24 vertical strips, drawing each strip transformed between its projected left/right edges (this is what makes covers and sleeves warp correctly). Texture sub-rectangles (§6 `uv_offset/uv_scale`) map to source-image sub-rects (split-flap cells).
4. **Lit boxes (§7):** for each box, compute its visible faces (front/top/±sides) from its rotated corners, draw each face as a path filled with `base × (ambient·hemi + diffuse)` using the face normal, the scene light direction and ambient from §13; add a soft fake shadow: a darkened, blurred copy of the footprint offset away from the light on the floor plane (the floor itself is just the background + these shadows, §7). Rounded corners: radius from §12, approximated by the path.
5. **Spheres:** draw as circles with a radial-gradient offset toward the light (highlight upper-left per §7 light), plus rim lightening at the edge; `glow` spheres skip shading (flat colour + halo).
6. **Vinyl discs:** Canvas circles — dark base, groove rings (concentric strokes, density matching `sin(r·330)`), label circle at r<0.36 filled with the cover image, black spindle dot r<0.035, and a rotated sheen wedge (the §7 sheen term) that rotates with the disc.
7. **Fog:** after drawing a tile, if its depth is within the scene fog range (§13), overlay its quad path with the background colour at alpha `smoothstep(fogNear, fogFar, depth)` — far tiles melt into the background exactly as §7 specifies. Glow halos: radial-gradient circles behind tiles.
8. **Split-flap (Scenes 6–7):** each cell is a `Box` with `graphicsLayer { rotationY = angleDeg; cameraDistance = density·8000 }`, showing the current artist's slice; at the 90° midpoint swap the slice to the next artist (the §12 angle formulas give the exact degrees per frame — apply them, plus the +z lift as a scale/translation bump via `sin(p·π)`). Painter-complete and frame-exact.
9. **Post punch/aberration:** apply a centre-zoom `graphicsLayer.scale` decay at cuts (§11) — required. RGB-split aberration: approximate only during the first ~0.15s after cuts/month-hits by drawing the scene twice more with ±2–4px x-offsets at low alpha tinted red/cyan, or omit it if it hurts frame rate — punch is mandatory, aberration fidelity is best-effort.
10. **Backgrounds:** Canvas vertical gradient (`top` from §13 = shade +0.08, `bottom` = shade −0.14) + radial centre spotlight (+16% toward white at (0.5, 0.55)) + radial vignette darkening (per-scene strength §13).
11. **Scene technique cheat-sheet:** S1 tiles = projected textured quads with per-tile position/rotation from §12; S2 record = flat vinyl (§11B.6) + EQ bars = lit boxes; S3 towers = lit boxes (top face brightest) on a shadow floor; S4 ring = lit rounded boxes + hand box + sun/moon spheres; S5 bubbles = spheres + satellite quads at projected orbit points; S6 flap = §11B.8; S7 = flap + confetti particles (§10 formulas) + scatter; S8 sleeve = textured quad rotating on Y (swap texture/blank at back-facing), disc = vinyl sliding out, rings = small quads at projected ellipse points; S9 bars = rounded lit boxes, thumbs = textured quads (spin-in via rotationY); S10 tunnel = frame bars drawn as projected quads at looping z with twist; S11–12 library = small textured cubes (front face + one shaded side) drifting at frame edges behind the 2D content.

---

## 11C. TROSIC HOST MEASUREMENTS (REAL APP — APPLY THESE)

These are the measured values of the real Trosic app shell that the Replay feature lives in. The standalone app must use the same shell measurements so the film sits identically under the system bars and player chrome:

**Shell layout (dp):**
- Slide content column: `fillMaxSize`, **horizontal padding 22.dp**, **top padding 102.dp** (= `CHROME_HEIGHT 96.dp` + 6.dp — the chrome zone of 96.dp holds the brand row + progress segments), **bottom padding `STORY_BOTTOM_RESERVE` 72.dp** (gesture-bar / bottom-chrome reserve). Nothing from §12 may be drawn into the top 102.dp or bottom 72.dp except the brand/progress UI itself.
- Design scaling rule: the 1080×1920 design canvas scales **uniformly** — `u = size.width / 1080f` inside Canvas coordinates (1 dp = 1 design px at the design size), fit scale `min(maxWidth / 1080.dp, maxHeight / 1920.dp)`. Never stretch non-uniformly; letterbox by the limiting dimension.
- Share/export size: **1080 × 1920 PNG**.

**Host page timing (real Trosic shell):** `REPLAY_BASE_PAGE_MS = 5_400`. Each slide's page duration = `max(5_400, readableByMs + 900 + 600)`. Per-slide timeline (introMs is 120 for every slide; then reveal / supportingCopy / readableBy → computed page duration):
| Trosic slide | reveal | supporting | readableBy | page duration |
|---|---|---|---|---|
| OPENER | 1,200 | 1,700 | 2,700 | 5,400 |
| MINUTES | 1,600 | 3,900 | 4,700 | 6,200 |
| BUSIEST_DAY | 1,600 | 2,300 | 3,400 | 5,400 |
| LISTENING_HOURS | 1,600 | 2,600 | 3,600 | 5,400 |
| TOP_GENRE | 1,600 | 1,600 | 3,600 | 5,400 |
| TOP_ARTISTS (countdown) | 1,600 | 900 | 3,000 | 5,400 |
| TOP_ARTIST (winner) | 3,400 | 4,300 | 5,200 | 6,700 |
| SONG_OF_YEAR | 3,000 | 4,100 | 5,100 | 6,600 |
| TOP_SONGS (chart) | 1,600 | 900 | 2,600 | 5,400 |
| TOP_ALBUMS (chart card reused) | 1,600 | 900 | 3,000 | 5,400 |
| MONTHS | 1,600 | 1,500 | 6,200 | 7,700 |
| DISCOVERY (totals) | 1,600 | 2,700 | 4,500 | 6,000 |
| SUMMARY | 1,600 | 2,100 | 3,400 | 5,400 |

Relationship to this film: the standalone 12-scene player uses the **film durations in §11A** (the §12 windows are the content timing truth). If/when this player is embedded in the real Trosic shell, the host's `pageDurationMs` governs how long each card stays before auto-advance — a card must never be cut off mid-animation by the host timer (its §12 exit windows must complete inside the page duration).

**Which slides exist (real Trosic builder rules — demo data satisfies all of them):**
- Always: OPENER, MINUTES, DISCOVERY, SUMMARY.
- BUSIEST_DAY only if a busiest day exists · LISTENING_HOURS only if peak hour + listener type exist · TOP_GENRE only if genres non-empty.
- **Countdown before winner:** TOP_ARTISTS (countdown, Scenes 6) is included only when there are ≥3 artists and always appears **before** TOP_ARTIST (winner, Scene 7), which needs ≥1 artist.
- SONG_OF_YEAR if ≥1 song · TOP_SONGS chart if ≥3 songs · TOP_ALBUMS if ≥1 album (in the Trosic shell this reuses the chart card as a 13th card; in this standalone 12-scene film it is omitted unless the builder targets the Trosic shell, in which case reuse Scene 9 with album data) · MONTHS only if ≥2 months have a top song.
- **December gating:** real Trosic only shows Replay in December (`replayYearShown()`). Keep an equivalent gate function in the codebase; the standalone demo build bypasses the gate so it launches straight into the film (§11A).

**Build measurements (real Trosic):** namespace/applicationId `app.trosic`, minSdk 26, targetSdk 37, compileSdk 37.1, Gradle 9.6.0, AGP 9.5.3, built-in Kotlin 2.5.0 (`com.android.built-in-kotlin`) + `org.jetbrains.kotlin.plugin.compose` 2.5.0, Compose BOM 2026.12.00 (Compose 1.13, Material3 1.5), Java/JVM target 17. Real Trosic font resources: Manrope 400–800 and Outfit 600–800 (plus Anton/Montserrat added for this film, §9).

## 11D. YOUR RESPONSIBILITY — FLOWS, WORDS, ANIMATION AND SCREEN ALIGNMENT (MANDATORY QC)

You are not done when the code compiles. **You must personally watch over three things for every scene, on real sizes, and fix what you find:** (1) the **flow** between scenes, (2) the **words** (text content, fit, sync), (3) the **alignment** of words, animation and screen edges.

**Flow (scene-to-scene continuity):**
- No empty/black flash frame at any cut; wipes (§11) must fully cover the cut they belong to (check the frame just before and just after each boundary timestamp in §11); punch decay must be finished or negligible by 0.5s after the cut.
- Every exit animation completes inside its scene (all `out=`/exit windows in §12 end before the scene boundary); nothing may be visibly mid-flight when the next scene appears unless §12 says so.
- Auto-advance happens exactly at scene end; tap/hold/segment navigation must not double-skip, skip the auto-advance, or desync the progress segment from `sceneProgress` (segment fill ≡ clock progress, always).

**Words (typography integrity):**
- Headline word-pops stay in sync with their stagger (§9: 0.065s/word); accent marker blocks stay exactly behind their word at every moment of the pop (including grown-marker phase), at every font scale.
- Odometer digits must use tabular (equal) digit widths: the number's centre and the comma positions must not shift by a single pixel while digits roll; commas never roll.
- Projected labels (calendar month letters, tower-top glow anchor, clock centre + corner labels) are re-projected **every frame** — they must track their 3D anchors through camera moves with no lag or drift.
- Fitted text (genre names in bubbles, chart title/artist inside bar width−50, month song in its bar, summary names at max_width 270, CTA in its pill) must fit at the narrowest supported width (360dp) and at 1.3× font scale — shrink via the §9 `fit()` rule; overflow or clipping is a defect, never ship it.
- Cap-height anchoring (§9): baselines/cap-tops must land where §12 puts them on every font fallback (Anton/Montserrat metrics differ — verify, don't assume).

**Alignment (words × animation × screen):**
- Respect the Trosic shell every frame (§11C): nothing under the top 102.dp chrome, nothing in the bottom 72.dp reserve, 22.dp side padding honoured by the design-scale letterboxing; the summary card + CTA pill must be fully on-screen above the bottom reserve.
- 3D objects must not pop outside the frame except where §12 designs it (Scene 1 burst, Scene 7 scatter, Scene 9 row ejections, Scene 10 tunnel fly-through). Punch zoom must never reveal a background edge. The calendar dive keeps the gold tower framed; the clock ring centre stays framed; the split-flap portrait is fully visible inside the padded content box at both excursions of its sway.
- Verify at minimum: a narrow phone (360×800 dp class), a standard phone (412×915 dp class), a tall phone (19.5:9+), and in the 540×960 preview scale (§1). Screenshot each scene at ~5%, ~50% and ~95% of its duration on two sizes and inspect: text fit, label anchoring, edge clearance, overlapping elements (headline vs 3D objects — e.g. Scene 1 headline must end clear of the tile wall), progress segments vs brand row.
- Tolerances: projected anchors within 2 design px (at 1080 width) of their 3D points; centred texts centred on their specified x (540 design px = screen centre); no unintended overlaps between text blocks.

**Reporting:** list every flow/alignment defect you found and fixed (scene, timestamp, device size, cause, fix) in the README "QC log" and in your self-check (§"How you must respond"). "No defects found" without screenshots at the spot-check timestamps (§14) is not acceptable.

## 11E. WHERE YOU MAY USE YOUR OWN ENGINEERING KNOWLEDGE (BUGS IN THE PRESCRIBED TECHNIQUE)

§11B describes a proven approach for reproducing this 3D film in Compose. It is the **starting point, not a straitjacket**:

- If, on a real device/emulator/Android version/font-metric combination, any prescribed technique misbehaves — jank, clip/path artifacts, wrong text metrics, tessellation or slice seams on textured quads, broken `graphicsLayer` flips, density/scaling bugs, memory/GC hitches, vendor-specific Canvas quirks — **you must fix it using your own engineering knowledge** (a different drawing strategy, caching, a different flip implementation, safer text measurement, a cheaper fog/shadow approximation, etc.). Shipping a known bug because "the prompt prescribed that technique" is a failure.
- **Hard limits — what your own knowledge may never change:** the result must remain **3D animation in all 12 scenes** (no replacing a 3D scene with flat slides, no dropping camera moves, depth, fog or flips); scene content, text, data values, colours, branding (Trosic, §11C) and all timings/cameras values from §12 stay exact; §11D alignment tolerances still pass.
- **Clean work is mandatory:** deviations must land as clean, structured code — one responsibility per scene file, no copy-pasted hacks, no dead code, no leftover debug draws, lint-clean, comments explaining the 3D math where it is non-obvious. A clever hack that only you can maintain is a defect.
- **Disclose every deviation:** README section "Deviations & bug fixes" must list, per deviation: the area, the bug/evidence that forced it, the technique you used instead, and confirmation the visual result still matches §12. Undisclosed deviations fail the acceptance criteria. Known-sanctioned approximation areas remain: aberration fidelity and shadow softness (§11B.9, §11B.4) — everything else must match §12.

---

## 12. THE 12 SCENES

Common to every scene: `brand()` is drawn (ink colour per scene below); all 2D text sits on top of the 3D; each scene has the per-scene Look in its header.

---

### SCENE 1 — DAY: tiles spell the year (0.00–6.00)

**What the viewer sees:** Two rows of two giant pixel digits "20 / 26" fill the frame, each digit built from ~38px square album-art tiles. Tiles spiral in with spins and settle flat; the wall ripples gently; then every tile explodes outward into the cut. Cream background warming to yellow. Headline top-left, a "DAY n" pill counting to 365 at the bottom.

**Look:** `backdrop(blend(#f4efe1, #ffc61a, smooth(prog(t,4.7,0.9))))`, ambient 0.72, vignette 0.14, shadow_extent 13, shadow_strength 0.75 (default), fog off.

**Camera:** `front(30, yaw=mix(−0.30, 0.10, ease_in_out(prog(t,0,5.4))), pitch=0.04, zoom=mix(1.08, 0.98, ease_out(prog(t,0,4))))` — slow yaw sweep across the wall while pulling back slightly.

**Objects & motion:**
- Glyphs (5 wide × 7 tall bitmaps; `1` = filled cell, each cell = 2×2 tiles, step 0.415):
```
0: 01110 11011 11011 11011 11011 11011 01110
1: 00110 01110 00110 00110 00110 00110 01111
2: 01110 11011 00011 00110 01100 11000 11111
3: 11110 00011 00011 01110 00011 00011 11110
4: 00111 01111 11011 11011 11111 00011 00011
5: 11111 11000 11110 00011 00011 11011 01110
6: 01110 11000 11000 11110 11011 11011 01110
7: 11111 00011 00110 00110 01100 01100 01100
8: 01110 11011 11011 01110 11011 11011 01110
9: 01110 11011 11011 01111 00011 00011 01110
```
- Digit g (0..3, chars of "2026"): centre x = −2.45 (even g) or +2.45 (odd g); centre y = +2.0 (g<2) or −4.25 (g≥2). Tile position for glyph (row, col, sub dx,dy ∈{0,1}): `x = cx + (col·2+dx−4.5)·0.415`, `y = cy + (6.5−row·2−dy)·0.415`. All tiles sorted by build order key `x·0.55 − y` (diagonal sweep).
- Per tile i (order fraction `o = i/N`): `p = prog(t, −1.05 + o·3.8, 0.75)` (skip if p≤0 — so at t=0 roughly the first quarter is already in). `k = ease_out(p)`, `swirl = (1−k)·4.5`:
  - `sx = x·k + cos(o·14 + swirl)·7·(1−k)`
  - `sy = y·k + sin(o·14 + swirl)·9·(1−k)`
  - `sz = (1−k)·span(i,1,5,16)`
  - ripple (from 3.4s): `sz += sin(3.6t − (x+y)·0.55)·0.16·smooth(prog(t,3.4,0.6))`
  - burst (from 5.3s, `burst = ease_in(prog(t,5.3,0.7))`): `sz += burst·span(i,2,4,30)`; `sx += burst·x·span(i,3,0.6,2.2)`; `sy += burst·y·span(i,4,0.4,1.6)`
  - rotation: `rx = (1−k)·span(i,5,−4,4) + burst·span(i,6,−5,5)`; `ry = (1−k)·span(i,7,−4,4) + burst·span(i,8,−5,5)`; rz=0
  - size `= 0.385 · ease_back(min(1, p·1.6))`; tile `(size, size, 0.30)`, texture `(g·3 + (i//3)%3) % 12` (album_00–11), radius 0.05.
- 26 amber motes (`#f0a202`, seed 2, glow 0, size 0.08–0.24, depth −7..−3).

**Text:** brand INK. Headline `["Every single day", "you pressed play."]` start −1.2, INK, 112px, y=195, accent `("play", rgba(#ff3d2e), PAPER)`, out=5.55. Day pill: black rounded rect (300,1560)–(780,1690) r=65; inside, `"DAY {day}"` 66px display PAPER centred at (540,1596), where `day = 1 + int(364·clamp(t/3.4))` (counts to DAY 365 by t=3.4, then holds).

**Exit:** tile burst 5.3–6.0 into the (punch-only) cut at 6.0.

---

### SCENE 2 — MINUTES: the flat record and EQ ring (6.00–12.35)

**What the viewer sees:** A giant vinyl record lying flat like a turntable platter on a yellow floor, dropping in spinning and bouncing, then settling as the camera rises and pulls back to reveal it whole. 72 glossy EQ bars ring it on the floor, bouncing to a beat, pink↔blue. A black card at the bottom rolls up **48,213**.

**Look:** `backdrop(#ffc61a)`, ambient 0.62, vignette 0.18, shadow_extent 10, shadow_strength 0.85, fog off.

**Camera:** `orbit((0, 0, mix(2.6, 0, reveal)), mix(21, 39, reveal), mix(−0.9, 0.12, reveal) + (t−8)·0.025, mix(0.62, 0.92, reveal), fov=32, shift=(0, mix(0,−0.03,reveal)))` where `reveal = ease_in_out(prog(t,6.1,2.6))`. Opens close/low (target raised 2.6, dist 21, yaw −52°, pitch 35°) so the record overfills the frame; ends dist 39, pitch 53°, yaw ≈+7° plus a slow +0.025 rad/s drift.

**Objects & motion:**
- Record: `drop = ease_back(prog(t,6.0,0.9), 1.2)` (overshoot bounce landing), `leave = ease_in(prog(t,11.85,0.5))`, `spin = −2.3t`. Tile at `(0, 0.25 + (1−drop)·9 + leave·9, 0)`, size (8.2, 8.2, 0.22), rotation `(−π/2, spin, 0)` (flat, facing up, spinning like a turntable), texture `album_00` (the label), tint (0.055, 0.05, 0.07), mesh vinyl, gloss 0.55.
- Spindle: tile `(0, 0.40 + (1−drop)·9 + leave·9, 0)`, size (0.16, 0.34, 0.16), tint (0.86,0.86,0.9), radius 0.08, gloss 1.0.
- EQ ring: 72 bars, `a = i/72·2π`. Arrive `ease_back(prog(t, 6.45+i·0.011, 0.5))` (skip ≤0). `wave = (0.55+0.45·sin(0.7i+9t))·(0.55+0.45·sin(0.23i−4.1t))`; beat pulse `beat = exp(−((1.846t) mod 1)·4)`; height `h = (0.25 + 2.0·wave²·(0.55+0.45·beat))·arrive·(1−leave)`; ring radius `r = 4.75 + 6·leave`; colour `blend(#ff2e63, #2439ed, 0.5+0.5·sin(a+0.6t))`. Tile at `(sin a·r, h/2, cos a·r)`, size (0.25, max(0.05,h), 0.25), rotation (0, a, 0), radius 0.10, gloss 0.55.
- Floor: tile `(0,−0.05,0)` size (60,1,60) mesh floor (shadow catcher).

**Text:** brand INK. If t<10.2: headline `["One minute","led to another."]` start 6.25, INK 118px, out=10.02. Else headline `[f"That's {days} days", "without a pause."]` (→ "That's 33½ days") start 10.2, INK 118px, accent `("days", INK, PAPER)`, out=12.05. Minutes card (t≥8.2): `rise=ease_back(prog(t,8.2,0.5))`, `y = mix(2000,1420,rise)`; black rounded rect (100, y−45)–(980, y+285) r=56; odometer at (540, y+2) value 48213, 172px, start 8.3, duration 1.7, PAPER; label `"MINUTES OF MUSIC"` 34px black-face `#ffc61a` at (540, y+205).

**Exit:** record rises away (leave), bars shrink while ring expands; punch-only cut at 12.35 (bars wipe covers the join).

---

### SCENE 3 — CALENDAR: the year as a city, one tower erupts (12.35–18.80)

**What the viewer sees:** A heat-mapped city of 365 day-towers on a dark blue floor, seen from high above. Towers grow month by month. Then the camera dives to street level as the biggest day's tower springs sky-high in glowing gold while everything else dims to navy. A card shows its minutes.

**Look:** `backdrop(#111a70)`, ambient 0.55, vignette 0.30, shadow_extent 14, shadow_strength 0.80, fog off.

**Camera:** `orbit(blend((0,0.5,0),(1.5,4.2,−1.32),focus), mix(mix(84,72,prog(t,12.3,3)),44,focus), yaw, mix(0.82,0.36,focus), fov=28, shift=(0,mix(−0.08,−0.12,focus)))` where `focus = ease_in_out(prog(t,15.3,1.3))` and `yaw = mix(−0.62,−0.30,ease_out(prog(t,12.3,3.2))) + focus·0.62`. Phase 1: high god-view (dist 84→72, pitch 47°). Phase 2 (focus): fly to the peak tower (target its mid-height), dist→44, pitch→21°, yaw→+0.32.

**Objects & motion:**
- Day height generator: `n = month·31 + day` (month 0-based); `season = 0.5 + 0.5·sin(n/365·2π·2.2 + 0.8)`; `weekend = 0.55 if n%7 in (5,6) else 0`; `h = 0.2 + 2.3·(0.45·rnd(n,4)^1.5 + 0.35·season) + weekend·rnd(n,5)`.
- Heat colour: `_heat(v)`: `v=clamp(v)·5`, blend between ramp stops blue `#2b4cff`, cyan `#19c3ff`, green `#2ee6a6`, yellow `#ffd23f`, orange `#ff6b4a`, pink `#ff2e93`. Day colour = `_heat((h−0.2)/2.6)`.
- Grid: month 0..11 at `x = month−5.5`; day d at `z = (d−15)·0.66`; growth `p = prog(t, 12.3 + month·0.07 + day·0.022, 0.7)` (skip ≤0). Normal tower: size (0.76, h, 0.54), radius 0.09, gloss 0.4, colour blended toward `#17206b` by `focus·0.55`. Final height `h·ease_back(p)·(1−exit)` (min 0.06), `exit = ease_in(prog(t,18.35,0.45))`; tile centre y = h/2.
- Peak tower (month index 7, day index 13 = 14 August): `h += 7.4·spring(prog(t,14.3,1.1))`; colour blends to gold `#ffe14d` by `smooth(prog(t,14.3,0.4))`; glow `0.45·smooth(prog(t,14.3,0.5))`; size (0.86, h, 0.7).
- Floor: `(0,−0.02,0)` size (80,1,80).

**Text:** brand PAPER. Phase 1 (t<15.55): headline `["And one day got","completely out of hand."]` start 12.75, PAPER 100px, shadow 0.7, out=15.4. Month initials projected each frame at the city's front edge: `(x,y) = cam.project((month−5.5, 0, 10.86))`, text at (x, y+8) the first letter of the month abbreviation (J F M A M J J A S O N D), 30px black-face PAPER centred, alpha `smooth(prog(t,13.2,0.4))·(1−focus)`. Phase 2 (t≥15.55): headline `["14 August"]` (uppercased by headline) start 15.6, PAPER 210px, y=205, shadow 0.7, out=18.45. Gold halo: `glow(cam.project((1.5, (7.4+peakBaseH)·(1−exit), −1.32)), 110, rgba(#ffe14d), 0.45·smooth(prog(t,16.0,0.5))·(1−exit))`. Bottom card (t>16.1): `out2 = 1−smooth(prog(t,18.35,0.25))`; rect (110,1390)–(970,1660) fill `(8,10,44, int(225·out2·smooth(prog(t,16.1,0.3))))` r=48; if out2>0.9: odometer (540,1430) value 612, 130px, start 16.2, dur 1.0, gold; `rise((540,1590), "minutes • 4.6× your daily average", 33, t, 16.7, PAPER, anchor m, max_width 780)` (612/132 = 4.636 → "4.6").

**Exit:** all towers sink (exit ease-in from 18.35) under the bars wipe at 18.8.

---

### SCENE 4 — CLOCK: follow the sun (18.80–25.75)

**What the viewer sees:** 24 rounded pillars in a ring on a floor, heights = listening per hour. A gold hand sweeps around once like a day passing; a glowing sun by day / moon by night rides the rim; the sky itself runs through dawn→day→dusk→night and ends as night, locked on the 11 PM peak. Centre text counts the passing hour, then declares the listener type.

**Look:** `backdrop(sky(t))`, ambient 0.60 when sky dark else 0.66, vignette 0.22, shadow_extent 10, shadow_strength 0.75, fog off. Sky colour keyframes (time, colour): (18.8 `#0b0b30`) (20.0 `#2b1c55`) (20.8 `#f29a7a`) (21.6 `#ffe9bd`) (22.3 `#ffc56b`) (22.9 `#e8653f`) (23.35 `#7d1650`) (23.85 `#0a0826`), linearly blended between stops. When `luminance(sky) < 0.5`: 60 star motes `(1,0.95,0.8)`, seed 12, glow 1, size 0.02–0.08, depth −9..−6, area (9,15).

**Camera:** `orbit((0,0,0), mix(46,43,smooth(prog(t,18.8,6))), mix(−0.35,0.20,smooth(prog(t,18.8,6.8))), mix(1.15,0.92,ease_in_out(prog(t,18.8,2.0))), fov=29, shift=(0,−0.14))`. Opens steep (pitch 66°) and flattens to 53° while arcing yaw −20°→+11°.

**Objects & motion:**
- Sweep: `sweep = clamp((t−19.55)/3.9)`, `hour_f = sweep·24`; `settled = ease_in_out(prog(t,23.45,0.4))`; `hour = 23 if t≥23.55 else min(23, int(hour_f))`; `exit = ease_in(prog(t,25.3,0.45))`.
- Pillars i=0..23: `a = i/24·2π`; appear `p = ease_back(prog(t,18.8+i·0.028,0.6))` (skip ≤0); `level = HOURS[i]/100`; `seen = clamp(hour_f − i + 1)` (0 before the hand passes, 1 after); height `h = (0.3 + 2.7·level^1.6·seen)·p·(1−exit)`; colour `blend(#7a78b8, _heat(level), seen)`; if `i == hour`: `h += 0.7·(1−exit)`, colour gold `#ffe14d`, glow 0.5 (else glow 0). Ring radius `r = 4.25·(1+exit·0.9)`. Tile at `(sin a·r, h/2, −cos a·r)`, size (0.82, max(0.05,h), 0.82), rotation (0,−a,0), radius 0.2, gloss 0.5.
- Hand: `a = mix(hour_f, 23, settled)/24·2π`; tile `(sin a·2.85, 0.12, −cos a·2.85)`, size (0.13,0.16,1.5), rotation (0,−a,0), gold `#ffe14d`, radius 0.06, glow 0.6.
- Sun/moon: same angle a; daytime if `6 ≤ ((a/2π·24) mod 24) < 19`. Sphere size (0.85,0.85,0.85) at `(sin a·5.55, 0.65+0.25·sin(3t), −cos a·5.55)`, tint `#ffcf33` (day) or `#dfe6ff` (night), glow 0.75, gloss 0.8.
- Floor `(0,−0.02,0)` size (60,1,60).

**Text:** ink = PAPER if sky dark else INK; brand(ink). t<23.75: headline `["Follow the sun","around your day."]` start 19.0, ink 112px, out=23.6. t≥23.75: headline `["You are a","Night owl."]` start 23.8, PAPER 138px, accent `("Night owl", rgba(#ffe14d), INK)`, out=25.45. Centre: `(cx,cy) = cam.project((0,0.4,0))`; `shown = 1−smooth(prog(t,25.3,0.25))`; hour text at (cx, cy−75): label `"{h%12 or 12} AM/PM"`, 140px display centred, colour ink before 23.55 else gold, alpha `smooth(prog(t,19.3,0.3))·shown`, scale `1 + (0.18·exp(−(t−23.55)·7) if t≥23.55 else 0)`; sub-label at (cx, cy+75): `"PEAK HOUR"` (t≥23.55) else `"NOW PLAYING"`, 26px black-face, alpha `smooth(prog(t,19.5,0.3))·shown`. Corner labels projected at ring points radius 2.45: MIDNIGHT (0h), 6 AM (6h), NOON (12h), 6 PM (18h) — 21px bold, alpha `0.75·smooth(prog(t,19.4,0.4))·shown`, drawn 10px above the projected point.

---

### SCENE 5 — GENRES: bubbles with satellite tiles (25.75–31.95)

**What the viewer sees:** Five glossy spheres (genre colours) floating on pink, each ringed by 7 tiny album tiles orbiting it in 3D. Bubbles arrive smallest-first with a springy bounce, bob gently forever, show a counting % and the genre name inside. At the end they burst outward off-screen.

**Look:** `backdrop(#f4b8cf)`, ambient 0.56, vignette 0.16, shadow_extent 12, shadow_strength 0.50, light (−0.5,−0.75,−0.65), fog off. Plus 34 white motes (seed 21, glow 1, size 0.04–0.14, depth −9..−5).

**Camera:** `front(24)` — completely static. All motion is in the objects.

**Objects & motion:**
- Layout (centre px, radius px, arrival start), largest first in data order but arriving smallest first:
  Indie Pop (540,735) r275 start 28.7 · Afrobeats (300,1180) r222 start 28.0 · Electronic (795,1155) r196 start 27.3 · R&B (370,1550) r160 start 26.65 · Amapiano (735,1500) r140 start 26.15.
- Per bubble i: `p = prog(t, start, 0.9)` (skip ≤0); `k = spring(p)`; diameter `d = radius·2/100·k` world units at `at(px,py)` (so screen size matches the layout radius exactly). Bob: `px = cx + sin(1.9t+2.1i)·12`; `py = cy + cos(1.6t+1.3i)·15 − (1−ease_out(p))·260` (rises into place). Exit `burst = ease_in(prog(t,31.45,0.55))` adds `px += (cx−540)·burst·2.4`, `py += (cy−1100)·burst·2.0`.
- Bubble: sphere mesh, size (d,d,d), tint = genre colour, gloss 0.75.
- Satellites: 7 per bubble. `a = t·(0.9+0.15i)·(−1)^i + j/7·2π` (alternating orbit direction); orbit radius `r = d/2·1.16`; pos `(bubx + cos a·r, buby + sin a·r·0.32, sin a·r)` (tilted 3D ellipse); size `s = 0.17·k·(1−burst)` (vanish at burst); rotation `(a, 1.3a, 0)`; texture `(i·2+j) % 12` (album_00–11); radius 0.03.

**Text:** brand INK. Headline `["Turns out you","have a type."]` start 25.95, INK 122px, accent `("type", INK, PAPER)`, out=31.45. Per bubble (after `start+0.22`, fading out 31.4–31.55): alpha `smooth(prog(t,start+0.22,0.25))·(1−smooth(prog(t,31.4,0.15)))`; ink = INK if bubble colour luminance > 0.55 else PAPER; percentage `int(round(pct·ease_out(prog(t,start+0.2,0.9))))` drawn as `"{value}%"` display-size `radius·k·0.55` at (px, py − radius·k·0.34) with shadow 0.3; name uppercased at (px, py + radius·k·0.24), size `radius·k·0.15`, black face, fitted to max_width `radius·k·1.65`, shadow 0.3.

---

### SCENE 6 — ARTIST COUNTDOWN #5→#2: the split-flap portrait (31.95–38.00)

**What the viewer sees:** A big square portrait (860px) made of 64 physical tiles (8×8). At each rank the tiles flip over in a diagonal wave — rotating forward, swapping to the next artist's portrait mid-flip — while the whole background colour washes to that artist's colour. Big rank numeral and name bottom-left. The camera sways gently and nudges in at every flip.

**Look:** `backdrop(bg)` where bg blends from the previous artist's colour to the current one: `bg = blend(colour[idx−1], colour[idx], prog(t, start−0.15, 0.3))`; ambient 0.70, vignette 0.24, shadow_extent 10, shadow_strength 0.60, fog off. Plus 30 motes tinted `shade(bg, +0.45)`, seed 33, glow 1, size 0.05–0.2, depth −9..−4.

**Camera:** `front(26, yaw=sin((t−32)·1.25)·0.10, pitch=0.02, zoom=1 + 0.035·exp(−max(0,t−start)·5))` where `start` is the current flip time — a 3.5% zoom pulse decaying after each flip. front(26) is the widest lens in the film (strongest edge stretch).

**Objects & motion (split-flap):**
- Order is reversed artists: idx0 #5 Juno Park (flip time 32.0), idx1 #4 Aya Sol (33.9), idx2 #3 The Night Ferries (35.25), idx3 #2 Kofi Lumen (36.6), idx4 #1 Mara Vale (38.0 — Scene 7).
- Grid 8×8, total size 8.6 units, cell = 1.075 units (107.5px), centre at layout (540,910) → world (0, 0.5). Cell (row, col) base position: `x = cx + (col−3.5)·cell`, `y = cy + (row−3.5)·cell` (note: row 0 is the top row of the image; y increases upward in world, so row mapping uses the formula as written with uv_offset row/grid — build exactly as specified: texture slice `uv_offset=(col/8, row/8)`, `uv_scale=(1/8,1/8)`).
- Diagonal delay per cell: `delay = (col + (7−row))/14 · 0.28` (0–0.28s wave).
- Intro: `intro = prog(t, 32.0−0.15+delay, 0.6)` (skip ≤0); scale factor `k_in = ease_back(intro)`; `z = (1−ease_out(intro))·9` (tiles fly in from 9 units toward camera).
- Flip to artist k (k=1..4) at `ARTIST_TIMES[k]−0.22+delay`, duration 0.36, `p = ease_in_out(...)`: if p>0: if p≤0.5 → showing artist k−1 at angle `p·π` (0→90°); if p>0.5 → showing artist k at angle `p·π−π` (−90°→0°) (the sign snap at edge-on is invisible because the tile is edge-on at that instant); lift `z += sin(p·π)·1.3` (pops toward camera mid-flip); at p≥1 angle/lift reset to 0. Later flips override earlier ones.
- Tile: size `(cell·gap·k_in, cell·gap·k_in, 0.2)` with `gap = 0.985` flat / `0.93` mid-flip; rotation `(scatterRx, angle, 0)` (scatter 0 until Scene 7 exit); texture = `artist_<key of shown artist>`; radius 0.025; gloss 0.15.

**Text:** ink = INK if current artist colour luminance > 0.42 else PAPER. brand(ink). Headline `["Who was in your","ears the most?"]` start 32.0, ink 112px, out=37.8. Per rank (start = flip time): rank numeral `#{5−idx}` `pop` at (70,1385), 250px, start+0.08, anchor left; artist name uppercased `rise` at (390,1430), 84px display, start+0.16, max_width 620; sub-caption `"on repeat all year"` `rise` at (394,1545), 32px medium, start+0.24.

---

### SCENE 7 — TOP ARTIST WINNER #1 (38.00–41.75)

**What the viewer sees:** The split-flap completes its final flip to Mara Vale (red #ed2c1b background). The portrait is crowned with a "#1 ARTIST" pill, her name pops huge, minutes count up, the four runners-up appear as a thumbnail strip along the bottom, confetti bursts — then the entire portrait explodes into scattered tiles.

**Look & camera:** identical setup to Scene 6 (same continuous shot): bg = Mara red (blended in over 37.85–38.15), same motes, same front(26) sway, zoom pulse at 38.0.

**Objects & motion:** the same 64 split-flap tiles showing Mara's portrait. Confetti: `confetti(t, 38.15, origin (0, 0.8, 0.6), colours [#ffe14d, #ffffff, #19c3ff, #ff2e93], n=150, seed=5, power=1.05, life=3.0)`. Exit scatter from 41.3s: `scatter = ease_in(prog(t,41.3,0.45))`; each tile: `x += (x−cx)·scatter·1.6 + span(i,41,−2,2)·scatter`; `y += (y−cy)·scatter·1.6 + span(i,42,−2,2)·scatter`; `z += scatter·span(i,43,3,14)`; rotation x += `scatter·span(i,45,−5,5)`, y-angle += `scatter·span(i,44,−5,5)`.

**Text:** ink = PAPER (red luminance ≤ 0.42). brand(PAPER). Headline `["Your number one"]` start 38.05, PAPER 124px, centred x=540 anchor m, y=230, out=41.3. Pill `"#1 ARTIST"` at (540,405), 34px, start 38.3, fill PAPER, ink INK, face black. Name: `pop((540,1365), "MARA VALE", 176, t, 38.2, PAPER, shadow=0.35, out=41.3)`. Minutes: `value = int(6904·ease_out(prog(t,38.5,1.3)))`, `rise((540,1545), f"{value:,} minutes together", 40, t, 38.5, PAPER, anchor m, out=41.3)`. Runner-up strip: for j=0..3 over artists[1:] (#2 Kofi Lumen, #3 The Night Ferries, #4 Aya Sol, #5 Juno Park): `p = ease_back(prog(t,39.2+j·0.12,0.45))`; image centred (180+j·240, 1710), size 140·p, corner radius 28, alpha `fade = 1−smooth(prog(t,41.3,0.2))`; label `f"#{j+2} {name}"` 23px bold centred at (x,1795), alpha `smooth(prog(t,39.35+j·0.12,0.2))·fade`, max_width 225.

---

### SCENE 8 — SONG OF THE YEAR: the spinning mystery sleeve (41.75–48.65)

**What the viewer sees:** A lone sleeve spins wildly (3.5 turns), strobing between its cover (front) and a plain indigo back, slowing to a stop over a teal background. A gold "?" pulses below it. At the reveal (44.0) the sleeve slides left, a vinyl disc slides out from behind it and keeps spinning, two rings of mini covers orbit the sleeve, confetti bursts and rains, and the title/plays appear.

**Look:** `backdrop(blend(#0d0b2b, #08a69d, smooth(prog(t,43.95,0.35))))`, ambient 0.68, vignette 0.30, shadow_extent 10, shadow_strength 0.55, fog off.

**Camera:** `front(30, yaw=sin(t·0.7)·0.12, zoom=mix(1, 1.04, prog(t,44,4)))` — gentle sway ±6.9° and a slow 4% push-in after the reveal.

**Objects & motion:**
- Sleeve: `lift = ease_back(prog(t,41.75,0.8))`; `spin = π + 7π·ease_in_out(prog(t,42.0,2.25))` (3.5 turns, ease-in-out); post-reveal sway `sway = sin((t−44.25)·1.4)·0.22·smooth(prog(t,44.25,0.5))`; `angle = spin + sway`; `facing = cos(angle) > 0`. Size `5.6·lift·(1 + 0.12·exp(−max(0,t−44.2)·6) if t>44.2 else 1)`. Position `(x, y, 0)` with `x = −1.15·slide`, `y = 1.7 + sin(1.7t)·0.12 + exit·16` (cy = at(540,790).y = 1.7), `slide = ease_back(prog(t,44.35,0.9), 1.1)`, `exit = ease_in(prog(t,48.2,0.45))`. Rotation `(0, angle if facing else angle−π, 0)`; texture = song cover if facing else solid `#3d3a86`; size (size, size, 0.34), radius 0.1, gloss 0.2.
- Vinyl (once slide>0): at `(x + 3.05·slide, y, −0.35)`, size (5.15, 5.15, 0.12), rotation `(0, 0, −(t−44)·3.1)`, texture = song cover (label), tint (0.05,0.05,0.065), mesh vinyl, gloss 0.6.
- Orbit rings: 2 rings × 26 mini cover tiles. `orbit_p = ease_out(prog(t,44.2,1.2))`; ring r0: radius 4.7, size 0.42, angular speed +0.55; ring r1: radius 5.95, size 0.28, speed −0.38. Angle `a = i/26·2π + t·speed`; ellipse radius `r = baseR·orbit_p·(1+exit)`; pos `(cos a·r, cy + sin a·r·0.34 + cos a·r·0.1, sin a·r·0.85)`; rotation `(a·0.5, −a, a)`; texture `cover` of `SONGS[(i+ring)%5]`; radius 0.04.
- Confetti burst: `confetti(t, 44.22, (0, 1.7, 0.5), [#ffe14d,#ff2e93,#ffffff,#19c3ff], 140, seed=61, power=1.0, life=2.6)`.
- Steady confetti rain (90 pieces): `y = ((span(i,70,−11,11) − max(0,t−42)·span(i,71,0.8,2.4) + 11) mod 22) − 11` (wraps falling); `x = span(i,73,−7,7)`, `z = span(i,74,−7,−2)`; size `s = span(i,72,0.1,0.2)·smooth(prog(t,44,0.6))`, tile (s, 1.8s, 0.04); rotation `(t·span(i,75,−4,4), t·span(i,76,−4,4), 0)`; colours cycle `[#ffe14d,#ff2e93,#f2eddf,#0b4f6c]`; radius 0.02.

**Text:** ink = INK if t>44.1 else PAPER; brand(ink). Pre-reveal (t<44): headline `["And the song","you wore out?"]` start 41.9, PAPER 124px, out=43.75; `"?"` text at (540,1340), 300px display, gold `#ffe14d`, alpha `smooth(prog(t,42.3,0.3))`, scale `1+0.08·sin(11t)`. Post-reveal: headline `["You wore out","this one."]` start 44.05, INK 124px, out=48.25; `pop((540,1270), title.upper(), 196, t, 44.3, PAPER, shadow=0.5, out=48.2)` → "GLASS HOURS"; `rise((540,1500), artist, 50, t, 44.55, INK, anchor m, out=48.2)`; plays pill at (540,1630): `n = int(212·ease_out(prog(t,44.8,1.4)))`, `pill((540,1630), f"{n} PLAYS", 40, t, 44.8, INK, PAPER, 'black')` (drawn while t<48.25).

---

### SCENE 9 — TOP 5 CHART: bars with sampled colour (48.65–53.75)

**What the viewer sees:** Five chart rows on cream. Each row: a spinning cover thumbnail at left (which then gently rocks forever), a chunky rounded bar in a colour sampled from that cover growing to the right, title/artist inside the bar in white, plays count at the bar's end, and a rank dot. At the exit, rows fling off-screen alternating left/right.

**Look:** `backdrop(#f4efe1)`, ambient 0.74, vignette 0.12, shadow_extent 12, shadow_strength 0.50, fog off. Plus 26 pink motes `#ff5d8f` (seed 51, glow 0.6, size 0.06–0.2, depth −9..−5).

**Camera:** `front(24, yaw=mix(0.07,−0.02,smooth(prog(t,48.65,4))), pitch=0.03)` — nearly locked off.

**Objects & motion:** Row i (0..4): `start = 48.85 + i·0.34`, `py = 560 + 238i`. `exit = ease_in(prog(t,53.3,0.45))`; per-row push `push = exit·(14+2i)·(+1 if i odd else −1)` world units (alternating ejection).
- Bar (if width>20): `grow = ease_out(prog(t,start+0.15,1.1))`; `widthPx = (290 + 310·plays/topPlays)·grow`; tile at `(at(292+widthPx/2, py).x + push, at(...).y, −0.35)`, size `(widthPx/100, 1.86, 0.7)`, tint = sampled accent (below), radius 0.3 (→ hd mesh), gloss 0.45.
- Accent sampling: downscale cover to 24×24; pick the pixel maximising `(max−min)·(1−|sum/765 − 0.45|)` (most saturated, mid-brightness); then `while luminance > 0.33: shade −0.12` steps.
- Thumb: `p = prog(t,start,0.7)` (skip ≤0); `k = ease_back(p)`; tile at `(at(160,py).x + push, at(160,py).y, 0.1)`, size `(2k, 2k, 0.45)`, rotation `(0, (1−ease_out(p))·2π + sin(2t+i)·0.13, 0)` (spins in, then rocks ±0.13 rad forever), texture = song cover, radius 0.09.

**Text:** brand INK. Headline `["The songs you","kept closest."]` start 48.75, INK 116px, accent `("closest", rgba(#b00038), PAPER)`, out=53.35. Per row when `alpha = smooth(prog(t,start+0.3,0.25)) > 0.5` (all x shifted by `push·100` px): title at (322+pushPx, py−46) 46px black-face PAPER shadow 0.6, fitted to `max(120, widthPx−50)`; artist at (322+pushPx, py+20) 29px medium PAPER shadow 0.6, same fit; plays count `str(int(plays·grow))` at (292+widthPx+20+pushPx, py−27) 72px display INK; rank dot: INK circle r=30 at (66+pushPx, py−92) with white number `str(i+1)` 34px black-face centred at (66+pushPx, py−107).

---

### SCENE 10 — MONTHS: the frame tunnel (53.75–60.25)

**What the viewer sees:** You hurtle through an endless tunnel of giant square frames that twist as they approach, corner cubes spinning, on a background that changes colour every month. Every 0.54s a new month card pops centre-frame (its album art, edge-turned, settling flat) with the month name slamming in and a fistful of RGB-split punch. A black bar names that month's song; a 12-tick progress strip tracks the year.

**Look:** `backdrop(monthColour)`, ambient 0.68, vignette 0.30, shadow_extent 12, shadow_strength 0.75, **fog (34, 58)**, plus per-month post hits: `punch += 0.05·exp(−13·local)`, `aberration += 0.012·exp(−13·local)` where local = seconds since month change.

**Camera:** `front(34)` — static. The tunnel provides all the motion.

**Objects & motion:**
- Month timing: `MONTH_LEN = 6.5/12 ≈ 0.5417s`; `mi = int(clamp((t−53.75)/MONTH_LEN, 0, 11.999))`; `local = t − 53.75 − mi·MONTH_LEN`.
- Tunnel: `travel = (t−53.75)/MONTH_LEN·3.4`. 9 frames k=0..8 at `z = −28 + ((k·3.4 + travel) mod 30.6)`. Frame orientation twist (Z rotation): `twist = (z+28)·0.018·(+1 if mi odd else −1)` (alternating spiral direction per month). Frame colour `shade(bg, +0.28 if k odd else −0.30)`. Frame pieces (pre-rotation coords, half_w=6.4, half_h=10.4): top bar (0, +10.4) size (12.8, 0.42, 0.5); bottom bar (0, −10.4) same; left bar (−6.4, 0) size (0.42, 20.8, 0.5); right bar (+6.4, 0) same — each rotated by twist around centre (rotate the x,y offsets by twist, tile rz=twist), radius 0.2, gloss 0.35.
- Corner cubes: at the 4 frame corners (rotated by twist), z+0.2, size (1.25,1.25,0.6), rotation rz = `twist + 1.5t` (fast spin), texture `album_{(mi+j+k)%12}`, radius 0.1.
- Month card: `k = ease_back(prog(local,0,0.28), 2.2)`; tile at `at(540,940)`, z=0, size `(5.4k, 5.4k, 0.5)`, rotation `(0, (1−ease_out(prog(local,0,0.3)))·1.1 + 0.1, (mi%2·2−1)·0.07)` (starts ~68° edge-turned, settles to 0.1 rad yaw, alternating ±0.07 tilt); texture = the month song's cover if that song is in SONGS, else `album_{mi:02d}`; radius 0.11, gloss 0.2.

**Text:** ink = INK if month colour luminance > 0.42 else PAPER; brand(ink). `"ON REPEAT IN"` (540,200) 36px black-face ink centred. Month full name uppercased at (540,265) 190px display ink centred, shadow 0.3, scale `1+0.22·exp(−13·local)`. Song bar: black rounded rect (90,1290)–(990,1440) r=75; song title 62px black-face PAPER centred at (540,1340), fitted max_width 800. Progress strip: for i=0..11, `x = 138+73i`: rect (x−26,1540)–(x+26,1554) r=7 filled ink at alpha 255 if i≤mi else 70; abbreviation text (x,1575) 19px black-face ink centred, alpha 1 if i==mi else 0.5.

---

### SCENE 11 — LIBRARY TOTALS: floating edge albums (60.25–64.00)

**What the viewer sees:** 96 small album cubes drift and tumble around the edges of a dark navy frame (centre kept clear), rising and wrapping. Three outlined stat cards stack up centre-frame — different songs, albums, artists — numbers rolling in each.

**Look:** `backdrop(#14102e)`, ambient 0.66, vignette 0.35, shadow_extent 14, shadow_strength 0.40, **fog (34, 54)**.

**Camera:** `front(32, yaw=sin((t−60)·0.5)·0.08)` — one slow sway across the scene.

**Objects & motion — floating library** (shared with Scene 12; `_floating_library(t, n, start, seed, dim)`):
- `p = ease_out(prog(t,start,1.1))` (entrance: positions scale from centre outward).
- Per cube i: `side = −1 if i odd else +1`; `z = span(i,seed,−16,2)`; `x = side·span(i,seed+1,4.3,7.5)·(1−z·0.035)`; `y` rises and wraps: `((span(i,seed+2,−14,14) + t·span(i,seed+3,0.3,1.1) + 14) mod 28) − 14`; entrance scaling `x *= (0.15+0.85p)`, `y *= p`; size `s = span(i,seed+4,0.55,1.25)`, tile `(s, s, s·0.24)`; rotation `(t·span(i,seed+5,−0.7,0.7), t·span(i,seed+6,−0.9,0.9), span(i,seed+7,−1,1))`; texture `album_{i%12}`; tint `(dim,dim,dim)`; radius 0.08.
- This scene: `_floating_library(t, 96, 60.2, 80, 0.85)`.

**Text:** brand PAPER. Headline `["Your library got","seriously big."]` start 60.35, PAPER 112px, centred (540, anchor m), out=63.75. Stat cards (value, label, colour, start): (1284, "DIFFERENT SONGS", `#ffd21f`, 60.45), (476, "ALBUMS", `#19d3c5`, 61.25), (312, "ARTISTS", `#ff5b7f`, 62.05). For card i at `y = 590 + 350i`: `p = ease_back(prog(t,start−0.15,0.45))` (skip ≤0); `half = 390·p·(1−ease_in(prog(t,63.7,0.25)))`; rounded rect (540−half, y−45)–(540+half, y+270) fill `(10,8,28,222)` r=52, outline = card colour width 4; only when `half > 385`: odometer (540, y−2) value, 170px, start = stat start, duration 0.95, card colour; label text (540, y+208) 34px black-face PAPER centred.

---

### SCENE 12 — SUMMARY: the share card (64.00–72.00)

**What the viewer sees:** 110 floating album cubes drift at the edges of a red background while the big cream summary card rises into centre frame and scales up with a bounce. Inside the card, every block staggers in: title, top-artist photo, minutes odometer, days pill, two top-5 lists sliding in, a facts grid, a 100-bar histogram growing left-to-right, footer. Confetti bursts over it at 65s. At 68s a pulsing black call-to-action pill appears below the card and keeps breathing to the final frame.

**Look:** `backdrop(#e8372a)`, ambient 0.68, vignette 0.30, shadow_extent 14, shadow_strength 0.40, **fog (36, 60)**.

**Camera:** `front(32, yaw=sin((t−64)·0.45)·0.07)` — slow sway. Note: the card is **not** a 3D object — it is a full-frame 2D overlay image scaled/translated as one layer (below), floating over the 3D library.

**Objects & motion:** `_floating_library(t, 110, 64.0, 140, 1.0)`; confetti `confetti(t, 65.0, (0,5.5,1), [#ffe14d,#ff2e93,#19c3ff,#ffffff], 160, seed=90, power=1.1, life=3.2)`.

**The card image** (920×1475 within card rect (80,130)–(1000,1605); drawn in 2D with internal staggered animations; `row(n) = 64.55 + 0.14n`; red `#e02d1e`, grey `#6c675c`, cream `#f7f3e8`):
- Drop shadow: rect (90,152)–(1010,1627) fill `(0,0,0,90)` r=56. Card: rect (80,130)–(1000,1605) cream r=56.
- `rise((140,185), "My 2026", 150, display INK, row(0))`
- `rise((143,362), "in sound", 66, black-face red, row(1))`
- Top artist image: `artist_mara`, centred (815,312), size `250·ease_back(prog(t,row(1),0.5))`, radius 36.
- Rule: rect (140,468)–(940,472) INK.
- `rise((143,500), "Minutes listened", 27, grey, row(2))`
- Odometer (140,548) value 48213, 140px, start row(2), duration 1.2, INK, anchor left.
- Pill `"33.5 days"` (`f"{33.48:.1f} days"`) at (810,612), 27px, start row(4), fill INK, text PAPER, face black.
- Rule: rect (140,725)–(940,729) INK.
- Two columns at x=143 and x=563: heads `"Top artists"` / `"Top songs"` `rise` (x,757) 27px grey row(3). Entries i=0..4 at `y = 808+70i`: `a = prog(t, row(4+i·0.5), 0.35)` (skip ≤0), `dx = (1−ease_out(a))·60` (slides in from right); thumbnail 54px r=12 at (x+dx, y) alpha `ease_out(a)`; rank number (x+70+dx, y+17) 27px black-face red alpha `ease_out(a)`; name (x+106+dx, y+17) 29px bold INK alpha `ease_out(a)`, fitted max_width 270. Artist column names have a leading "The " stripped ("Night Ferries").
- Rule: rect (140,1177)–(940,1181) INK.
- Facts 2×2 (label grey 25px `rise` at row(7+i·0.5); value INK 43px black-face `rise` 0.06s later, fitted max_width 380): positions x=143/563, y=1210/1315 (label), value y+38. Facts: ("Top genre", "Indie Pop"), ("Biggest day", "14 August"), ("Peak hour", "11 PM"), ("Top album", "Low Orbit").
- Histogram: `rng = Random(365)`; 100 bars, `h = rng.randint(10,58) + int(22·sin(i·0.31)²)`; bar 61 forced `h=112` (the peak, drawn red; all others grey `#6c675c`); `h *= ease_out(prog(t, row(9)+i·0.006, 0.4))`; bar i at `x = 143 + i·7.97`, rect (x, 1520−h)–(x+5, 1520) r=2.
- Footer: `rise((143,1548), "Night owl", 30, black-face INK, row(11))`; `rise((937,1548), "Trosic Replay 26", 27, grey, row(11), anchor right)`.

**Card entrance:** `p = ease_back(prog(t,64.1,0.75), 1.1)`; if p>0, composite the card layer with `scale = mix(0.86,1,p)·breathe`, `offset = (0, (1−p)·1500 − 35)`, `pivot = (540, 867.5)`, where `breathe = 1 + 0.006·sin((t−66)·2.1)·smooth(prog(t,67,1))`.

**CTA pill:** if t>68.0: `a = ease_back(prog(t,68,0.5))`, `pulse = 1+0.035·sin(6.2t)`; black rounded rect centred (540,1645), half-width `420·a·pulse`, half-height `55·pulse`, r=60; text `"DROP YOUR #1 ARTIST BELOW"` (540,1631) 37px black-face PAPER centred, alpha `clamp(a)`, fitted max_width 770. It pulses until the end at 72.0.

---

## 13. PER-SCENE LOOK TABLE (quick reference)

| Scene | Background | Ambient | Vignette | Shadow ext / strength | Fog | Special light |
|---|---|---|---|---|---|---|
| 1 Day | cream→yellow (animated) | 0.72 | 0.14 | 13 / 0.75 | off | — |
| 2 Minutes | #ffc61a | 0.62 | 0.18 | 10 / 0.85 | off | — |
| 3 Calendar | #111a70 | 0.55 | 0.30 | 14 / 0.80 | off | — |
| 4 Clock | sky(t) animated | 0.60 dark / 0.66 light | 0.22 | 10 / 0.75 | off | stars when dark |
| 5 Genres | #f4b8cf | 0.56 | 0.16 | 12 / 0.50 | off | light (−0.5,−0.75,−0.65) |
| 6–7 Artists | artist colour (blended) | 0.70 | 0.24 | 10 / 0.60 | off | — |
| 8 Song | navy→teal (animated) | 0.68 | 0.30 | 10 / 0.55 | off | — |
| 9 Chart | #f4efe1 | 0.74 | 0.12 | 12 / 0.50 | off | — |
| 10 Months | month colour (changes) | 0.68 | 0.30 | 12 / 0.75 | **34–58** | per-month punch/aberration |
| 11 Totals | #14102e | 0.66 | 0.35 | 14 / 0.40 | **34–54** | — |
| 12 Summary | #e8372a | 0.68 | 0.30 | 14 / 0.40 | **36–60** | — |

## DELIVERABLES — WHAT THE BUILDER MUST HAND BACK

1. A **complete Android Studio project** (not snippets): settings/build scripts, Gradle wrapper, `app` module, manifest, resources, fonts, and every source file needed to build and run. Chosen layout (adapt names only if your toolchain requires it):
   - `app/src/main/java/app/trosic/MainActivity.kt` — player shell, clock, controls (§11A)
   - `app/src/main/java/app/trosic/data/ReplayData.kt` — models + demo repository (§2, §11A)
   - `app/src/main/java/app/trosic/engine/Camera.kt` — §4 math (front/orbit/project); `Easing.kt` — §5; `SceneGraph.kt` — tile/projection helpers (§6, §11B)
   - `app/src/main/java/app/trosic/scenes/Scene01Day.kt … Scene12Summary.kt` — one file per scene, implementing §12 exactly, each exposing `Scene(tLocal, data, reducedMotion)` content
   - `app/src/main/java/app/trosic/ui/` — progress segments, end state (Replay/Share), settings (Reduce motion, Haptics), share export (§11A)
   - `app/src/main/res/font/` — Anton + Montserrat font resources (or font-family equivalents) per §9
   - `app/src/test/...` — unit tests (below)
   - `README.md` at project root: how to build (`./gradlew assembleDebug`), how to run, how to preview each scene, where demo data lives and how to swap in real data — **plus the mandatory "QC log" (§11D) and "Deviations & bug fixes" (§11E) sections**.
2. **Unit tests** covering: each easing function at known inputs (§5 formulas — assert exact values, e.g. `ease_back(0.5)`, `spring(1)=1`, `smooth(0.5)=0.5`); camera equivalence points (§11B.1); odometer digit-settle logic (§9); scene order and that scene durations sum to 72.00 (§11A).
3. The app builds **offline after first dependency sync**, launches straight into Scene 1, plays all 12 scenes, and exports the summary PNG.

## ACCEPTANCE CRITERIA (pass/fail — the builder must self-check against this list)

- [ ] `./gradlew assembleDebug` succeeds; app installs and launches directly into the **Replay 26** player (no login/onboarding/network).
- [ ] All **12 scenes** play in order with the exact durations in §11A (72.00s total for a full pass), Wrapped progress segments fill correctly, and segment-tap / tap-left-right / hold-to-pause / auto-advance all work.
- [ ] Every scene matches §12: same camera moves, same objects, same timings, same colours, same text (sizes/positions/animations), same exits. Spot-check frames at **t = 2, 5, 9.5, 11.5, 14.5, 17.8, 22, 25, 30, 33, 40, 46.5, 52, 56.5, 63, 70** against the §12 descriptions.
- [ ] 3D reads as 3D: perspective cameras (§4/§11B), lit/shaded boxes, spinning vinyl label = cover art, split-flap flips on Y, tunnel fly-through — not flat cards sliding on a page.
- [ ] Post punch (and best-effort aberration) on cuts; bars/slats wipes at the 8 mapped cuts (§11); no wipe at 6.00/60.25.
- [ ] Demo data (§2) drives every number on screen through the data layer; replacing the demo repository changes the whole film with zero scene-code edits.
- [ ] End state: **Replay** restarts at Scene 1; **Share** exports a 1080×1920 PNG of the summary card (§12 Scene 12 layout, histogram seed 365) via the share sheet; Save also available.
- [ ] Reduce-motion and Haptics toggles work (§11A); portrait locked; graceful on back-press/background (clock pauses).
- [ ] Smooth playback (target 60 fps on emulator/mid-range device); static layouts precomputed, no per-frame allocation hotspots.
- [ ] No use of Spotify branding/assets; branding shown is Trosic / Replay 26.
- [ ] Trosic shell measurements applied (§11C): 22.dp side padding, 102.dp top chrome inset, 72.dp bottom reserve, uniform 1080×1920 design scaling, 1080×1920 share export; December gate present but bypassed in demo mode.
- [ ] **Flow/alignment QC performed and logged (§11D):** every scene inspected at ~5/50/95% on two screen sizes; wipes cover cuts with no flash frames; exits complete before boundaries; projected labels track anchors every frame; odometer digits do not shift layout; fitted texts fit at 360dp width and 1.3× font scale; nothing clipped by chrome/reserve/edges except designed exits. QC log (scene, timestamp, size, defect, fix) present in README.
- [ ] **Deviations disclosed (§11E):** every place the builder's own technique replaced a prescribed one lists the bug found, the evidence, the replacement technique, and confirmation the §12 visual/timing result is unchanged; the result is still 3D animation and clean, lint-passing code in all 12 scenes. Zero undisclosed deviations.

## HOW YOU MUST RESPOND (output format for the builder)

Do not reply with a plan, a summary, or partial code. Respond with, in order:

1. **Project tree** — every file that will be created.
2. **Every file in full** — complete, compilable source/resources, file by file, in the order above. No `// TODO`, no elided blocks, no "similar to above".
3. **Build & run steps** — exact commands (`./gradlew assembleDebug`, install/run), and how to jump to a specific scene for preview (e.g. a debug deep-link/argument `scene=N` average users never see, or segment tapping).
4. **Self-check** — confirm each Acceptance Criterion above, and report: (a) the §11D QC log — flow/alignment defects found and fixed, per scene; (b) every §11E deviation — bug found, evidence, replacement technique, and why the §12 result is unchanged (aberration and shadow softness remain the only sanctioned approximations); (c) spot-check screenshots at the §14 timestamps on two screen sizes. Undisclosed deviations or an empty QC log fail delivery.

---

## 14. BUILD & VERIFY CHECKLIST

1. Deterministic: rendering the same `t` twice gives identical pixels. All randomness via `span/rnd` or the one seeded `Random(365)`.
2. `front()` cameras map z=0 so 100px = 1 unit: a tile placed at `at(px,py)` and 2D text at (px,py) coincide.
3. Text always on top of 3D (overlay composited last, except wipes which are also overlay elements drawn in the same pass after scene text).
4. Every `prog()` window, stagger and easing above reproduced exactly — bounce overshoots are load-bearing (ease_back defaults 1.7; record drop 1.2; song slide 1.1; month card 2.2; summary card 1.1).
5. Cut punch present at all 10 cuts; wipes only at the 8 mapped cuts.
6. Spot-check frames at t = 2, 5, 9.5, 11.5, 14.5, 17.8, 22, 25, 30, 33, 40, 46.5, 52, 56.5, 63, 70 against the descriptions in §12.
7. Final film: exactly 72.0s, no scene content before 0 or after 72.

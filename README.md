<p align="center">
  <img src="./trosic_readme_banner.svg" alt="Trosic 3D Banner" width="100%" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Icons-10_Themes-00C4FF?style=for-the-badge" alt="10 Themes" />
  <img src="https://img.shields.io/badge/Format-Pure_Vector_SVG-A238FF?style=for-the-badge" alt="Pure Vector SVG" />
  <img src="https://img.shields.io/badge/Android-Adaptive_108dp-14B866?style=for-the-badge" alt="Android Adaptive Ready" />
</p>

<p align="center">
  <strong>Trosic</strong> is a sharp, zero-blur 3D music app identity built around an eighth note with a subtle curved <strong>t</strong> ribbon crossbar—packaged with 10 launcher themes and an interactive Three.js previewer.
</p>

---

## Interactive 3D Preview

GitHub strips live WebGL inside `README.md`, so host `trosic_3d_studio.html` on **GitHub Pages** to let visitors orbit the 3D icon, switch finishes, and cycle through all 10 palettes:

> **[Launch Live 3D Theme Studio →](https://chiok999.github.io/assests-for-trosic/trosic_3d_studio.html)**

---

## 10 Adaptive Icon Themes

Every variant uses a `108×108` Android adaptive icon canvas with the sculpted foreground artwork centered strictly inside the `66dp` inner safe zone (so circle, squircle, and teardrop launcher masks never clip it).

| # | Display Name | Background Hex | Accent Hex | Folder |
|---|---|---|---|---|
| 01 | **Midnight** | `#0C1F3F` | `#00C4FF` | `01_midnight/` |
| 02 | **Electric** | `#18151D` | `#A238FF` | `02_electric/` |
| 03 | **Ocean** | `#0D2633` | `#14D1E3` | `03_ocean/` |
| 04 | **Emerald** | `#112219` | `#14B866` | `04_emerald/` |
| 05 | **Gold** | `#1C1D20` | `#D9A938` | `05_gold/` |
| 06 | **Crimson** | `#241115` | `#E01B2C` | `06_crimson/` |
| 07 | **Sunset** | `#17202B` | `#FF673D` | `07_sunset/` |
| 08 | **Neon Pink** | `#21121E` | `#FF1E8A` | `08_neon_pink/` |
| 09 | **Acid Lime** | `#1A2026` | `#C7F000` | `09_acid_lime/` |
| 10 | **Pearl** | `#EEF0F4` | `#1C1F26` | `10_pearl/` |

---

## Repository Assets

- `trosic_readme_banner.svg` — Animated floating 3D header banner (pure CSS keyframes, no JS)
- `trosic_3d_studio.html` — Interactive real-time 3D WebGL viewer (Three.js)
- `trosic_android_adaptive_icons/` — Android `foreground.svg`, `background.svg`, `monochrome/trosic_monochrome.svg`, and `manifest.json`
- `trosic svgs and images/` — Standalone `1024×1024` full 3D vector SVGs and renders

## Quick Setup (Android)

1. Import each desired folder's `foreground.svg` and `background.svg` (or use `background_hex` from `manifest.json`) into Android Studio's **Vector Asset** tool.
2. Import `monochrome/trosic_monochrome.svg` for Android 13+ themed icon support.
3. Wire each variant as an `<activity-alias>` backed by its adaptive icon XML in `res/mipmap-anydpi-v26/`.

Here is the complete, copy-paste-ready UI spec for both the **Dark** and **Light** **Trosic** sign-in screens so your coding agent can build them with matching proportions, spacing, elevation, and color tokens (Jetpack Compose / Material 3 friendly).

---

### 1. Screen Architecture (Both Modes)

* **Edge-to-edge layout:** Draw background gradients behind both the status bar and navigation bar. Apply light status bar icons on Dark mode and dark status bar icons on Light mode. Use `statusBarsPadding()` at the top and `navigationBarsPadding()` inside the bottom sheet padding.
* **Two-zone vertical split (`Column`, `fillMaxSize()`):**
1. **Upper Hero Zone (`Modifier.weight(1f)`):** Vertically and horizontally centered branding block (logo + wordmark + headline + subtitle).
2. **Lower Action Sheet (`Surface`, `fillMaxWidth()`):** Fixed-height, content-wrapping rounded-top card anchored flush to the bottom edge with **28dp** top corner radii (`RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)`), **0dp** bottom corner radii, and **24dp** horizontal inner padding.



---

### 2. Element-by-Element Sizing & Spacing

| Element | Size / Dimensions | Typography / Style | Spacing |
| --- | --- | --- | --- |
| **Ambient Halo (behind icon)** | `240dp × 240dp` circle | Radial gradient fading from center color to `Transparent` | Centered directly behind the app icon |
| **3D App Icon** | `96dp × 96dp` | Rounded square (`22dp` corner radius) showing the crisp Midnight/Cyan 3D Trosic icon | `16dp` below to wordmark |
| **Wordmark (`Trosic`)** | Wrap content | `34sp`, ExtraBold (`800`), tracking `-0.8sp`, centered | `24dp` below to headline |
| **Headline (`Your music, in one place.`)** | Wrap content | `22sp`, Bold (`700`), tracking `-0.4sp`, centered | `6dp` below to subtitle |
| **Subtitle (`Stream from Deezer or play local music.`)** | Wrap content | `14sp`, Regular (`400`), line height `20sp`, centered | Inside hero zone (minimum `24dp` clearance above sheet) |
| **Bottom Sheet Card** | `fillMaxWidth()`, wrap content | Top corners `28dp`, `1dp` top hairline border; inner padding `start=24dp, end=24dp, top=28dp, bottom=24dp + navBar` | Anchored to bottom |
| **1. `Connect account` (Primary Pill)** | `fillMaxWidth()`, height `54dp` | Full pill (`RoundedCornerShape(50)`), leading `Person` icon (`20dp`), label `16sp` SemiBold (`600`), icon-to-text gap `10dp` | `10dp` below to caption |
| **Session Caption (`Keeps only the session needed for playback`)** | Wrap content, centered | `12.5sp`, Regular (`400`), centered | `20dp` below to ARL pill |
| **2. `Paste cookies manually` (Tonal Pill)** | `fillMaxWidth()`, height `50dp` | Full pill (`RoundedCornerShape(50)`), subtle `1dp` border, leading `Key` icon (`18dp`), label `15sp` Medium (`500`), gap `10dp` | `18dp` below to divider |
| **`or` Divider Row** | `fillMaxWidth()`, height `20dp` | Two `1dp` horizontal lines (`weight(1f)`) flanking centered `or` text (`12sp`, Medium, `12dp` horizontal padding) | `18dp` below to offline button |
| **3. `Continue offline` (Outlined Pill)** | `fillMaxWidth()`, height `50dp` | Full pill (`RoundedCornerShape(50)`), `1.2dp` border, transparent fill, leading `WifiOff` icon (`18dp`), label `15sp` Medium (`500`), gap `10dp` | Bottom of sheet |

---

### 3. Color Tokens (Dark vs. Light)

| Token | Dark UI | Light UI |
| --- | --- | --- |
| **Hero Top Background** | `#060D1A` | `#F4F7FB` |
| **Hero Bottom Background** | `#0A1424` | `#E6EFFA` |
| **Hero Radial Icon Glow** | `#00C4FF` at `18%` alpha → `0%` | `#00C4FF` at `14%` alpha → `0%` |
| **Wordmark & Headline Text** | `#FFFFFF` | `#0C1F3F` |
| **Subtitle Text** | `#94A3B8` | `#5B6B82` |
| **Bottom Sheet Fill** | `#111B2E` | `#FFFFFF` |
| **Bottom Sheet Top Hairline Border** | `#FFFFFF` at `10%` alpha | `#0C1F3F` at `8%` alpha |
| **Bottom Sheet Shadow** | None (relies on border + surface contrast) | Soft upward shadow (`#0C1F3F` at `10%`, `elevation = 16.dp`) |
| **Primary Button Fill (`Connect account`)** | `#00C8FF` | `#0C1F3F` |
| **Primary Button Content (Text + Icon)** | `#041526` | `#FFFFFF` |
| **Session Caption Text** | `#8A99B0` | `#64748B` |
| **ARL Pill Fill (`Paste cookies manually`)** | `#1C2942` | `#EEF3FA` |
| **ARL Pill Border (`1dp`)** | `#2D3F61` | `#D7E2F0` |
| **ARL Pill Text** | `#FFFFFF` | `#0C1F3F` |
| **ARL Pill Key Icon** | `#94A3B8` | `#1C4E80` |
| **Divider Line** | `#FFFFFF` at `12%` alpha | `#0C1F3F` at `10%` alpha |
| **Divider `or` Text** | `#7E8DA3` | `#7A889B` |
| **Offline Button Fill** | `Transparent` | `Transparent` |
| **Offline Button Border (`1.2dp`)** | `#31425E` | `#CBD5E1` |
| **Offline Button Content (Text + Icon)** | `#E2E8F0` | `#0C1F3F` |

---

### 4. Implementation Rules for the Coding Agent

* **One shared composable / layout:** Build a single `SignInScreen(darkTheme, onConnectAccount, onPasteCookies, onContinueOffline)` driven by a `SignInColors` token data class—never duplicate the screen markup for light and dark.
* **No oversized background watermarks or clutter:** Keep the hero gradient smooth and clean; only place the soft radial cyan glow directly behind the `96dp` 3D app icon so the branding pops without looking busy.
* **Correct visual grouping:** Keep **Connect account** + **Keeps only the session needed for playback** + **Paste cookies manually** tightly stacked *above* the **`or`** divider so users immediately understand the cookie pill is an alternative Deezer sign-in method, and **Continue offline** sits alone *below* the divider for local playback.
* **Interactive polish:** Use `Indication` / Material 3 ripples clipped to `RoundedCornerShape(50)` on all three pills so press feedback respects the capsule shape. Add a subtle disabled/loading spinner state inside **Connect account** while opening the Deezer auth flow.
* **Responsive fallback (small screens / landscape):** Wrap the hero + sheet or allow subtle vertical scrolling on short screens (`<= 640dp` height) so buttons never get clipped or overlap the headline.
* **System bars:** Keep the gesture pill / 3-button nav bar blending seamlessly with the bottom sheet background (`#111B2E` on Dark, `#FFFFFF` on Light).

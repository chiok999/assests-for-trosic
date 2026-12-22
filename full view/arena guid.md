Here is the full, implementation-ready summary of every change across all three redesigned **Trosic** screens so your coding agent can build them cleanly and consistently.

---

### Shared Changes Across All 3 Screens

* **4-tab bottom navigation bar:** Replace BitChord's 5-tab bar (`Home`, `Explore`, `Radio`, `Library`, `Search`) with Trosic's 4-tab bar: **Home**, **Explore**, **Library**, and **Favourites** (heart icon). Highlight the active icon and label in Midnight Navy (`#0C1F3F`)—or bind it dynamically to the user's selected **Trosic** theme accent—inside a soft rounded pill surface.
* **Floating mini-player:** Keep the rounded floating white pill right above the bottom nav bar showing album art thumbnail, track title (`Options`), artist (`NF`), and Play/Pause + Skip Next icons. Add slight bottom list padding so scrollable content clears both the mini-player and nav bar.
* **Brand identity swap:** Replace every BitChord wave icon, wordmark, and YouTube Music/Spotify reference with the **Trosic** 3D rounded-square icon (Midnight Navy + Electric Cyan curved-**t** note), the white curved-**t** note glyph inside dark cards, and **Deezer** branding.

---

### 1. Home Screen (Offline State)

* **Top bar:**
* Left: `32dp`–`36dp` 3D **Trosic** app icon + bold dark navy **`Trosic`** wordmark (`#0C1F3F`).
* Next to wordmark: Keep the compact red **`REPLAY '26`** pill (`▶`).
* Right: Circular light-gray profile icon button.


* **Deezer sign-in banner card:**
* Replace *"Sign in to YouTube Music"* with **`Sign in to Deezer`**.
* Background: Smooth deep midnight-navy → electric-purple/cyan gradient card (`20dp`–`24dp` corner radius).
* CTA pill: White rounded button with colorful equalizer mark reading **`Connect Deezer`**.


* **Section swap (`Top Picks for You` → `On Your Device`):**
* Replace online-only editorial picks with offline-capable horizontal cards built from local storage and play history:
* **Card 1 — `Recently Played`:** Subtitle *"Pick up where you left off"*, Midnight Navy → Electric Cyan gradient, white clock/history icon + small white **Trosic** curved-**t** note mark at top right.
* **Card 2 — `Local Shuffle`:** Subtitle *"Play all device tracks"*, deep indigo-purple → teal gradient, white shuffle icon at top right.
* **Additional cards in the horizontal row:** `Most Played`, `Recently Added`, `Downloads`, and `Folders`.


* When a user connects **Deezer**, switch this section back to **`Top Picks for You`** (or keep **`On Your Device`** right below it).



---

### 2. Library Screen

* **Top bar:** Right-aligned pill housing the **History** (clock) and **Profile** icons; large bold **`Library`** headline on the left.
* **Listening stats carousel (`YOUR LISTENING EXPERIENCE`):**
* Background: Deep Midnight Navy → Obsidian gradient with subtle cyan edge accent (`20dp` rounded corners), horizontal pager/carousel with the next card peeking cleanly on the right edge.
* Top right icon: Replace the BitChord wave mark with the crisp white **Trosic** curved-**t** note icon.
* Copy swap: Change **`BITCHORD LISTENER`** → **`TROSIC LISTENER`** on **every** card in the carousel (Minutes Listened, Top Song, Top Artist, Top Album).
* Stats layout: Eyebrow `YOUR LISTENING EXPERIENCE`, bold large metric (`81` / `Options` / artist / album), label (`MINUTES LISTENED` / `TOP SONG`), bottom-left `TROSIC LISTENER` + play count (`19 plays · All time`), bottom-right `MEMBER SINCE 12/26`.


* **Quick navigation rows:** Keep clean single-line rows with leading icon, label (**`Downloads`** and **`Local music`**), and trailing right chevron (`>`).
* **Playlists section (`Playlists`):**
* Left tile: Soft gray rounded card with **`+`** icon and **`New playlist`**.
* Right tile: Replace the Spotify icon and import text with a heart-with-note icon and **`Connect to Deezer`**.



---

### 3. Local Music Screen

* **Top bar:** Circular back button (`<`) on the left; rounded pill on the right with **Search**, **Sort**, and **Profile** icons.
* **Hero header:**
* Large rounded square icon container (`#ECEFF4`) holding a Midnight Navy folder icon accented with a crisp cyan musical note.
* Centered **`Local music`** bold heading, **`Audio files on device`** subtitle, and compact meta row (`♪ 9 Tracks · 22 min`).


* **Action row:** Two equal-width full-pill buttons side by side—primary solid Midnight Navy **`Play`** (white triangle + label) and secondary soft slate **`Shuffle`** (dark shuffle icon + label).
* **Segmented tabs:** Rounded gray track containing **`Songs`** (active white pill), **`Artists`**, **`Albums`**, and **`Playlists`**.
* **Track rows:** Clean artwork placeholder tile (`#E8ECF2` with muted note icon), bold track title, muted artist subtitle, and trailing overflow (`⋮`) menu trigger opening the track actions bottom sheet.
* **Bottom nav:** **`Library`** remains the active tab while inside **Local music**.

---

### Quick Coding Checklist


* Hide or gracefully replace **`Sign in to Deezer`** and **`Connect to Deezer`** once an active Deezer session exists (swap the Library right tile to **`Deezer Playlists`** or **`Sync Deezer`** when signed in).
* Add clean empty states for **`On Your Device`** and **`Local music`** if a device has zero audio files or no listening history yet.

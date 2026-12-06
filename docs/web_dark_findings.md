# MAL WebView Dark Mode Findings (`v2.3.16`)

Inspected live MAL HTML and stylesheets using `User-Agent: mal-android-app/2.3.16 (Android 11; Build/RQ3A)`:

## 1. Pages Inspected & Stylesheets Loaded

| Screen / URL | Status | Root Markup | Stylesheets | Dark Mode Activation |
|---|---|---|---|---|
| Anime detail (`https://myanimelist.net/anime/5114`) | `200` | `<body class="app ">` | `css/sp/app-3843b15536.css` | `@media (prefers-color-scheme: dark)` + JS `clientDarkMode = window.matchMedia("(prefers-color-scheme:dark)").matches` |
| Profile (`https://myanimelist.net/profile/Xinil`) | `200` | `<body class="app">` | `css/sp/app-3843b15536.css` | `@media (prefers-color-scheme: dark)` |
| Forum index (`https://myanimelist.net/forum/`) | `200` | mobile index | `css/sp/style-caad2aa7fc.css` | `@media (prefers-color-scheme: dark)` |
| Forum topic (`https://myanimelist.net/forum/?topicid=2284331`) | `200` | `<body class="forum">` | `css/sp/app-3843b15536.css` | `@media (prefers-color-scheme: dark)` |
| Club page (`https://myanimelist.net/clubs.php?cid=1`) | `200` | `<html lang="en" class="appearance-none"><body class="page-common ">` | `css/pc/style-0e45f130d8.css` + `css/pc/dark-df387fbfc2.css` | JS checks `matchMedia("(prefers-color-scheme:dark)")` and adds `.dark-mode` to `<html>` |

## 2. Exact Dark-Grey Backgrounds Causing Non-Black WebViews

Even though `WebViewActivity` enables `FORCE_DARK_ON` + `DARK_STRATEGY_WEB_THEME_DARKENING_ONLY`, MAL's own dark stylesheets paint dark grey surfaces (`#121212`–`#222222`) instead of `#000000`:

### Mobile webview CSS (`sp/app-3843b15536.css`, 131 `@media (prefers-color-scheme: dark)` blocks)
- `#121212`: `.anime-detail` (`.anime-detail .synopsis .hidden-text` matches color `#121212`)
- `#171717`: `.anime-detail .header .status`, `.profile .header .top-friend`, `.s009 .notice`, `.s009`/`.s010` `table tbody`
- `#1e1e1e`: `body`, `input, button, textarea`, `.anime-detail .header .header-inner .swipe-area`, `.s001`..`.s010`, `.profile`, `.profile .header .join .edit`, `.profile .c-aboutme-accordion-btn`, `.forum`, `.forum .cell`, `.forum .button, .forum button`, `.videos .contents`, `.music-videos .music-videos-contents`, `.login_mfa`, `.parent_email`
- `#222222` (`#222`):
  - **`body:before`** (`background-color: #222 !important`)
  - **`.anime-detail .header:before`** (`background-color: #222`)
  - **`.forum:before`** (`background-color: #222`)
  - `.forum h2, .forum #section-header` (`background: #222`)
- **Gradients** (`background-image`):
  - `.profile .header .user`: `linear-gradient(0deg, #202020 0, #222 50%, #222 100%)`
  - `.profile .c-aboutme-accordion-btn`: `linear-gradient(180deg, rgba(30,30,30,0) 0, #1e1e1e 50%)`

### PC fallback CSS used on Clubs (`pc/dark-df387fbfc2.css`)
- `.dark-mode body:not(.ownlist)`: `#121212`
- `.dark-mode body:not(.ownlist) input/textarea/select`: `#333` (`#333333`)
- `.notes`, `.footer`, `.work-graph`, table/panel blocks: `#101010`, `#171717`, `#181818`, `#222`, `#272727`

## 3. Implications for `MalWebDark.java`

1. **`getComputedStyle(el).backgroundColor` alone is insufficient** because:
   - Pseudo-elements (`body::before`, `.anime-detail .header::before`, `.forum::before`) cannot be inspected or styled via `el.style`.
   - Gradients (`.profile .header .user`, `.profile .c-aboutme-accordion-btn`) paint dark greys via `background-image` while `backgroundColor` may differ or be covered by the gradient.
2. **Combined approach**:
   - Native side: call `webView.setBackgroundColor(0xFF000000)` in `WebViewActivity.onCreate` when night mode is active (removes initial grey flash & overscroll backing).
   - CSS injection (`id="spectre-mal-dark"`): force `color-scheme: dark`, `#000` on `:root, html, body`, known pseudo-elements (`body::before`, `.anime-detail .header::before`, `.forum::before`), structural mobile containers (`.anime-detail`, `.profile`, `.forum`, etc.), and gradient resets on `.profile .header .user` & `.profile .c-aboutme-accordion-btn`, plus `.dark-mode body:not(.ownlist)`.
   - Selector-independent JS normalizer + throttled `MutationObserver`: walks DOM elements, parses `getComputedStyle(el).backgroundColor`, and replaces opaque/near-opaque neutral dark grey (`alpha >= 0.8`, `r,g,b` within `<= 10`, `max <= 80`, not already `0,0,0`) with `#000 !important` — leaving saturated colors (stats bars `#2db039`, `#26448f`, `#f9d457`, `#a12f31`, score badges, links) untouched, and guarded by `window.__spectreDark`.
   - Known limitation: background images or complex gradients not matching `rgb(...)` neutral checks are left untouched (noted in `porting_log.md`). Static web fetch verified selectors; live WebView visual rendering awaits phone verification `[OPEN]`.

## 4. Screen Mapping Verification (WebView vs Native)

- WebView-backed in `Router.smali` (`v2.3.16`):
  - `Router.q(J)` (`S300`) -> `https://myanimelist.net/anime/<id>` -> `WebViewActivity`
  - `Router.x(J)` (`S311`) -> `https://myanimelist.net/manga/<id>` -> `WebViewActivity` (`openMangaDetailsWithWebView`)
  - `Router.s(String)` -> `https://myanimelist.net/profile/<name>` -> `WebViewActivity`
  - `Router.G()` -> `https://myanimelist.net/profile/@me` -> `WebViewActivity`
  - `Router.X(...)` / `Router.Y(...)` (`openWithWebView`, `url=` fallback for any `myanimelist.net` URL including forum topics / clubs / episodes / characters / reviews)
- Native activities in `Router.smali`:
  - `Router.r(...)` (`S601`) -> `ForumPostActivity` (native)
  - `Router.F(J)` (`S301`) -> `PicturesActivity` (native — takes anime ID; old `MalUrlRouter` mistakenly mapped `/manga/<id>` to `S301`)
  - `Router.O(J)` (`S308`) -> `StatusEditActivity` (native)
  - `Router.A(J)` (`S309`) -> `MangaStatusEditActivity` (native)
- Inline HTML WebView in `HomeActivity.c0`: announcement/promo banner image HTML (`setBackgroundColor(0)`), no dark-grey page surfaces.

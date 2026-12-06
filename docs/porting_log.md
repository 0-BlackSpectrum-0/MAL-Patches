# Porting Log: MyAnimeList `2.3.16` (Spectre Patches)

## 1. Recon & Verification Decisions

### Morphe API & XAPK Split Support
- Verified `morphe-patcher v1.15.1` (`Compatibility.kt`): `ApkFileType` includes `APK`, `APK_REQUIRED`, `APKM`, `APKM_REQUIRED`, `APKS`, `APKS_REQUIRED`, **`XAPK`**, `XAPK_REQUIRED`.
- Verified in `MorpheApp/morphe-manager` (`PatcherViewModel.kt`, `ApkDownloadHelperHost.kt`, `SplitApkPreparer.kt`):
  - `SplitApkPreparer` extracts and merges split archives (`.xapk`/`.apkm`/`.apks`) into a monolithic APK prior to patching.
  - Non-required `ApkFileType.XAPK` sets `allowSplitArchive = true` while still accepting plain monolithic `.apk` files (e.g., `2.3.15`), whereas `XAPK_REQUIRED` or `APK_REQUIRED` enforces one format.
  - **Decision**: Set `apkFileType = ApkFileType.XAPK` and keep both `AppTarget("2.3.16", minSdk = 26)` and `AppTarget("2.3.15", minSdk = 26)` in `Constants.kt`.
- Verified `v1.15.1` `ResourcePatchContext.kt` and `Document.kt`: `document("AndroidManifest.xml")` / `document("res/values-night/colors.xml")` wraps `org.w3c.dom.Document` + `Closeable` (auto-writes back on `.use { ... }`).

### Phase 1: Manifest Split & PairIP Cleanup (`RequiredFixesPatch`)
- Verified in `v2.3.16` `AndroidManifest.xml` (`recon/` + `apktool/`):
  - Split metadata/attrs causing `INSTALL_FAILED_MISSING_SPLIT` after bundle merge: `<manifest android:requiredSplitTypes="base__density" android:splitTypes="">`, `<meta-data android:name="com.android.vending.splits.required" .../>`, `<meta-data android:name="com.android.vending.splits" .../>`, `<meta-data android:name="com.android.vending.derived.apk.id" .../>`.
  - PairIP (license-check only, zero references from `net.myanimelist.*`, no `VMRunner` / native libs): `<activity android:name="com.pairip.licensecheck.LicenseActivity" .../>`, `<provider android:name="com.pairip.licensecheck.LicenseContentProvider" .../>`, `<uses-permission android:name="com.android.vending.CHECK_LICENSE"/>`.
- **Decision**: Internal unnamed `resourcePatch` (`requiredFixesPatch`) declared in `dependsOn(requiredFixesPatch)` by both `amoledThemePatch` and `openLinksInAppPatch`, using XML DOM removals (idempotent on `2.3.15`, logs exact removal summary).

### Phase 2A: Native Dark Theme (`dark_grey_inventory.md`)
- Audited all `res/` XMLs with `tools/audit_literal_colors.py` (`143` non-`values` hex files; `0` non-black dark-grey layout backgrounds, only 2 small icons `ic_account_security_announce.xml` and `ic_mtrl_chip_checked_circle.xml`).
- All `16` night color keys in old `AmoledThemePatch` exist identically in `v2.3.16` `res/values-night/colors.xml`.
  - Per user requirement ("pure `#000000` everywhere it is a background"), `forum_post_footer_background` (`#454545`) and `forum_post_quote_background` (`#383838`) move to `#000000`.
  - Thin separator `divider` (`#2e2e2e` -> `#1a1a1a`) and `privacySettingSelected` (`#656565` -> `#2a2a2a`) stay subtly distinct inside the centralized `Palette` object.
- Verified `values/` dark greys lacking `values-night/` overrides:
  - Keep & add to `values-night/colors.xml`: `design_dark_default_color_background` (`#000000`), `design_dark_default_color_surface` (`#000000`), `cardview_dark_background` (`#000000`), `background_material_dark` (`#000000`), `background_floating_material_dark` (`#000000`), `design_snackbar_background_color` (`#000000`), `list_score_background` (`#f2000000`), `profile_edit_icon_background` (`#99000000`).
  - Dropped `black87` (`#212121`): used solely as `fillColor` of vector icon `drawable/ic_remove.xml` (turning it `#000000` in night mode would make a minus icon invisible on `#000000`).
  - Dropped `immutableBlack`: referenced only by `styles.xml:213` (not a Material/AppCompat dark surface).
- Caught **Material Elevation Overlays**: `Base.V14.Theme.MaterialComponents.Bridge` (`styles.xml:608-609`), `.Dialog.Bridge` (`styles.xml:688-689`), and `mtrl_popupmenu_overlay_color.xml` set `elevationOverlayEnabled=true` + `elevationOverlayColor=?colorOnSurface` (`11%` white tint on popup menus, plus alpha blending on elevated cards, bottom sheets, dialogs). Adding `elevationOverlayEnabled=false` and `elevationOverlayColor=#000000` on Material DayNight styles in `res/values-night/styles.xml` eliminates Material dark-grey elevation overlays in dark mode only without touching light mode.
- Server-driven club chat colors (`ClubroomThemeColor`) left untouched for initial phone test (`[OPEN]`).

### Phase 2B: WebView Dark Theme (`web_dark_findings.md`)
- Verified `WebViewActivity.onCreate` (`v2.3.16` lines 2708–2771): `p1` holds `WebView` at `const-string v0, "FORCE_DARK"` (overwritten at `getSettings() move-result-object p1`), and `WebViewActivity$onCreate$2$1` implements `onPageStarted(WebView, String, Bitmap)` and `onPageFinished(WebView, String)`.
- Live page inspection (`anime/5114`, `profile/Xinil`, `forum/?topicid=2284331`, `clubs.php?cid=1`) revealed MAL's `@media (prefers-color-scheme: dark)` (`sp/app-3843b15536.css`) and `.dark-mode` (`pc/dark-df387fbfc2.css`) paint `#121212`, `#171717`, `#1e1e1e`, `#222`, pseudo-elements (`body::before`, `.anime-detail .header::before`, `.forum::before`), and linear-gradients (`.profile .header .user`, `.profile .c-aboutme-accordion-btn`).
- `MalWebDark.java` sets `webView.setBackgroundColor(0xFF000000)` in `onCreate` and injects both explicit pseudo-element/gradient CSS rules and a batched/observed selector-independent DOM grey normalizer via `evaluateJavascript` when `UI_MODE_NIGHT_YES` is active (`[OPEN]` live phone screenshots pending).

### Phase 3: Deep Links (`MalUrlRouter`, `ContinuousRequestValidator`, `MalRetry`)
- **Critical bug fixed (`S301` vs `S311`)**: Inspected `CustomSchemeHelper.smali`, `NotificationHelper.smali`, and `Router.smali` in both `v2.3.15` and `v2.3.16`:
  - `"S300"` + `anime_id` -> `Router.q(J)` (`2.3.16`) / `Router.s(J)` (`2.3.15`) = Anime detail WebView (`https://myanimelist.net/anime/<id>`)
  - **`"S301"`** -> `Router.F(J)` (`2.3.16`) / `Router.H(J)` (`2.3.15`) = **`PicturesActivity`** (NOT manga details!)
  - **`"S311"`** + `manga_id` -> `Router.x(J)` (`2.3.16`) / `Router.z(J)` (`2.3.15`) = **Manga detail WebView (`https://myanimelist.net/manga/<id>`)**
  - Updating `/manga/...` routes from `screen=S301` to `screen=S311` fixes broken manga routing in both `2.3.15` and `2.3.16`.
- Verified `CustomSchemeHelper.h` `"S309"` = `MangaStatusEditActivity` (requires login), `"S601"` = `ForumPostActivity`, whereas generic `url=` (no `screen`) opens `Router.Y(url)` (`openWithWebView`) without a login prompt — routing `/forum/` via `url=` keeps forum viewing available logged out or in.
- **P1 (`ContinuousRequestValidator.c`)**: `v2.3.16` `ContinuousRequestValidator.c()` calls `b("MultiOpen", 200L)` (`const-wide/16 v1, 0xc8`). Replacing `0xc8` with `0x0` keeps per-key double-tap protection while removing the 200 ms cold-start drop window. Also checked `d()` (`"MultiTap"`, `1000L`): only called from `HomeActivity.f0` (promo banner), `WebViewActivity.z0` (line 2930, options/nav action — NOT FAB click handlers `w0`/`x0`), and `ClubListFragment.R0`; leaving `d()` intact initially.
- **P2 (`MalRetry` on silent dead-ends)**:
  - Verified in `WebViewActivity` and inner lambdas: `onPrepareOptionsMenu` triggers `D()` (`fetchAnimeInfo`, when `fromLogin == false`) or `J()` (`fetchMangaInfo`) / `A()`/`G()` (`fetchAnimeAndReloadUrl` / `fetchMangaAndReloadUrl` when `fromLogin == true`), setting `E = true`. `v0()` (called from `onPageFinished`) returns early if `E == true` (hiding `fabAdd` and `fabEdit`).
  - Failure handlers `$fetchAnimeAndReloadUrl$1$2`, `$fetchMangaAndReloadUrl$1$2`, `$loadUrlWithOneTimeToken$3`, **and** `$fetchAnimeInfo$1$2`, `$fetchMangaInfo$1$2` only stop progress / reset `E = false` (`WebViewActivity.x(this, false)`) without retrying or re-invoking `v0()`.
  - **Decision**: Hook all 5 failure lambdas via `MalRetry.onFailure(activity)` (`1200 ms` main-looper `recreate()`, max `2` retries per `Intent` token, logged with `SpectreMAL`).
- **Double-dispatch guard (`HomeActivity.F`)**: `HomeActivity` does not declare `uiMode` in `configChanges` (`AndroidManifest.xml:56`), so theme/config recreation re-runs `onCreate -> F(intent)`. Verified `HomeActivity.smali` reads `getIntent().getData()` for OAuth inside `F()` itself before routing; marking routed intents with extra `"spectre_routed"` prevents replay on recreation without affecting OAuth callbacks.

## 2. Static Verification Results (`2.3.16` + JUnit + Morphe CLI)

- **Gradle build (`./gradlew :patches:buildAndroid`)**: Passed (`BUILD SUCCESSFUL`) with JDK `21.0.13.9-hotspot`, compiling both `:extensions:extension` (`extension.mpe`) and `:patches` (`patches-1.0.0.mpp`).
- **Extension JVM Unit Tests (`:extensions:extension:testDebugUnitTest`)**: `5` / `5` tests passed (`0` failed, `0` skipped) in `MalExtensionTests`:
  - `routerHandlesAnimePathsAndQueryFormats`
  - `routerUsesS311ForMangaNotPicturesActivityS301`
  - `routerSendsForumAndOtherMalPagesToGenericWebViewUrl`
  - `routerRejectsUnsupportedHostsAndNonHttpSchemes`
  - `webDarkNeutralGreyDetectorMatchesOnlyOpaqueDarkGreys`
- **Merged Split Bundle + Morphe CLI Patching**:
  - Merged `v2.3.16/_bundle` (6 modules: base + en, es, fr, xxhdpi, xxxhdpi) via `APKEditor 1.4.9 m` -> `build/mal_v2.3.16_merged.apk` (`21,187,908` bytes).
  - Patched with `morphe-desktop-2.6.3-all.jar` (`--validate`) -> `Pass 1 rc: 0` (`mal_v2.3.16_patched.apk`).
  - Pass 1 patch logs:
    - `RequiredFixesPatch`: `stripped splitAttrs=0, splitMeta=0, pairIpComponents=2, checkLicensePerm=1` (split attrs/meta-data already stripped by `APKEditor m`; verified idempotent handling, while Morphe Manager `ApkMerger` relies on this patch to strip split metadata).
    - `AmoledThemePatch(resources)`: `updatedColors=16, addedNightOverrides=8, updatedNightStyles=9`
    - `AmoledThemePatch(bytecode)`: `hooked WebViewActivity.onCreate=true, injectedWebCallbacks=2`
    - `OpenLinksInAppPatch`: `hookedIntent=true, patchedMultiOpenDelay=true, hookedFailureHandlers=5/5`
  - **Idempotence Pass 2** (`mal_v2.3.16_patched.apk` -> `mal_v2.3.16_repatched.apk`, `--validate`): `Pass 2 rc: 0` with zero changes (`pairIpComponents=0`, `updatedColors=0`, `addedNightOverrides=0`, `updatedNightStyles=0`, `hooked WebViewActivity.onCreate=false`, `injectedWebCallbacks=0`, `hookedIntent=false`, `patchedMultiOpenDelay=false`, `hookedFailureHandlers=0/5`).
  - **Signature & Bytecode Verification**:
    - `apksigner verify --verbose`: `rc=0` (APK Signature Scheme v2 verified).
    - SDK `dexdump -c` on all 6 DEX files (`classes.dex` .. `classes6.dex`): all `rc=0` with empty stderr.
    - Note: running `morphe-cli --verify-with-sdk` reported 18 pre-existing cross-DEX warnings exclusively inside stock AppLovin mediation (`com.applovin.impl.mediation.debugger...` referencing absent optional `com.amazon.device.ads.*` types) and 0 issues in any `net.myanimelist.*` or `app.spectre.extension.*` class.
- **Apktool Disassembly Diff (`build/patched_2316_apktool_final` vs `decompiled_apks/v2.3.16/apktool`)**:
  - `AndroidManifest.xml`: `com.pairip.licensecheck.LicenseActivity`, `LicenseContentProvider`, `com.android.vending.CHECK_LICENSE`, `requiredSplitTypes`, `splitTypes`, and `com.android.vending.splits*` absent; `HomeActivity` retains single VIEW/DEFAULT/BROWSABLE filter for `http`/`https` across `myanimelist.net`, `www.myanimelist.net`, `m.myanimelist.net` without `autoVerify`.
  - `res/values/colors.xml`: `0` diff lines (light palette untouched).
  - `res/values-night/colors.xml`: 16 existing night colors updated + 8 verified Material/AppCompat dark surface overrides added.
  - `res/values-night/styles.xml`: 9 DayNight styles updated (`elevationOverlayEnabled=false`, `elevationOverlayColor=#000000`, `colorBackgroundFloating=#000000`).
  - `ContinuousRequestValidator.smali`: `"MultiOpen"` delay `0xc8` (`200 ms`) replaced cleanly with `0x0`.
  - `HomeActivity.smali`: `F(Intent)` entry invokes `MalUrlRouter.routeIntent(p1)`.
  - `WebViewActivity.smali`: `onCreate` calls `MalWebDark.prepareWebView(p1)` immediately after `setWebViewClient`.
  - `WebViewActivity$onCreate$2$1.smali`: `onPageStarted` and `onPageFinished` call `MalWebDark.inject(p1)`.
  - `WebViewActivity$fetchAnimeAndReloadUrl$1$2`, `$fetchMangaAndReloadUrl$1$2`, `$loadUrlWithOneTimeToken$3`, `$fetchAnimeInfo$1$2`, `$fetchMangaInfo$1$2`: each invokes `MalRetry.onFailure(v0, p1)` via its synthetic `WebViewActivity` field `b`.
  - Extension dex contains `MalUrlRouter`, `MalWebDark`, `MalRetry` (+ lambda synthetic), `SpectreLog`, and `R`.

## 3. Open Items Requiring Runtime Phone Test (`[OPEN]`)

1. Morphe Manager patching & installing the `2.3.16` XAPK directly on Android 11 (verify `INSTALL_FAILED_MISSING_SPLIT` and PairIP license prompt are resolved).
2. Cold-start timing on device: whether removing the `200 ms` `MultiOpen` window + `MalRetry` (`2` retries at `1.2 s`) hits 10/10 cold and warm opens on anime & manga links with immediate add-to-list button functionality (P3 delay fallback held in reserve if needed).
3. Visual inspection of WebView pages (anime detail tabs, manga detail tabs, profile, forum topic, club pages) and native dialogs/bottom sheets/club chat rooms (`ClubroomThemeColor` remains unpatched unless screenshots show unwanted grey).


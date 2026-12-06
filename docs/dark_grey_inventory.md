# Dark Grey Inventory (`v2.3.16`)

- Non-`values` XML files containing literal `#hex`: **143**
- Dark-grey literal `#hex` hits (`alpha > 0`, non-black, grey channel delta <= 10, max <= `0x50`): **31**

## 1. Literal Dark-Grey `#hex` Hits Across `res/`

| Resource | Line | Color | RGBA | Snippet |
|---|---:|---|---|---|
| `drawable/ic_account_security_announce.xml` | 8 | `#222222` | `(255, 34, 34, 34)` | `<path android:fillColor="#222222" android:pathData="M20 9l8 0 0 30 -8 0z" />` |
| `drawable/ic_mtrl_chip_checked_circle.xml` | 4 | `#191919` | `(255, 25, 25, 25)` | `<path android:fillColor="#191919" android:pathData="M12,12m-12,0a12,12 0,1 1,24 0a12,12 0,1 1,-24 0" android:strokeColor` |
| `values/colors.xml` | 45 | `#212121` | `(255, 33, 33, 33)` | `<color name="black87">#212121</color>` |
| `values/colors.xml` | 61 | `#ff424242` | `(255, 66, 66, 66)` | `<color name="cardview_dark_background">#ff424242</color>` |
| `values/colors.xml` | 80 | `#121212` | `(255, 18, 18, 18)` | `<color name="design_dark_default_color_background">#121212</color>` |
| `values/colors.xml` | 92 | `#121212` | `(255, 18, 18, 18)` | `<color name="design_dark_default_color_surface">#121212</color>` |
| `values/colors.xml` | 113 | `#323232` | `(255, 50, 50, 50)` | `<color name="design_snackbar_background_color">#323232</color>` |
| `values/colors.xml` | 115 | `#80323232` | `(128, 50, 50, 50)` | `<color name="dim_foreground_disabled_material_light">#80323232</color>` |
| `values/colors.xml` | 117 | `#ff323232` | `(255, 50, 50, 50)` | `<color name="dim_foreground_material_light">#ff323232</color>` |
| `values/colors.xml` | 137 | `#121212` | `(255, 18, 18, 18)` | `<color name="immutableBlack">#121212</color>` |
| `values/colors.xml` | 148 | `#f2323232` | `(242, 50, 50, 50)` | `<color name="list_score_background">#f2323232</color>` |
| `values/colors.xml` | 158 | `#ff21272b` | `(255, 33, 39, 43)` | `<color name="material_blue_grey_950">#ff21272b</color>` |
| `values/colors.xml` | 165 | `#ff424242` | `(255, 66, 66, 66)` | `<color name="material_grey_800">#ff424242</color>` |
| `values/colors.xml` | 166 | `#ff303030` | `(255, 48, 48, 48)` | `<color name="material_grey_850">#ff303030</color>` |
| `values/colors.xml` | 167 | `#ff212121` | `(255, 33, 33, 33)` | `<color name="material_grey_900">#ff212121</color>` |
| `values/colors.xml` | 178 | `#ff424242` | `(255, 66, 66, 66)` | `<color name="notification_material_background_media_default_color">#ff424242</color>` |
| `values/colors.xml` | 191 | `#99323232` | `(153, 50, 50, 50)` | `<color name="profile_edit_icon_background">#99323232</color>` |
| `values-night/colors.xml` | 9 | `#222222` | `(255, 34, 34, 34)` | `<color name="colorPrimaryDark">#222222</color>` |
| `values-night/colors.xml` | 10 | `#2e2e2e` | `(255, 46, 46, 46)` | `<color name="divider">#2e2e2e</color>` |
| `values-night/colors.xml` | 11 | `#272727` | `(255, 39, 39, 39)` | `<color name="drawerBackground">#272727</color>` |
| `values-night/colors.xml` | 12 | `#272727` | `(255, 39, 39, 39)` | `<color name="elevatedHeaderBackground">#272727</color>` |
| `values-night/colors.xml` | 13 | `#801e1e1e` | `(128, 30, 30, 30)` | `<color name="filter">#801e1e1e</color>` |
| `values-night/colors.xml` | 14 | `#454545` | `(255, 69, 69, 69)` | `<color name="forum_post_footer_background">#454545</color>` |
| `values-night/colors.xml` | 16 | `#383838` | `(255, 56, 56, 56)` | `<color name="forum_post_quote_background">#383838</color>` |
| `values-night/colors.xml` | 17 | `#202020` | `(255, 32, 32, 32)` | `<color name="grayBackground">#202020</color>` |
| `values-night/colors.xml` | 24 | `#070707` | `(255, 7, 7, 7)` | `<color name="listBackground">#070707</color>` |
| `values-night/colors.xml` | 29 | `#171717` | `(255, 23, 23, 23)` | `<color name="malOffWhite">#171717</color>` |
| `values-night/colors.xml` | 32 | `#272727` | `(255, 39, 39, 39)` | `<color name="settingsGroupBackground">#272727</color>` |
| `values-night/colors.xml` | 34 | `#1e1e1e` | `(255, 30, 30, 30)` | `<color name="settingsItemBackground">#1e1e1e</color>` |
| `values-night/colors.xml` | 41 | `#121212` | `(255, 18, 18, 18)` | `<color name="white">#121212</color>` |
| `values-night/colors.xml` | 42 | `#80121212` | `(128, 18, 18, 18)` | `<color name="white50">#80121212</color>` |

## 2. Candidate `values/` Dark Greys Without `values-night/` Override

| Color name | `values/` | `values-night/` | XML reference count & locations |
|---|---|---|---|
| `design_dark_default_color_background` | `#121212` | `*(absent)*` | 3: `values/styles.xml:547`; `values/styles.xml:631`; `values/styles.xml:2899` |
| `design_dark_default_color_surface` | `#121212` | `*(absent)*` | 3: `values/styles.xml:607`; `values/styles.xml:687`; `values/styles.xml:2904` |
| `design_default_color_background` | `#ffffff` | `*(absent)*` | 3: `values/styles.xml:711`; `values/styles.xml:828`; `values/styles.xml:2911` |
| `design_default_color_surface` | `#ffffff` | `*(absent)*` | 4: `values/styles.xml:770`; `values/styles.xml:804`; `values/styles.xml:883`; `values/styles.xml:2916` |
| `mtrl_dark_on_surface_emphasis_high_type` | `*(absent)*` | `*(absent)*` | 0:  |
| `cardview_dark_background` | `#ff424242` | `*(absent)*` | 1: `values/styles.xml:1677` |
| `list_score_background` | `#f2323232` | `*(absent)*` | 4: `layout/search_default_anime_panel.xml:8`; `layout/seasonal_anime_panel.xml:9`; `layout/seasonal_anime_panel.xml:24`; `layout/vh_anime_list_single_column.xml:11` |
| `black87` | `#212121` | `*(absent)*` | 1: `drawable/ic_remove.xml:4` |
| `design_snackbar_background_color` | `#323232` | `*(absent)*` | 1: `drawable/design_snackbar_background.xml:5` |
| `profile_edit_icon_background` | `#99323232` | `*(absent)*` | 1: `layout/activity_profile_edit.xml:11` |
| `immutableBlack` | `#121212` | `*(absent)*` | 1: `values/styles.xml:213` |
| `background_material_dark` | `@color/material_grey_850` | `*(absent)*` | 3: `color/abc_background_cache_hint_selector_material_dark.xml:4`; `values/styles.xml:487`; `values/styles.xml:494` |
| `background_floating_material_dark` | `@color/material_grey_800` | `*(absent)*` | 2: `values/styles.xml:501`; `values/styles.xml:1084` |

## 3. Theme & Widget Surface Inheritance Check

- **`AppTheme`** (parent=`@style/Theme.MaterialComponents.DayNight.NoActionBar`): `{'android:windowBackground': '@color/colorPrimaryDark', 'android:windowDrawsSystemBarBackgrounds': 'true', 'android:statusBarColor': '@color/colorPrimaryDark'}`
- **`AppTheme.Launcher`** (parent=`@style/Theme.AppCompat.Light.NoActionBar`): `{'android:windowBackground': '@drawable/launcher_screen', 'android:statusBarColor': '@color/immutableMalBlue'}`
- **`CardView`** (parent=`@style/Base.CardView`): `{'cardBackgroundColor': '?android:colorBackgroundFloating'}`
- **`CardView.Dark`** (parent=`@style/CardView`): `{'cardBackgroundColor': '@color/cardview_dark_background'}`
- **`CardView.Light`** (parent=`@style/CardView`): `{'cardBackgroundColor': '@color/cardview_light_background'}`
- **`ClubroomTheme`** (parent=`@style/AppTheme`): `{'android:windowBackground': '@color/colorPrimaryDark', 'android:windowDrawsSystemBarBackgrounds': 'true', 'android:statusBarColor': '@color/colorPrimaryClubroom'}`
- **`DialogTheme`** (parent=`@style/Theme.AppCompat.Light.Dialog`): `{}`
- **`DrawerLessTheme`** (parent=`@style/AppTheme`): `{'android:statusBarColor': '@color/colorPrimaryDark'}`
- **`LoginInputTheme`** (parent=`@style/DrawerLessTheme`): `{'android:windowBackground': '?android:colorBackground'}`
- **`ThemeOverlay.MaterialComponents.Dark`** (parent=`@style/ThemeOverlay.AppCompat.Dark`): `{'android:colorBackground': '@color/design_dark_default_color_background', 'colorOnBackground': '@color/design_dark_default_color_on_background', 'colorOnSurface': '@color/design_dark_default_color_on_surface', 'colorSurface': '@color/design_dark_default_color_surface'}`
- **`Widget.Design.Snackbar`** (parent=`@android:style/Widget`): `{'android:background': '@drawable/design_snackbar_background'}`
- **`Widget.MaterialComponents.BottomSheet`** (parent=`@style/Widget.Design.BottomSheet.Modal`): `{'android:background': '@null', 'backgroundTint': '?colorSurface'}`
- **`Widget.MaterialComponents.CardView`** (parent=`@style/CardView`): `{'cardBackgroundColor': '?colorSurface'}`
- **`Widget.MaterialComponents.Snackbar`** (parent=`@style/Widget.Design.Snackbar`): `{'android:background': '@null', 'backgroundOverlayColorAlpha': '@dimen/mtrl_snackbar_background_overlay_color_alpha'}`
- **`Widget.MaterialComponents.Snackbar.FullWidth`** (parent=`@style/Widget.Design.Snackbar`): `{'backgroundOverlayColorAlpha': '@dimen/mtrl_snackbar_background_overlay_color_alpha'}`

### `values-night/styles.xml` entries

- **`Theme.AppCompat.DayNight`** (parent=`@style/Theme.AppCompat`): `{}`
- **`Theme.AppCompat.DayNight.DarkActionBar`** (parent=`@style/Theme.AppCompat`): `{}`
- **`Theme.AppCompat.DayNight.Dialog`** (parent=`@style/Theme.AppCompat.Dialog`): `{}`
- **`Theme.AppCompat.DayNight.Dialog.Alert`** (parent=`@style/Theme.AppCompat.Dialog.Alert`): `{}`
- **`Theme.AppCompat.DayNight.Dialog.MinWidth`** (parent=`@style/Theme.AppCompat.Dialog.MinWidth`): `{}`
- **`Theme.AppCompat.DayNight.DialogWhenLarge`** (parent=`@style/Theme.AppCompat.DialogWhenLarge`): `{}`
- **`Theme.AppCompat.DayNight.NoActionBar`** (parent=`@style/Theme.AppCompat.NoActionBar`): `{}`
- **`Theme.MaterialComponents.DayNight`** (parent=`@style/Theme.MaterialComponents`): `{}`
- **`Theme.MaterialComponents.DayNight.BottomSheetDialog`** (parent=`@style/Theme.MaterialComponents.BottomSheetDialog`): `{}`
- **`Theme.MaterialComponents.DayNight.Bridge`** (parent=`@style/Theme.MaterialComponents.Bridge`): `{}`
- **`Theme.MaterialComponents.DayNight.DarkActionBar`** (parent=`@style/Theme.MaterialComponents`): `{}`
- **`Theme.MaterialComponents.DayNight.DarkActionBar.Bridge`** (parent=`@style/Theme.MaterialComponents.Bridge`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog`** (parent=`@style/Theme.MaterialComponents.Dialog`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog.Alert`** (parent=`@style/Theme.MaterialComponents.Dialog.Alert`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog.Alert.Bridge`** (parent=`@style/Theme.MaterialComponents.Dialog.Alert.Bridge`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog.Bridge`** (parent=`@style/Theme.MaterialComponents.Dialog.Bridge`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog.FixedSize`** (parent=`@style/Theme.MaterialComponents.Dialog.FixedSize`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog.FixedSize.Bridge`** (parent=`@style/Theme.MaterialComponents.Dialog.FixedSize.Bridge`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog.MinWidth`** (parent=`@style/Theme.MaterialComponents.Dialog.MinWidth`): `{}`
- **`Theme.MaterialComponents.DayNight.Dialog.MinWidth.Bridge`** (parent=`@style/Theme.MaterialComponents.Dialog.MinWidth.Bridge`): `{}`
- **`Theme.MaterialComponents.DayNight.DialogWhenLarge`** (parent=`@style/Theme.MaterialComponents.DialogWhenLarge`): `{}`
- **`Theme.MaterialComponents.DayNight.NoActionBar`** (parent=`@style/Theme.MaterialComponents.NoActionBar`): `{}`
- **`Theme.MaterialComponents.DayNight.NoActionBar.Bridge`** (parent=`@style/Theme.MaterialComponents.NoActionBar.Bridge`): `{}`
- **`ThemeOverlay.AppCompat.DayNight`** (parent=`@style/ThemeOverlay.AppCompat.Dark`): `{}`
- **`ThemeOverlay.MaterialComponents.DayNight.BottomSheetDialog`** (parent=`@style/ThemeOverlay.MaterialComponents.BottomSheetDialog`): `{}`
- **`Widget.MaterialComponents.ActionBar.PrimarySurface`** (parent=`@style/Widget.MaterialComponents.ActionBar.Surface`): `{}`
- **`Widget.MaterialComponents.AppBarLayout.PrimarySurface`** (parent=`@style/Widget.MaterialComponents.AppBarLayout.Surface`): `{}`
- **`Widget.MaterialComponents.BottomAppBar.PrimarySurface`** (parent=`@style/Widget.MaterialComponents.BottomAppBar`): `{}`
- **`Widget.MaterialComponents.BottomNavigationView.PrimarySurface`** (parent=`@style/Widget.MaterialComponents.BottomNavigationView`): `{}`
- **`Widget.MaterialComponents.TabLayout.PrimarySurface`** (parent=`@style/Widget.MaterialComponents.TabLayout`): `{}`
- **`Widget.MaterialComponents.Toolbar.PrimarySurface`** (parent=`@style/Widget.MaterialComponents.Toolbar.Surface`): `{}`

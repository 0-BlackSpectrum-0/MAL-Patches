# 🧩 Spectre patches

Custom patch bundle for **MyAnimeList** on Android, designed for **Morphe Patcher** and **Morphe Manager**.

## ❓ About

Custom enhancements for the official MyAnimeList Android app (`net.myanimelist.app`), targeting **2.3.16 (XAPK)** and **2.3.15**.

### How to use these patches in Morphe Manager

1. Open **Morphe Manager** on your Android device.
2. Go to **Sources** > **Add Source**.
3. Enter `0-BlackSpectrum-0/MAL-Patches` (or click [here to add](https://morphe.software/add-source?github=0-BlackSpectrum-0/MAL-Patches)).
4. Select **MyAnimeList** (v2.3.16 XAPK or v2.3.15) and apply the patches!

## 🩹 Patches list

<!-- PATCHES_START EXPANDED -->
> **[v1.0.1-dev.1](https://github.com/0-BlackSpectrum-0/MAL-Patches/releases/tag/v1.0.1-dev.1)**&nbsp;&nbsp;•&nbsp;&nbsp;`dev`&nbsp;&nbsp;•&nbsp;&nbsp;2 patches total
<details open>
<summary>📦 MyAnimeList&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

**🎯 Supported versions:**

| 2.3.16 | 2.3.15 |
| :---: | :---: |

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [AMOLED black theme](#amoled-black-theme) | Replaces dark mode surfaces and MAL WebView pages with solid pure black (#000000), leaving light mode unchanged. |  |
| [Open links in app](#open-links-in-app) | Opens myanimelist.net web links directly in the MyAnimeList app instead of an external browser. |  |

</details>

<!-- PATCHES_END -->

### 🔗 Link handling & split bundles

- **Android 11 and below**: Because a re-signed APK cannot pass Android App Links verification (`autoVerify`), tapping a `myanimelist.net` link shows the system **"Open with"** chooser the first time. Select the patched MyAnimeList app and tap **Always**.
- **Android 12+**: Enable **"Open supported links"** and select `myanimelist.net` hosts under **Settings > Apps > MyAnimeList > Open by default**.
- **Package rename**: If you enable package renaming in Morphe Manager, no extra configuration is needed in these patches — link routing reads `@string/scheme` from app resources rather than hardcoding the application ID (update the **Open by default** permission on the renamed app if needed).

### 🛠️ Building locally

- Ensure Java 21 is installed.
- Run `./gradlew buildAndroid` (or `gradlew.bat buildAndroid` on Windows).
- The built `.mpp` patch bundle will be generated in `patches/build/libs/patches-*.mpp`.

## 📜 License

Spectre patches are licensed under the [GNU General Public License v3.0](LICENSE).

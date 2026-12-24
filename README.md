# Quran Book

An offline Quran reader for Android that shows the **real printed pages** (13-line Indo-Pak Quran) with a realistic
page curl, plus audio, prayer times, Qibla, dua, 99 names, tasbih and quotes.

Kotlin + Jetpack Compose, min SDK 26, target SDK 36, package `com.umarfarooq.quranbook`.

## What is in the app

| Area | Details |
|---|---|
| Splash, Home | Continue Reading, Quick Access (Read Quran, Listen Audio, Bookmarks, Downloads), Popular Surahs |
| Quran tab | Surah index (All / Makki / Madani, search), **Juz index**, **Go to page #**, play button per surah |
| Reader | Real page images from the 30 chapter PDFs, page curl (drag or tap the page edge), page sound, quick toolbar (page settings, overlay, sound, night mode, bookmark), Resume where you stopped |
| Page Settings / Reading Settings | Show Quick Toolbar, Page Sound, Night Mode, Custom Brightness (+slider), Page Preset (Preset-1..8), Custom Font Color, Page Reflection, Page Overlay (colour + intensity), Show Latest Bookmark on Top, Indo Pak Edition, Restore Defaults |
| Bookmarks | List, delete one, delete all |
| Audio | Mishary Rashid Alafasy, background playback with notification, speed, repeat, sleep timer, download for offline |
| More | Prayer Times (offline calculation, reminders), Qibla compass, Daily Dua, 99 Names, Tasbih counter, Islamic Quotes |
| Settings | App language, Audio settings, Reading settings, Notifications, Dark mode, About, Share, Rate, Privacy Policy |
| Downloads | Download / delete chapters and audio |

## How the pages work

The Quran pages come from the 30 PDFs published at <https://quran-online.ca/pdf-quran-chapters.html>
(`Chapter01.pdf` ... `Chapter30.pdf`, one per para / juz). The app renders them with Android's `PdfRenderer`.

* **Bundled build (default in the workflow):** `tools/fetch_pdfs.py` downloads the PDFs while GitHub builds the app,
  counts their pages and packs them into the APK/AAB, so the app works offline from the first start.
* **Small build:** run the workflow manually and set `bundle_pdfs` to `false` (or set `BUNDLE_PDFS: "false"` in
  `.github/workflows/android.yml`). Each para is then downloaded the first time it is opened, or from **Downloads**.
* If the site cannot be reached during the build, the build still succeeds and the app downloads the paras at run time.

Please make sure you are allowed to redistribute these PDFs inside your app.

Page numbers: the 30 PDFs contain 848 numbered Quran pages (para 1 = pages 1-28 ... para 30 = pages 819-848) and 14
appendix pages (A-1 .. A-14) at the end of `Chapter30.pdf`. The sizes are stored in `app/src/main/assets/chapters.json`
and are replaced by the real values by `tools/fetch_pdfs.py`. The app also corrects itself if a PDF has a different
number of pages.

### Surah start pages (please verify)

* **Juz index is exact** (every para PDF starts with its para).
* `app/src/main/assets/surah_pages.json` lists, for each surah, `c` = chapter PDF, `p` = page inside that PDF and
  `x:1` when the value is exact. Ten surahs are exact (those that begin a para, plus Al-Fatihah and Al-Baqarah).
  **The other pages are estimates** (derived from the line layout of a very similar 13-line Quran) and can be one or
  two pages off. The Surah index shows `≈ Page N` for estimated entries. To make an entry exact, open the page in the
  app, note the chapter and page, edit `c` / `p` and add `"x":1`.

## Build

Open the folder in Android Studio, or: `gradle :app:assembleDebug` (Gradle 8.11.1, JDK 17).
Optional, to bundle the PDFs locally: `pip install pypdf && python tools/fetch_pdfs.py`.

## GitHub Actions (`.github/workflows/android.yml`)

| Job | When | Output |
|---|---|---|
| Debug APK | every push, PR, manual run | `QuranBook-debug-apk` artifact |
| Signed release AAB | push to main/master, `v*` tags, manual run | `QuranBook-release-aab` artifact (+ attached to the GitHub Release on tags) |

### Signing secrets

```bash
keytool -genkeypair -v -keystore release.jks -alias quran -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 release.jks > keystore.b64      # macOS: base64 -i release.jks -o keystore.b64
```

Add these in GitHub > Settings > Secrets and variables > Actions:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | contents of `keystore.b64` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `quran` (or your alias) |
| `KEY_PASSWORD` | key password |

`versionCode` is the workflow run number. Change `versionName` in `app/build.gradle.kts`.
Release: `git tag v1.1.0 && git push origin v1.1.0`.

Google Play limits the base module to 200 MB. If the bundled PDFs are larger, build with `bundle_pdfs=false`.

## Settings you may want to change

`app/src/main/java/com/umarfarooq/quranbook/AppConfig.kt`: PDF source URL, privacy policy URL (when empty the app shows
a built-in policy), contact e-mail, audio sources.

## Credits

Pages: quran-online.ca. Recitation: Mishary Rashid Alafasy via the Islamic Network audio CDN (fallback mp3quran.net).
Quran text used for duas and quotes: `quran-json` (Tanzil). Font: Amiri Quran (SIL OFL).
Prayer times use the praytimes.org method (checked against an independent solar library to within half a minute).

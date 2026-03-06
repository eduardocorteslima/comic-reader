# Comic Reader — Feature Specification

This document tracks the full feature specification of the app.
Use it as the source of truth when planning new evolutions.

---

## Status Legend

| Symbol | Meaning |
|---|---|
| ✅ | Implemented |
| 🔄 | Partial / In progress |
| ⬜ | Planned |
| ❌ | Decided against |

---

## 1. File Support

| Feature | Status | Notes |
|---|---|---|
| CBZ (ZIP-based) | ✅ | Java ZipInputStream, buffered 64KB |
| CBR (RAR-based) | ✅ | junrar library, temp file approach |
| PDF | ✅ | android.graphics.pdf.PdfRenderer |
| CB7 (7-zip) | ⬜ | Requires Apache Commons Compress or similar |
| CBT (TAR-based) | ⬜ | Rare format, low priority |
| EPUB (comics) | ⬜ | Would require HTML/CSS renderer |
| DJVU | ⬜ | Needs native library (DjVuLibre) |
| Password-protected archives | ⬜ | junrar supports it; needs UI for password input |

---

## 2. Reader

| Feature | Status | Notes |
|---|---|---|
| ViewPager2 horizontal mode | ✅ | Default reading mode |
| ViewPager2 vertical mode | ✅ | Toggle from toolbar |
| Pinch-to-zoom | ✅ | Custom ZoomableImageView |
| Double-tap zoom | ✅ | Toggles fit ↔ 2.5x |
| Pan after zoom | ✅ | With boundary clamping |
| Tap left/right to navigate | ✅ | 25% zones |
| Tap center to toggle UI | ✅ | |
| Swipe navigation | ✅ | Native ViewPager2 |
| Immersive fullscreen | ✅ | WindowInsetsController |
| Keep screen on while reading | ✅ | FLAG_KEEP_SCREEN_ON |
| Right-to-left (manga) mode | ⬜ | Reverse page order + swipe direction |
| Continuous vertical scroll | ⬜ | RecyclerView-based mode instead of ViewPager2 |
| Double-page spread (landscape) | ⬜ | Show two pages side-by-side on wide screens |
| Page brightness control | ⬜ | Overlay or WindowManager brightness |
| Night / sepia filter | ⬜ | ColorMatrix on canvas |
| Auto-page-turn (timer) | ⬜ | Configurable interval |
| Page cropping / trim borders | ⬜ | Remove white margins from scans |
| Zoom memory per page | ⬜ | Restore zoom level when returning to a page |

---

## 3. Library

| Feature | Status | Notes |
|---|---|---|
| Recent comics list | ✅ | Sorted by last opened date |
| Thumbnails | ✅ | First page cached to disk |
| Reading progress bar | ✅ | Per comic, stored in Room |
| Open file via SAF picker | ✅ | ActivityResultContracts.OpenDocument |
| Registered as default handler | ✅ | Intent filters for .cbz/.cbr/.pdf |
| Delete comic from library | ✅ | Long press |
| Grid layout option | ⬜ | Toggle between list and grid view |
| Search / filter | ⬜ | By title |
| Sort options | ⬜ | By title, date, progress |
| Collections / folders | ⬜ | Group comics into user-defined shelves |
| Scan folder automatically | ⬜ | Watch a directory and auto-import new comics |
| Import from cloud (Drive, Dropbox) | ⬜ | Needs provider integration |
| Cover editor | ⬜ | Let user pick a different page as cover thumbnail |
| Batch delete | ⬜ | Select multiple and delete |
| Reading statistics | ⬜ | Total pages read, time spent, etc. |

---

## 4. Reading Progress

| Feature | Status | Notes |
|---|---|---|
| Last page saved per file | ✅ | Room DB, updated on every page change |
| Total pages stored | ✅ | Updated after extraction |
| Last opened date | ✅ | |
| Auto-resume on reopen | ✅ | |
| Bookmarks | ⬜ | Multiple saved positions per comic |
| Reading history | ⬜ | Full log of sessions |
| Export / import progress | ⬜ | Backup to JSON or cloud |
| Cross-device sync | ⬜ | Firebase or custom backend |

---

## 5. Performance

| Feature | Status | Notes |
|---|---|---|
| Streaming extraction (no full load) | ✅ | Extracted to cache dir, Coil loads from disk |
| Offscreen page limit = 2 | ✅ | ViewPager2 preloads 2 adjacent pages |
| Large archive support (100MB+) | ✅ | Buffered I/O, no full memory load |
| Cache cleared on reader close | ✅ | onDestroy clears cache dir |
| Background extraction (coroutines) | ✅ | Dispatchers.IO |
| Image decode optimization | 🔄 | Coil handles it; custom BitmapFactory options could help for huge images |
| Memory cache tuning | ⬜ | Configure Coil's memory cache size |
| Disk cache tuning | ⬜ | Coil disk cache for already-decoded pages |
| Progressive loading indicator per page | ⬜ | Shimmer or skeleton while page loads |
| Pre-extraction in background | ⬜ | Start extracting next pages before user reaches them |

---

## 6. UI / Theming

| Feature | Status | Notes |
|---|---|---|
| Material Design 3 | ✅ | |
| Light theme | ✅ | |
| Dark theme | ✅ | Follows system |
| AMOLED black theme | ✅ | surface = #000000 in night colors |
| Dynamic color (Material You) | ⬜ | wallpaperColors API, Android 12+ |
| Custom accent color picker | ⬜ | User-defined seed color |
| Font size for UI labels | ⬜ | |
| Tablet / large screen layout | ⬜ | Side panel library + reader split view |
| Landscape reader optimizations | ⬜ | Double-page spread, wider tap zones |

---

## 7. Settings Screen

| Feature | Status | Notes |
|---|---|---|
| Settings screen | ⬜ | PreferenceFragmentCompat or custom Activity |
| Default reading direction | ⬜ | LTR / RTL / Vertical |
| Default zoom level | ⬜ | Fit width / fit page / custom % |
| Keep screen on toggle | ⬜ | Currently always on while reading |
| Theme selector | ⬜ | Light / Dark / AMOLED / System |
| Cache size limit | ⬜ | Auto-clear when limit exceeded |
| Clear all cache | ⬜ | Manual button |
| About / version info | ⬜ | |

---

## 8. Notifications & Widgets

| Feature | Status | Notes |
|---|---|---|
| Reading notification (ongoing) | ⬜ | Shows current comic + page while reading |
| Home screen widget | ⬜ | Last read comic shortcut |

---

## 9. Architecture & Code Quality

| Feature | Status | Notes |
|---|---|---|
| MVVM + Repository | ✅ | |
| StateFlow | ✅ | ReaderState, LibraryViewModel |
| Coroutines | ✅ | All I/O on Dispatchers.IO |
| Room DB | ✅ | ComicEntity, ComicDao |
| ViewBinding | ✅ | All activities and adapters |
| Dependency injection (Hilt) | ⬜ | Currently manual construction in ViewModels |
| Unit tests | ⬜ | ArchiveExtractor, Repository, ViewModel |
| UI tests (Espresso) | ⬜ | |
| CI/CD (GitHub Actions) | ⬜ | Auto-build + publish APK to releases on push |

---

## 10. Distribution

| Feature | Status | Notes |
|---|---|---|
| Debug APK (GitHub Releases) | ✅ | v1.0 attached to release |
| Local HTTP server for LAN install | ✅ | serve_apk.py |
| Signed release APK | ⬜ | Needs keystore setup |
| Google Play Store listing | ⬜ | Needs release signing + store assets |
| F-Droid | ⬜ | Needs reproducible build setup |

---

## Implementation Notes

### Adding a new archive format
1. Add a new value to `ArchiveType` enum in `ArchiveExtractor.kt`
2. Add detection logic in `detectType()` (MIME type, extension, magic bytes)
3. Add extraction method `extractXxx()` returning `List<File>`
4. Wire it into the `extract()` when-expression
5. Add intent filter in `AndroidManifest.xml` if needed

### Adding a Settings screen
1. Create `SettingsActivity` + `fragment_settings.xml`
2. Use `PreferenceFragmentCompat` or a plain RecyclerView
3. Store preferences in `SharedPreferences` or `DataStore`
4. Inject preferences into `ReaderViewModel` and `LibraryViewModel`

### Adding Hilt dependency injection
1. Add `hilt-android` and `hilt-compiler` to `libs.versions.toml`
2. Annotate `Application` class with `@HiltAndroidApp`
3. Replace manual repository construction in ViewModels with `@Inject`
4. Annotate Activities with `@AndroidEntryPoint`

### Setting up GitHub Actions CI
Create `.github/workflows/build.yml` to run `./gradlew assembleDebug` on every push and upload the APK as a release artifact.

# Comic Reader

A lightweight, fast Android comic reader supporting CBZ, CBR and PDF files.

## Download

**[⬇ Download latest APK](https://github.com/eduardocorteslima/comic-reader/releases/latest)**

> Requires Android 8.0 (API 26) or higher.

---

## Features

- **Formats:** CBZ, CBR and PDF
- **Reader:** ViewPager2 with pinch-to-zoom, double-tap zoom, swipe navigation
- **Tap zones:** left 25% = previous page · right 25% = next page · center = toggle UI
- **Modes:** horizontal and vertical reading
- **Progress:** automatically saves last page read per file
- **Library:** recent comics list with thumbnails and progress bar
- **Themes:** Light, Dark and AMOLED black (follows system)
- **Fullscreen:** immersive mode, hides system UI while reading
- **File opening:** Storage Access Framework + registered as default handler for `.cbz` `.cbr` `.pdf`

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| Architecture | MVVM + Repository |
| UI | Material Design 3, ViewBinding |
| Async | Coroutines + StateFlow |
| Database | Room |
| Image loading | Coil |
| ZIP extraction | Java ZipInputStream |
| RAR extraction | junrar |
| PDF rendering | android.graphics.pdf.PdfRenderer |
| Min SDK | API 26 (Android 8.0) |
| Target SDK | API 36 |

---

## Project Structure

```
app/src/main/
├── kotlin/com/comicreader/
│   ├── data/
│   │   ├── db/          # Room entities, DAO, Database
│   │   └── repository/  # ComicRepository
│   ├── viewmodel/       # LibraryViewModel, ReaderViewModel
│   ├── ui/
│   │   ├── library/     # LibraryActivity, ComicListAdapter
│   │   └── reader/      # ReaderActivity, PageAdapter, ZoomableImageView
│   └── util/            # ArchiveExtractor, UriUtils
└── res/
    ├── layout/          # activity_library, activity_reader, item_comic, item_page
    ├── values/          # themes, colors, strings
    └── xml/             # file_paths (FileProvider)
```

---

## Build

### Requirements

- Android Studio Hedgehog or newer
- Android SDK Platform 36
- JDK 17

### Steps

```bash
# Clone
git clone git@github.com:eduardocorteslima/comic-reader.git
cd comic-reader

# Build debug APK
./gradlew assembleDebug

# APK output
app/build/outputs/apk/debug/app-debug.apk
```

### Install via ADB

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Serve APK over local network

```bash
python3 serve_apk.py
# Open http://<your-mac-ip>:8080 on your Android browser
```

---

## Roadmap

See [SPEC.md](SPEC.md) for the full feature specification and planned evolutions.

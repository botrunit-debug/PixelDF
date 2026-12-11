# PixelDF

**PixelDF** (`com.khcloudfile.pixeldf`) is an Android mobile-first graphic design, vector illustration, and typography studio built with **Kotlin** and **Jetpack Compose**, combining layered raster/text workflows inspired by PixelLab with precision Bezier vector and Shape Builder tooling inspired by Adobe Illustrator.

---

## Features

### 1. Studio Interface & Workspace
- **Square Tooling UI**: Crisp square-edged controls with a blue studio top bar (`#4285F4`), Light & Dark Chrome modes, and clean icon feedback on click.
- **Draggable & Resizable Floating Popups**: Tapping any of the 5 bottom dock tabs (**Layers**, **Text**, **Shapes**, **Effects**, **Projects**) opens a movable, resizable floating toolbar that automatically adapts between vertical and horizontal icon+label layouts without blocking the canvas.
- **Document & Artboard Controls**: Preset page sizes (**A4**, **A3**, **Letter**, **Custom**) with unit conversion (**Pixels**, **Inches**, **CM**, **Meters**), pinch-to-zoom, two-finger pan, zoom lock, customizable grid divisions, and smart alignment snap guides.

### 2. Layer System
- **Translucent Top-Left Layers Panel**: Opens as a 30% black transparent overlay directly below the top bar so the canvas remains visible while managing layers.
- **Long-Press Drag Reordering**: Hold and drag any text, image, shape, sticker, or vector path layer up/down to change z-order with haptic feedback.
- **Per-Layer Controls**: Lock, Rename/Edit, Hide/Show, Delete, Duplicate, Opacity, Clipping Masks, Blend Modes, Multi-Select, and Merge.

### 3. Typography & Universal Font Picker (100 Bundled Fonts)
- **60 Free Unicode Bangla + 40 Free English Fonts**: Includes **All (100) | Bangla (60) | English (40)** language filter tabs, live Bangla glyph preview, and **FONTS / MY FONTS / RECENT** tabs with dark category banners.
- **Multi-Format Font Support**: Import single fonts, multiple files, `.zip` font packs, or entire folders supporting `.ttf`, `.otf`, `.ttc`, `.otc`, `.woff` (built-in WOFF 1.0 → SFNT decoder), and `.dfont`.
- **Advanced Text Styling**: Size, alignment, Bold, Italic, **Underline (`U`)**, **Text Padding**, letter & line spacing, curved/bending text, background box with corner radius, stroke, shadow, emboss, 3D shadow, texture fills, 3D rotate/perspective, and **Bangla + English Quotes**.

### 4. Vector Drawing, Bezier Pen, Templates & Stickers
- **12 Starter Presets & 12 Text Styles**: Includes *Default*, *THIN*, *Keep Calm*, *3D Text*, *Meme*, *Curved*, *Reflection*, *Shiny*, *Simple*, *Craft Emblem*, *Neon Quote*, and *Sunset*, plus **16 Procedural Vector Stickers** and **14 Background Presets**.
- **Illustrator-Style Bezier Pen Tool**: Corner, Smooth, Symmetric, and Asymmetric anchor joins, live rubber-band curve preview, 45°/90° angle constraint, handle symmetry toggle, midpoint node insertion, path splitting, open-path joining, smooth path tool, path eraser, and raw SVG path data view.
- **Interactive Shape Builder**: Detects overlapping closed path intersections and regions so you can drag across regions to merge (`UNION`), delete (`SUBTRACT`), or recolor individual faces, plus Boolean operations (`Union`, `Subtract`, `Intersect`, `Exclude`) and photo-to-vector tracing.

### 5. Image Tools, Import & Export
- **Image & Background Tools**: Gallery picker, camera capture, online image search/URL import, crop, brightness/contrast/filters, and color-key / edge-flood background removal.
- **Project Persistence & Multi-Format Export**: Save and reopen `.plp` / `.plp.zip` projects stored locally via Room & DataStore; import/export **Adobe Illustrator (`.ai`)**, **SVG**, **PDF**, **PNG**, **JPG**, and **WEBP** with quality/dimension presets and Quick Share.

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM (`ViewModel`, `StateFlow`, Kotlin Coroutines & Flow)
- **Rendering & Graphics**: Android `Canvas`, `Path`, `PathMeasure`, custom vector/bezier & PDF/SVG/AI codecs
- **Persistence**: Room (`ProjectDatabase`), Jetpack DataStore (`StudioPreferences`)
- **Build System**: Gradle (Kotlin DSL, Version Catalog)

---

## Project Structure

```text
app/src/main/java/com/example/
├── data/          # Room entities/DAO, project repository, preferences, shapes/stickers/quotes/styles
├── engine/        # FontFormatImporter (WOFF/TTF/OTF/TTC/ZIP), ShapeBuilderEngine, AiFormatCodec, SvgExporter, VectorPathUtils, StudioAssetCache
├── model/         # Document, layer, bezier node, style, tool, and UI models
├── ui/
│   ├── canvas/    # Interactive vector canvas & gesture/pen/shape-builder rendering
│   ├── components/# TopBar, LayersDrawer, DraggableResizablePopup, FontPickerDialog, Inspectors, Export/Project dialogs
│   └── theme/     # Material 3 colors, typography, and studio themes
└── viewmodel/     # VectorCraftViewModel & StudioUiState
```

---

## Building & Testing

- **Minimum SDK**: 24 | **Target / Compile SDK**: 36 | **Version**: `1.0.2` (`versionCode = 3`)
- **Build Debug APK**:
  ```bash
  ./gradlew :app:assembleDebug
  ```
- **Run Unit Tests**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Pre-built APK**: Check [GitHub Releases](https://github.com/botrunit-debug/PixelDF/releases) for downloadable APK builds.

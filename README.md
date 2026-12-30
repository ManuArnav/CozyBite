# CozyBite

**A cozy, 100% offline Android meal & calorie tracker with on-device AI food recognition and monocular depth-based portion estimation.**

![Version](https://img.shields.io/badge/version-1.5-FAA992?style=flat-square)
![Platform](https://img.shields.io/badge/platform-Android%209%2B%20(API%2028%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square)
![Privacy](https://img.shields.io/badge/network-Zero%20Internet%20Permission-2EA043?style=flat-square)
![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)

CozyBite helps you log daily meals quickly without accounts, subscriptions, or cloud uploads. Point your camera or pick a photo from your gallery—MediaPipe identifies the dish on-device, TensorFlow Lite estimates portion size from a monocular depth map, and your food log stays entirely on your phone.

---

## Features

- **100% Offline & Private**
  - `android.permission.INTERNET` is explicitly stripped from the manifest (`tools:node="remove"`).
  - No accounts, analytics, ads, or external servers. All logs, favorites, settings, and meal thumbnails are stored locally on the device.
- **On-Device AI Meal Scanning**
  - **Camera or Gallery:** Scan directly from the camera (`TakePicturePreview`) or select any image from the gallery (`GetContent`), downsampled to keep memory low.
  - **Food Classification:** Uses Google's AIY Food V1 TFLite classifier via **MediaPipe Tasks Vision** (`food.tflite` + `labels.csv`), returning top-3 predictions, filtering out `__background__`, and matching labels (≥ 20% confidence) against the built-in food list via word-boundary regexes.
  - **Depth-Based Portion Estimation:** Runs a monocular depth model (`depth.tflite`) with **TensorFlow Lite** on 4 CPU threads to suggest **Small (0.5×)**, **Medium (1.0×)**, **Large (1.5×)**, or **XL (2.0×)** portions. If `depth.tflite` is absent, it gracefully falls back to a `1×` default.
  - **Auto-Log or Review:** Either review detected meals in a rich bottom sheet (with confidence badge, scanner preview, macro breakdown, ±0.5× stepper, **Skip** quick-accept, and *"Wrong food? Change item"*) or enable **Auto-log after scan** in Settings.
- **Quick Manual Logging & Favorites**
  - **23 built-in foods** (including everyday Indian and international dishes) organized into **Meals**, **Snacks**, **Drinks**, and **Favorites**.
  - Star/unstar cards to curate Favorites, tap **+ Quick Add** for instant 1× logging, or tap a card to customize serving size.
- **Warm Dark Calorie Dashboard**
  - Animated **Calorie Arc Card** with coral glow (turns red when over limit), remaining/over-limit readout, and live **Carbs**, **Protein**, and **Fat** pills.
  - Tap the arc anytime to adjust your daily limit (`1,200–5,000 kcal`) via slider, quick `±50 / ±100` buttons, or exact input.
  - Today's Log with circular JPEG meal thumbnails (`240 px` max side) and tap-to-remove confirmation.
- **History & Statistics**
  - **History tab:** Interactive weekly bar chart with previous/next week navigation, color-coded over-limit bars, weekly total & average per logged day, and tap-to-delete entries for any selected day.
  - **Stats tab:** Total intake, daily average, days tracked, logged days within limit, and current logging streak.
- **Custom Settings**
  - Personalize greeting name, adjust daily calorie goal, toggle auto-log after scan, and wipe the food log with a two-tap safety confirmation (also deletes stored thumbnails).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Language** | Kotlin `2.0.21` (JVM target `17`) |
| **UI** | Jetpack Compose + Material 3 (BOM `2024.12.01`), custom Canvas icons & charts |
| **Activity / Lifecycle** | `androidx.activity:activity-compose:1.9.3` |
| **Food Classification** | MediaPipe Tasks Vision `0.10.14` (`ImageClassifier` + `food.tflite`) |
| **Depth Estimation** | TensorFlow Lite `2.16.1` (`Interpreter` + `depth.tflite`) |
| **Persistence** | Android `SharedPreferences` + internal app storage (`filesDir/thumbs/`) |
| **Build System** | Gradle `8.9`, Android Gradle Plugin `8.7.3` |
| **SDK Targets** | `minSdk = 28` (Android 9), `compileSdk = 35`, `targetSdk = 35` |

---

## Project Structure

```text
CozyBite/
├── app/
│   ├── build.gradle.kts                 # App config, SDK versions, Compose, MediaPipe, TFLite
│   └── src/main/
│       ├── AndroidManifest.xml          # Strips INTERNET permission, registers MainActivity
│       ├── assets/
│       │   ├── labels.csv               # AIY Food V1 label map (2,024 classes + background)
│       │   ├── food.tflite              # [not committed] Food classifier model
│       │   └── depth.tflite             # [not committed, optional] Monocular depth model
│       └── java/com/cozybite/
│           ├── Data.kt                  # Food catalog, Store, thumbnails, AI & depth pipeline
│           ├── Ui.kt                    # Palette, custom icons, CalorieArcCard, ScannerPreview, snackbar
│           └── MainActivity.kt          # App state, 4-tab navigation, scan flow, dialogs & bottom sheet
├── gradle/wrapper/
│   └── gradle-wrapper.properties        # Gradle 8.9 distribution
├── build.gradle.kts                     # Root plugin versions (AGP 8.7.3, Kotlin 2.0.21)
├── settings.gradle.kts                  # Root project name & :app module
├── gradle.properties                    # AndroidX enabled
├── CONTRIBUTING.md                      # Contribution guide
├── LICENSE                              # MIT License
└── README.md
```

---

## Getting Started

### Prerequisites

- [Android Studio](https://developer.android.com/studio) (recent version supporting AGP `8.7.3`)
- JDK `17`
- Android SDK `35` (`minSdk = 28` device or emulator)
- Internet access **once** for Gradle sync and downloading model files (the built app itself runs completely offline)

### Model Assets (Required for AI Scanning)

Large `.tflite` model binaries are excluded from Git via `.gitignore`. Place them in `app/src/main/assets/`:

1. **`food.tflite`** *(required for scanning)*
   - Download the **AIY Vision Classifier Food V1** TFLite model from [Kaggle Models (Google AIY)](https://www.kaggle.com/models/google/aiy) (TF Lite tab → `vision-classifier-food-v1`).
   - Rename it to `food.tflite` and place it at `app/src/main/assets/food.tflite`.
2. **`labels.csv`** *(already included in this repo)*
   - Originally from [`aiy_food_V1_labelmap.csv`](https://www.gstatic.com/aihub/tfhub/labelmaps/aiy_food_V1_labelmap.csv).
3. **`depth.tflite`** *(optional, enables automatic portion sizing)*
   - Download a monocular depth TFLite model such as **MiDaS v2.1 Small Lite** (`.tflite`) and place it at `app/src/main/assets/depth.tflite`.
   - If omitted, CozyBite still runs normally and defaults portion estimates to `1× (Medium)`.

### Build & Run

1. Clone this repository:
   ```bash
   git clone https://github.com/ManuArnav/CozyBite.git
   cd CozyBite
   ```
2. Copy the model file(s) into `app/src/main/assets/`.
3. Open the folder in Android Studio and let Gradle sync.
4. Build the APK via **Build → Build APK(s)** (output: `app/build/outputs/apk/debug/app-debug.apk`), or run directly on a connected device/emulator.

> **Note:** `app/build.gradle.kts` sets `androidResources { noCompress += "tflite" }`, which is required so Android can memory-map `.tflite` files directly from the APK.

---

## How On-Device Portion Estimation Works

When you scan a meal, `estimatePortion()` in [`Data.kt`](app/src/main/java/com/cozybite/Data.kt) runs `depth.tflite` through TensorFlow Lite:

1. **Flexible tensor handling:** Automatically detects `NHWC` vs `NCHW` layout and `UINT8` vs `FLOAT32` tensors (applying ImageNet normalization `(x - mean) / std` for float inputs and quantization de-scaling for uint8 outputs).
2. **Robust normalization:** Samples the depth map, computes the 5th and 95th percentiles (`p5`, `p95`), and normalizes values to `[0, 1]`.
3. **Background plane subtraction:** Uses median depth of the four 12% corner patches to fit a bilinear background plane (approximating the table/plate surface).
4. **Volume scoring:** Pixels raised more than `0.22` above the plane form the foreground region. A combined score `fgArea × (0.4 + meanHeight × 1.2)` maps to:
   - `< 0.22` → **Small** (`0.5×`)
   - `< 0.62` → **Medium** (`1.0×`)
   - `< 0.80` → **Large** (`1.5×`)
   - `≥ 0.80` → **XL** (`2.0×`)
5. **Flat-scene safeguard:** Uniform or very flat/top-down scenes (`fgArea < 6%` and low center-vs-corner difference) fall back to `1× (Medium)` rather than guessing wildly.

---

## Customizing the Food Database

All 23 built-in foods are defined in `FOODS` inside [`app/src/main/java/com/cozybite/Data.kt`](app/src/main/java/com/cozybite/Data.kt):

| Group | Included Foods |
| --- | --- |
| **Meals** | Roti / Chapati, Paratha, Cooked rice, Dal, Sabzi, Paneer curry, Chicken curry, Biryani, Pizza, Burger |
| **Snacks** | Idli, Dosa, Poha, Samosa, Vada pav, Egg, Banana, Apple, Salad |
| **Drinks** | Tea with milk and sugar, Coffee with milk and sugar, Milk, Soft drink |

To add, remove, or tweak servings/macros, edit `FOODS` and rebuild. Each item supports comma-separated `keys` used for case-insensitive word-boundary matching against classifier labels.

---

## Privacy & Local Storage

- **No network access:** `INTERNET` permission is removed in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml).
- **Meal log & preferences:** Stored in `SharedPreferences("cozy", MODE_PRIVATE)` using pipe-delimited rows (`time|date|name|qty|kcal|thumb`), plus `favs`, `goal`, `name`, and `autoLog`.
- **Thumbnails:** Saved as compressed JPEGs (max side `240 px`, quality `80`) inside `context.filesDir/thumbs/` and cleaned up whenever an entry or the full log is deleted.

---

## Limitations

- **Approximate nutrition:** Built-in calorie and macro numbers reflect typical home servings and are estimates, not medical or dietary advice.
- **Camera resolution:** The camera button uses `ActivityResultContracts.TakePicturePreview()`, which provides a fast preview bitmap rather than a full-resolution photo. For higher-resolution shots, use the **Gallery** button.
- **Monocular depth is heuristic:** Single-image depth cannot know true physical scale, so portion sizing works best as a quick starting point you can adjust with the `±0.5×` stepper.
- **App version:** Current source is **v1.5** (`versionCode = 6`).

---

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## License

This project is licensed under the [MIT License](LICENSE).

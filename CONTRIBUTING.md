# Contributing to CozyBite

Thanks for your interest in contributing to CozyBite! Contributions of all sizes—bug fixes, new food items, UI polish, and documentation improvements—are welcome.

## Getting Started

1. Fork the repository and clone it locally.
2. Follow the model setup steps in [README.md](README.md#model-assets-required) to place `food.tflite` (and optionally `depth.tflite`) in `app/src/main/assets/`.
3. Open the project in Android Studio and let Gradle sync.
4. Create a feature branch:
   ```bash
   git checkout -b feat/your-change
   ```

## Adding or Updating Foods

Built-in foods live in the `FOODS` list in [`app/src/main/java/com/cozybite/Data.kt`](app/src/main/java/com/cozybite/Data.kt). Each entry uses:

```kotlin
Food(
    name = "Display Name",
    unit = "piece",          // serving unit shown in UI
    kcal = 150,              // calories per serving
    group = "Meals",         // "Meals", "Snacks", or "Drinks"
    keys = "keyword1,key2",  // comma-separated regex keywords for AI label matching
    icon = "🍽",             // fallback emoji icon
    carbs = 20,              // grams per serving
    protein = 5,             // grams per serving
    fat = 4                  // grams per serving
)
```

Keep calorie and macro estimates representative of a typical home serving.

## Guidelines

- **Keep it offline-first:** Do not re-add `android.permission.INTERNET` or introduce cloud dependencies.
- **Do not commit large binaries:** Keep `*.tflite`, `*.apk`, and `local.properties` out of Git (already listed in `.gitignore`).
- **Match the existing style:** CozyBite uses Jetpack Compose Material 3 with a warm dark coral palette defined in `Ui.kt`.
- **Keep changes focused:** One logical fix or feature per pull request, with a clear description of what changed and how you tested it on an Android device or emulator.

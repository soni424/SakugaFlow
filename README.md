# Sakuga Viewer - Android App

A modern Android application built with Kotlin and Jetpack Compose for viewing sakuga (high-quality animation) content.

## Prerequisites

Before you begin, ensure you have the following installed:

1. **Android Studio** (Latest stable version recommended)
   - Download from: https://developer.android.com/studio

2. **JDK 17 or higher**
   - Android Studio typically bundles a compatible JDK

3. **Android SDK**
   - Minimum SDK: API 24 (Android 7.0)
   - Target SDK: API 36
   - Compile SDK: API 36

4. **Gemini API Key** (Required for AI features)
   - Get your API key from: https://makersuite.google.com/app/apikey

## Project Setup

### 1. Clone the Repository

```bash
git clone <repository-url>
cd sakuga-viewer
```

### 2. Configure API Keys

Create a `.env` file in the project root based on the example:

```bash
cp .env.example .env
```

Edit `.env` and add your Gemini API key:

```
GEMINI_API_KEY=your_actual_api_key_here
```

**Note:** For production builds, you can also set these as environment variables or use Android Studio's Secrets plugin.

### 3. Configure Signing (Optional for Debug Builds)

For debug builds, the project uses a default debug keystore. No additional configuration needed.

For release builds, you need to:

1. Create a keystore file (or use the existing `my-upload-key.jks`)
2. Set the following environment variables:
   ```bash
   export KEYSTORE_PATH=/path/to/your/keystore.jks
   export STORE_PASSWORD=your_store_password
   export KEY_PASSWORD=your_key_password
   ```

Or place your keystore as `my-upload-key.jks` in the project root.

### 4. Sync Gradle Dependencies

Open the project in Android Studio and let it sync automatically, or run:

```bash
./gradlew build --refresh-dependencies
```

## Building the App

### Debug Build

```bash
./gradlew assembleDebug
```

The APK will be located at: `app/build/outputs/apk/debug/app-debug.apk`

### Release Build

```bash
./gradlew assembleRelease
```

The APK will be located at: `app/build/outputs/apk/release/app-release.apk`

## Running the App

### Option 1: Android Studio

1. Open the project in Android Studio
2. Connect an Android device or start an emulator
3. Click the **Run** button (green play icon) or press `Shift + F10`

### Option 2: Command Line with ADB

1. Connect your Android device via USB (enable USB debugging)
2. Install and run:

```bash
./gradlew installDebug
adb shell am start -n com.aistudio.sakugaviewer.zxywd/.MainActivity
```

### Option 3: Direct APK Installation

1. Build the APK using the commands above
2. Transfer the APK to your device
3. Install using:

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Emulator Setup

If you don't have a physical device:

1. Open **Device Manager** in Android Studio
2. Create a new virtual device with:
   - API Level: 24 or higher
   - Recommended: Pixel device with latest system image
3. Start the emulator and run the app

## Testing

### Run Unit Tests

```bash
./gradlew test
```

### Run Instrumented Tests

```bash
./gradlew connectedAndroidTest
```

### Run Roborazzi Screenshot Tests

```bash
./gradlew verifyRoborazziDemo
```

## Troubleshooting

### Common Issues

**1. "SDK location not found"**
- Create a `local.properties` file in the project root:
  ```
  sdk.dir=/path/to/your/Android/sdk
  ```

**2. "Build failed with Kotlin daemon error"**
- Clean and rebuild:
  ```bash
  ./gradlew clean build
  ```
- Invalidate caches in Android Studio: File → Invalidate Caches / Restart

**3. "Insufficient memory"**
- Increase JVM heap size in `gradle.properties`:
  ```
  org.gradle.jvmargs=-Xmx8g -Dfile.encoding=UTF-8
  ```

**4. "API Key not configured"**
- Ensure `.env` file exists with valid `GEMINI_API_KEY`
- Check that the Secrets Gradle plugin is properly configured

**5. "Signing configuration missing"**
- For debug builds, ensure `debug.keystore` exists
- For release builds, configure environment variables as described above

## Project Structure

```
sakuga-viewer/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/
│   │   │   ├── ui/          # UI components (Composables, ViewModels)
│   │   │   └── data/        # Data layer (Repositories, Models)
│   │   ├── res/             # Resources (layouts, strings, themes)
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml   # Version catalog
├── assets/                  # App assets
├── build.gradle.kts         # Root build configuration
├── settings.gradle.kts      # Project settings
└── gradle.properties        # Gradle properties
```

## Features

- Modern Material Design 3 UI with Jetpack Compose
- MVVM architecture pattern
- Repository pattern for data management
- Coroutines and Flow for asynchronous operations
- Room database for local storage
- Retrofit for network requests
- Coil for image loading
- ExoPlayer for video playback
- Roborazzi for screenshot testing

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Run tests to ensure everything works
5. Submit a pull request

## License

[Add your license information here]

## Support

For issues and questions, please open an issue on the GitHub repository.

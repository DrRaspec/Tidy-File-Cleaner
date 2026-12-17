# Tidy File Cleaner

A small, offline Android app that finds clutter on your phone and moves it to a Trash you can restore from. It has no ads, no analytics and no internet access.

**Source:** https://github.com/DrRaspec/Tidy-File-Cleaner  
**Privacy policy:** https://tidy-file-cleaner-privacy-policy.bunleng.dev/privacy

## What it finds

- Exact duplicate files (size, then partial hash, then SHA-256)
- Similar photos (perceptual hash)
- Large files (threshold configurable)
- Screenshots
- Old downloads (age configurable)
- Junk files (`.tmp`, `.log`, `.bak`, zero-byte files, ...)
- App installers (`.apk`, `.xapk`, `.apks`, `.apkm`)
- Empty folders

Review each category, pick what to remove, and confirm. Nothing is deleted straight away: cleaned files go to an app-private Trash for 30 days and can be restored to their original location. A Files tab lets you browse and clean folders by hand.

## Privacy and permissions

- **No internet permission.** The app cannot send your files or data anywhere. You can verify this in `app/src/main/AndroidManifest.xml`.
- **All files access** (`MANAGE_EXTERNAL_STORAGE`) is needed to scan folders that belong to other apps, such as Downloads and WhatsApp media. On Android 10 and older it uses the standard storage read/write permissions instead.
- Files are read only to compare them. Nothing is moved until you confirm.
- No data is collected. Settings are stored locally on the device.

## Build

Requirements: Android Studio with JDK 17 or newer, Android SDK 37. Min SDK is 24.

```
./gradlew assembleDebug      # debug APK
./gradlew installDebug       # install on a connected device
./gradlew assembleRelease    # release APK (see below)
```

### Signing a release build

Create `keystore.properties` in the project root (it is git-ignored):

```
storeFile=/path/to/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without this file, the release build is produced unsigned. Never commit the keystore or this file.

## Tech

Kotlin, Jetpack Compose (Material 3), no third-party runtime libraries beyond AndroidX. Single module.

## Author

Yong Bunleng (DrRaspec) · https://bunleng.dev · yong.bunleng.cs@gmail.com

## License

MIT, see [LICENSE](LICENSE).

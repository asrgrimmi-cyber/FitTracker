# BUILD.md — from source to an APK on the phone

Machine: Windows. Project root: `C:\Users\Aakashsingh\Downloads\Fightness Tracker`

---

## 1. Prerequisites

| Need | Where it comes from |
|---|---|
| **JDK 17+** | Bundled with Android Studio (JetBrains Runtime). No separate install needed |
| **Android SDK Platform 35** | SDK Manager ▸ SDK Platforms ▸ Android 15 (API 35) |
| **Android SDK Build-Tools 35** | SDK Manager ▸ SDK Tools |
| **Platform-Tools** (`adb`) | SDK Manager ▸ SDK Tools ▸ Android SDK Platform-Tools |
| Gradle 8.9 | Downloaded automatically by the wrapper. Do not install it |

`local.properties` is written by Android Studio on first open. If building from the command
line without ever opening Studio, create it yourself at the project root:

```properties
sdk.dir=C\:\\Users\\Aakashsingh\\AppData\\Local\\Android\\Sdk
```

Note the escaped colon and doubled backslashes — Java properties format, not a Windows path.
This file is gitignored and machine-specific. Never commit it.

---

## 2. Build in Android Studio

1. **File ▸ Open** → select the project root folder (the one containing `settings.gradle.kts`).
2. Wait for Gradle sync. First run downloads Gradle 8.9, AGP 8.7.3 and Compose — several minutes.
3. Phone: Settings ▸ About ▸ tap Build number 7 times ▸ Developer options ▸ **USB debugging on**.
4. Plug in, accept the RSA prompt on the phone, select it in the device dropdown, press **Run**.

---

## 3. Build from the command line

From the project root, in PowerShell or cmd:

```bat
gradlew.bat assembleDebug
```

Output: `app\build\outputs\apk\debug\app-debug.apk`

Other useful targets:

```bat
gradlew.bat installDebug        :: build and push to the connected device in one step
gradlew.bat clean               :: when Gradle starts behaving strangely
gradlew.bat --stop              :: kill stuck daemons
gradlew.bat assembleDebug --info    :: verbose, for diagnosing a failure
```

Install a built APK manually:

```bat
adb devices
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

`-r` reinstalls over the existing app and **keeps the database**. Use it. `adb uninstall` wipes
all logged workouts.

---

## 4. Release APK (optional — for a build that outlives debug installs)

A debug APK works fine on your own phone. Sign a release build when you want a smaller,
optimised APK or one you can hand to someone else.

**Create a keystore once** (keep the file and the passwords somewhere safe — losing it means
you can never update the app in place):

```bat
keytool -genkeypair -v -keystore fittrack-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias fittrack
```

**Create `keystore.properties` at the project root** (already gitignored):

```properties
storeFile=fittrack-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=fittrack
keyPassword=YOUR_KEY_PASSWORD
```

`app/build.gradle.kts` picks this up automatically. Without the file, `assembleRelease` falls
back to the debug key and still produces a working APK.

```bat
gradlew.bat assembleRelease
:: app\build\outputs\apk\release\app-release.apk
```

To install it, uninstall the debug build first — Android refuses to replace an app signed with
a different key. **That wipes the database.** Decide before you have data worth keeping.

---

## 5. When it fails

| Message | Cause and fix |
|---|---|
| `Unsupported class file major version` | Gradle running on the wrong JDK. In Studio: Settings ▸ Build Tools ▸ Gradle ▸ Gradle JDK → the bundled JBR 17+ |
| `Minimum supported Gradle version is X` | AGP and Gradle disagree. They are pinned together — see the version table in `CLAUDE.md` and change both or neither |
| `This project uses AGP 8.7.3 which is newer than Android Studio supports` | Studio is older than the AGP. Use **Tools ▸ AGP Upgrade Assistant**, or lower the AGP version in the root `build.gradle.kts` |
| `SDK location not found` | `local.properties` missing or malformed — see §1 |
| `Failed to install: INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Signed with a different key than what is installed. Uninstall first (this wipes data) |
| `Could not resolve androidx...` | No network, or a corporate proxy. The first build must reach `dl.google.com` and `repo.maven.apache.org` |
| Gradle hangs at "Starting daemon" | `gradlew.bat --stop`, then retry. If it persists, delete `%USERPROFILE%\.gradle\caches` |

---

## 6. Where things end up

```
app\build\outputs\apk\debug\app-debug.apk        debug build
app\build\outputs\apk\release\app-release.apk    release build
%USERPROFILE%\.gradle\                            Gradle caches and downloaded distributions
```

`app\build\` and `.gradle\` are throwaway. Deleting them costs a rebuild and nothing else.

The app's own data lives on the phone at `/data/data/com.aakash.fittrack/` — inaccessible
without root, and **not backed up anywhere**. Logged workouts exist on exactly one device.
Worth remembering before month three.

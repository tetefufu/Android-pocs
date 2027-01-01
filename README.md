# Android POCs

- `spend/` (Spend Log): records HSBC, RAKBANK and Wio spend notifications in a local table (bank, description, value).
- `snoozer/` (Snoozer): snoozes notifications for an hour, until evening, tomorrow, next week or a chosen time. A pinned notification offers "Snooze latest".
- `core/`: shared notification access code.

## Build

Needs JDK 21 and Android SDK platform 37.1.

    ./gradlew test assembleDebug

APKs are written to `*/build/outputs/apk/debug/`. Debug builds are signed with a key local to the
build machine, so an APK built elsewhere needs the old app uninstalled first, which clears its data.

## Install

Open the APK on the phone, then grant notification access in the app. If Android says the setting is
restricted, use App info > menu > Allow restricted settings.

See `PLAN.md` for scope and limits.

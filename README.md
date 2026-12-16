# CustomLock

Xposed/LSPosed module for the RedMagic OS 11 lock screen. It scrambles the
PIN keypad once per unlock and exposes a few keyguard visibility options.

## Features

- **PIN keypad shuffle**: the ten digit cells are rearranged once per unlock.
  On first use two extra `NumPadKey` cells are added to the last row, making a
  fixed 3x4 grid. Later unlocks only change digits and visibility; the view
  hierarchy is not rebuilt.
- **Replace blank cells with repeated digits**: when enabled, all twelve cells
  show digits and two random digits are repeated. When disabled, two randomly
  positioned cells are left empty.
- **Hide PIN extras**: hides EMERGENCY, the fingerprint icon, and the
  CANCEL/DELETE button on the PIN screen.
- **Hide lock-screen shortcuts**: hides the up-arrow and camera shortcuts on
  the lock screen.

The PIN itself is unchanged. Every cell is still a `NumPadKey`, so clicking a
cell appends the digit shown on it.

## Build

Requires JDK 17, Android SDK platform 35, and build-tools 35.0.0.

```sh
./gradlew assembleDebug
```

The build resolves the legacy Xposed API 82 from the Aliyun Maven mirror;
the original `api.xposed.info` repository no longer serves it.

## Install

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The package is `dev.zmeyka.customlock` (this replaced the earlier
`dev.zmeyka.pinscrambler` module). Enable **CustomLock** in the Xposed manager,
select `com.android.systemui` as its scope, and restart SystemUI or reboot.
If the older module is still installed, disable or uninstall it so both do
not hook SystemUI at the same time.

## Settings

Open the **CustomLock** app and toggle:

- Replace blank cells with repeated digits
- Hide EMERGENCY, fingerprint, and CANCEL/DELETE on the PIN screen
- Hide arrow-up and camera shortcuts on the lock screen

Options are stored in device-protected storage and read by the SystemUI hook
through a read-only ContentProvider. Changes apply on the next unlock or
lock-screen refresh.

## Scope and limitations

- Only the MFV keyguard layout used on RedMagic OS 11 at build time is
  targeted; the AOSP fallback layout is left alone.
- The two added cells are not part of the stock appear/disappear animation
  grouping.
- Hiding the PIN extras and lock-screen shortcuts uses simple view-visibility
  overrides. The fingerprint icon is re-hidden after
  `FingerprintUnderLcdFeature.setFingerprintIconVisibility`, and the
  CANCEL/DELETE button after the MFV delete/cancel visibility updates. If a
  future ROM update adds another path that re-shows those views, that path
  will need a matching hook.

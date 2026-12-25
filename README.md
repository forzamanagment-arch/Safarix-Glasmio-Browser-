# Safarix

An Android browser experiment inspired by the iOS 27 Safari interface, built with Kotlin, Jetpack Compose, Android WebView, and Glasmio.

## First version

- Android WebView with JavaScript and DOM storage
- Address/search field (Google search fallback)
- Back, forward, reload, and home controls
- Glasmio theme and backdrop host
- GitHub Actions debug APK workflow

Requires Android 12 (API 31) or newer. The first build is a foundation; tab management, bookmarks, history, private browsing, and downloads are planned next.

## Build

Run `gradle :app:assembleDebug` with JDK 21 and Android SDK 37. The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

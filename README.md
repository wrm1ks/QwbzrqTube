# QwbzrqTube

Android network diagnostic prototype for checking basic DNS and HTTPS reachability of YouTube-related hosts.

## Requirements

- Android 11 (API 30) or newer
- JDK 17
- Gradle 8.7
- Android SDK 35

## Build

GitHub Actions builds a debug APK on every push to `main` and on manual workflow dispatch.

The app currently checks DNS resolution and HTTPS response for:
- `www.youtube.com`
- `googlevideo.com`
- `i.ytimg.com`

This is a diagnostic tool only. It does not change network settings, provide a VPN/proxy, guarantee YouTube playback, or remove advertisements.

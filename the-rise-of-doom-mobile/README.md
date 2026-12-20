# The Rise of Doom — Android Fan Experience

A portrait-only, offline-first Android experience inspired by the visual language of a cinematic multiverse event. It is an **unofficial fan-made concept**, not an official Marvel or Disney product.

## Included
- A native Android shell (Java + Android WebView) with immersive full-screen mode.
- Procedural real-time 3D rendering with WebGL 1.0. No external model, image, CDN, or runtime network request is required.
- Six vertically choreographed chapters: The Awakening, Behind the Mask, Multiverse Collapse, Worlds Collide, Kingdom of Doom, and Doomsday.
- Touch-first navigation, chapter rail, mobile typography, reduced-motion support, optional synthesized ambience (off by default), and WebGL fallback.
- A cast overview based on official Disney information, with a direct link to the official movie page.

## Build the APK
Requirements: JDK 17, Android SDK Platform 35, Build Tools 35.0.0, and Gradle 8.9.

```bash
cd android
gradle assembleDebug
```

APK output:
`android/app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions builds the APK on pushes to the `the-rise-of-doom-android` branch and uploads it as an artifact. It also updates the prerelease `doomsday-mobile-latest` with the APK when release permissions are available.

## Technical notes
- Package: `com.aivizheh.riseofdoom.debug` for the debug APK.
- Minimum Android version: Android 8.0 (API 26).
- Orientation: portrait.
- No permissions, account, analytics, tracking, or network access are required.
- The 3D visuals are original procedural geometry and shaders created for this fan concept; they are not movie footage or official character models.

## Rights and attribution
Marvel, Avengers, Doctor Doom, and related names and marks belong to their respective owners. This project is not affiliated with or endorsed by Marvel Studios, Disney, or any of their partners.

Official sources:
- https://movies.disney.com/avengers-doomsday
- https://www.disneyplus.com/explore/articles/avengers-doomsday

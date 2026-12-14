# AB Phone

Native Android Studio starter project for a standalone dialer with a dark/light glass-inspired Jetpack Compose interface.

## Build
1. Open the project in Android Studio.
2. Install Android SDK Platform 35 and JDK 17.
3. Sync Gradle and build the `app` configuration.
4. Install on a real Android phone for telephony testing.
5. Request the Android Default phone app role in the app.

## Current starter features
- Compose dial pad and number entry
- Dark/light theme toggle
- Contacts list and search
- Recent call list
- `ACTION_DIAL` / `tel:` intent handling
- Default dialer role request
- Telecom `placeCall` integration
- Basic `InCallService` and call activity

## Important
This is an initial scaffold, not a production-ready replacement for Google Phone. Incoming-call handling, call-state lifecycle, audio routing, DTMF, hold/conference, SIM selection, emergency-call safeguards, accessibility, and device-by-device testing still need work. Keep the existing dialer available during development. Do not rely on this starter for emergency calling.

The glass surfaces use translucent layered Compose panels and gradients; they do not yet provide physically accurate optical refraction.
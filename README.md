# Telugu English Live Translator — Android prototype

## What this version does
- Android app screen for Telugu-to-English workflow.
- Requests microphone permission.
- Uses the Android speech-recognition service with Telugu (`te-IN`) and partial results.
- Re-starts listening after a completed recognition segment while the user leaves listening enabled.

## Important limitations
This is **not yet the finished translator**. The current prototype displays recognized Telugu speech but does not translate it into English. Android's speech-recognition service may use an online provider; this build does not guarantee offline speech recognition. Offline Telugu ASR, offline Telugu-to-English translation, and a professional English grammar/style refinement stage still need to be integrated and tested on the target Realme 2 Pro. Do not rely on this prototype for private or sensitive conversations.

## Build APK in GitHub Actions
1. Put the contents of this folder in the root of a GitHub repository (the `app` folder must be at the repository root).
2. Push to `main` or `master`, or open **Actions → Build Android APK → Run workflow**.
3. When the workflow succeeds, open its run and download the artifact named `Telugu-English-Live-Translator-debug-apk`.
4. Extract `app-debug.apk` and install it on your Android phone. You may need to allow installation from that file manager.

The workflow builds a debug APK using Java 17, Android SDK 35, and Gradle 8.9.

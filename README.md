# Dynamic Island (no root)
Based on sampple-korea/dynamicisland (MIT, see LICENSE). LSPosed is replaced by an accessibility service.

## Get the APK
1. Create a GitHub repository and upload everything in this folder, including `.github`.
2. Open the Actions tab, run "Build APK", then download `island-apk`.
Or open the folder in Android Studio and press Run.

## First run
Open the app, turn on the island under Accessibility, then allow music access.
If Android blocks the toggle for a sideloaded app: App info > menu > Allow restricted settings.

## Notes
- Not yet compiled or tested.
- Notification cards, call cards and System UI changes from LSPosed do not work. The old hook files remain unused.
- Lyrics come from lrclib.net; word timing is estimated from line timing.
- The old unit tests were not updated.

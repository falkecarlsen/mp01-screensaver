# MP01 Screensaver (notification count)

A Dream (Android screensaver) that draws the number of active notifications, black on white, when the phone goes to sleep.
The e-ink panel keeps the frame while the phone sleeps. Background and design: [`docs/09-screensaver.md`](../../docs/09-screensaver.md).

- **Counted:** notifications you can dismiss, without group summaries. Ongoing ones (media, USB debugging, charging) don't count.
- **v1 is a snapshot:** the number is right when the phone goes to sleep and doesn't change while it sleeps.

## Build and install
```sh
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew assembleRelease   # Android SDK platform 37, build-tools 37.0.0
P=io.github.falkecarlsen.mp01screensaver
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd notification allow_listener $P/$P.CountListener          # notification access
adb shell settings put secure screensaver_components $P/$P.CountDream  # select it (screensaver_enabled must be 1)
```
Undo: `adb shell settings delete secure screensaver_components` (back to Minimal's default) and `adb uninstall $P`.

## Check
`cmd dreams` needs root, so test through the power key: `adb shell 'input keyevent KEYCODE_WAKEUP; sleep 2; input keyevent KEYCODE_POWER'`,
then `adb logcat -d -s CountDream` shows `count=N`. Posting a notification (`adb shell cmd notification post t1 test`) must raise N by one.

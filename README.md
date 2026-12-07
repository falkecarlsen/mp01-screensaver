# MP01 Notification Screen

A Dream (Android screensaver) that draws the number of active notifications, black on white, when the phone goes to sleep.
The e-ink panel keeps the frame while the phone sleeps. Background and design: [`docs/09-screensaver.md`](../../docs/09-screensaver.md).

- **Counted:** notifications you can dismiss, without group summaries. Ongoing ones (media, USB debugging, charging) don't count.
- **Live while asleep:** when the count changes and then stays the same for the *wait before updating* time (default 5 s, the shortest), the app wakes the screen, draws the number in an
  accessibility overlay (above the status bar and lock screen), locks 1.5 s later (accessibility *lock screen*) and removes the overlay
  1 s after the screen is off. Silent only with Minimal's light turned off.
- **Notifications that sound or vibrate** already wake the screen (Minimal's `notification_wake_screen_enabled`). After the lock screen's
  10 s timeout our Dream draws the number and locks the phone the same way.

## Setting
Open **MP01 Notification Screen** from the launcher: *Wait before updating* is a preset (5 s to 15 min) or any whole number of seconds, 5 to 86 400 (Android delays app alarms to at least 5 s). A longer wait means fewer updates,
so less battery and fewer flashes when the light is on. *No notifications* draws 0, ✓ or nothing. *Font* is one of the nine font families on the phone (Roboto by default),
with a *Weight* slider from 100 to 900 (700 by default, *Reset* returns to it); a preview shows the choice.
The settings are four tabs, each meant to fit one screen (no scrolling on e-ink); the app reopens on the last tab used:
- *Show*: what 0 looks like; small text at the bottom: time of the last update (on), which apps (off, readable by anyone holding the phone).
- *Font*: preview, weight with *Reset*, font family.
- *Count*: untick apps that shouldn't count; *Only notifications that make a sound or vibrate* (off).
- *Wait*: wait before updating; *No updates while asleep during Do Not Disturb* (on; pressing power still updates).

Test the counting rule: `JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew testDebugUnitTest`.
The wait is an exact alarm (`USE_EXACT_ALARM`), so the CPU sleeps in between.

## Build and install
```sh
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew assembleRelease   # Android SDK platform 37, build-tools 37.0.0
P=io.github.falkecarlsen.mp01screensaver
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd notification allow_listener $P/$P.CountListener          # notification access
adb shell settings put secure screensaver_components $P/$P.CountDream  # select it (screensaver_enabled must be 1)
# Accessibility service that locks after a redraw. Append, keeping the launcher's service:
adb shell 'settings put secure enabled_accessibility_services "$(settings get secure enabled_accessibility_services):'$P/$P.CountLock'"'
```
Undo: `adb shell settings delete secure screensaver_components` (back to Minimal's default) and `adb uninstall $P`
(this also drops the accessibility service).

## Check
`cmd dreams` needs root, so test through the power key: `adb shell 'input keyevent KEYCODE_WAKEUP; sleep 2; input keyevent KEYCODE_POWER'`,
then `adb logcat -d -s CountView` shows `count=N`. Posting a notification (`adb shell cmd notification post t1 test`) must raise N by one.
Live path: with the phone asleep, snooze a shell notification (`cmd notification snooze --for 600000 '<key>'`, key from `dumpsys notification`);
about 10 s later `CountListener: settled … asleep=true` and a `RedrawActivity` wake → `Going to sleep due to accessibility` follow.

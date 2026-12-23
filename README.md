# MP01 Screensaver

A screensaver for the **Minimal Phone (MP01)** e-ink phone that shows **how many notifications you have**, in large digits, while the phone sleeps.
The e-ink panel keeps its last frame with the display off, so the number stays visible at no cost, and the app quietly redraws it when the count changes.

Not affiliated with Minimal Company. Tested on the MP01 with its stock Android 14.

## What it does
- **When you press power:** draws the current count (a Dream, Android's screensaver), then the phone sleeps as usual.
- **While the phone sleeps:** when the count (or the small text at the bottom, if shown) changes and then stays the same for a while (*Wait before updating*, 5 s by default), it wakes the
  screen for about 1.5 s, draws the new number and locks again. The lock screen stays locked the whole time.
- **What counts:** notifications you can dismiss. Ongoing ones (music, charging, USB) and group summaries don't, nor do ones Do Not Disturb hides from the notification shade (unless you choose to count them). You can leave out apps,
  or count only notifications that make a sound or vibrate.

## Home screen widget
*Notification count* shows the same number and small line on your home screen, in the same font, updated when the count changes (never on a timer).
Tapping it opens the notifications; turn that off under **Show** if you'd rather it did nothing. Any launcher that hosts widgets can show it.

## Settings
Open **MP01 Screensaver** from the launcher. Four tabs, each fitting one screen:
- **Show:** what 0 looks like (0, ✓ or nothing); small text at the bottom with the time of the newest notification (on) and which apps, newest first (off: anyone holding the phone could read it). Both are left out at 0. Whether tapping the home screen widget opens the notifications (on).
- **Font:** any of the phone's font families, a weight from 100 to 900, and a preview.
- **Count:** untick apps that shouldn't count; *Only notifications that make a sound or vibrate*; *Also notifications that Do Not Disturb hides* (off).
- **Wait:** *Wait before updating*, immediately or 5 s to 24 h (Android delays app alarms to at least 5 s, so there is nothing in between); *While asleep during Do Not Disturb, update only when the number drops* (on; it catches up when DND ends).

## Good to know
- **Front light:** with the MP01's light switched on, each redraw while asleep flashes it briefly. With the light off, redraws are invisible.
  The app can't switch the light or see whether it is on.
- **Notifications wake screen:** the MP01 setting *Notifications → Notifications wake screen* turns the screen on for sounding notifications by itself.
  Turn it off so that only this app updates the screen (incoming calls still wake it).
- **Battery:** the waiting is an exact alarm, so the CPU sleeps in between. A redraw keeps the screen on for about 1.5 s and doesn't take the phone out of
  doze, because the phone stays locked.

## Permissions and privacy
- **Notification access:** to count notifications. Nothing leaves the phone: the app has no internet permission. It stores only its own settings.
- **Accessibility service** (*MP01 Screensaver: draw and lock*): to draw the number above the lock screen and to lock the phone again after a redraw.
  It reads no screen content and receives no events.
- **Exact alarms** (`USE_EXACT_ALARM`) and **wake lock**: for the wait and for removing the drawing after the screen is off.

## Install
There is no prebuilt release yet. Build it (below), then:
```sh
P=io.github.falkecarlsen.mp01screensaver
adb install -r app/build/outputs/apk/release/app-release.apk
```
Then on the phone, or with the matching adb command:
1. **Notification access** for MP01 Screensaver: `adb shell cmd notification allow_listener $P/$P.CountListener`
2. **Screen saver** → MP01 Screensaver (and screen saver on): `adb shell settings put secure screensaver_components $P/$P.CountDream`
3. **Accessibility** → MP01 Screensaver: draw and lock. Over adb, append it to the services already on, so that others stay enabled:
   `adb shell 'settings put secure enabled_accessibility_services "$(settings get secure enabled_accessibility_services):'$P/$P.CountLock'"'`

Uninstall: `adb uninstall $P`, then pick another screen saver (or `adb shell settings delete secure screensaver_components` for the MP01 default).

## Build
Needs a JDK 17 or newer (21 tested) and the Android SDK with platform 37 and build-tools 37.0.0.
With Nix, `nix-shell` provides both (`shell.nix`, the same as in [mp01-ime](https://github.com/falkecarlsen/mp01-ime)).
```sh
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest      # unit tests for the counting rule
```
The release build is signed with your local debug key.

## How it works
- `CountListener`: a NotificationListenerService that counts (`CountRule.kt`) and, on each change, moves an exact alarm to *now + wait*.
  When the alarm fires and the phone is asleep with a different number on the panel, it starts `RedrawActivity`.
- `RedrawActivity`: turns the screen on over the lock screen (`setTurnScreenOn`, `setShowWhenLocked`).
- `CountLock`: the accessibility service. It draws the number in an accessibility overlay, which sits above the status bar and the lock screen
  (Android re-shows the lock screen while going to sleep, and without the overlay its status bar lands on the panel). It locks the phone 1.5 s later,
  giving the e-ink refresh time to finish, and removes the overlay once the screen is off.
- `CountDream`: the screensaver for the power key. The MP01 firmware starts the chosen Dream on the power key and sleeps 2 s later.
  On a screen timeout the Dream locks the phone itself.

## Licence
GNU GPL v3, see [`LICENSE`](LICENSE).

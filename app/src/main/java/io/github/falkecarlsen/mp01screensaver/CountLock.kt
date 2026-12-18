package io.github.falkecarlsen.mp01screensaver

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.view.accessibility.AccessibilityEvent

/**
 * Locks the phone after a redraw, and draws the redraw itself in an overlay: that sits above the status bar and the
 * lock screen, which Android re-shows while going to sleep and which would otherwise land on the panel's last frame.
 * Reads no screen content and receives no events.
 */
class CountLock : AccessibilityService() {
	private val handler = Handler(Looper.getMainLooper())
	private var overlay: View? = null
	private val removeOverlay = Runnable {
		overlay?.let { getSystemService(WindowManager::class.java).removeView(it) }
		overlay = null
		wakeLock.release()
	}
	// With wait 0, a change while the screen was on (Dream, redraw) was skipped as not asleep: check again now it's off.
	// A longer wait needs no check: that change set an alarm, which fires after the screen is off.
	private val afterSleep = Runnable {
		if (SettingsActivity.waitMs(this) == 0L) CountListener.settle(this)
		removeOverlay.run()
	}
	private val screenOff = object : BroadcastReceiver() {
		override fun onReceive(context: Context, intent: Intent) {
			if (SettingsActivity.waitMs(context) == 0L) afterSleepLater()
		}
	}
	private val wakeLock by lazy {
		getSystemService(PowerManager::class.java)
			.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mp01screensaver:overlay")
			.apply { setReferenceCounted(false) }
	}

	override fun onCreate() {
		super.onCreate()
		registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
	}

	override fun onServiceConnected() {
		instance = this
	}

	override fun onDestroy() {
		unregisterReceiver(screenOff)
		handler.removeCallbacks(afterSleep)
		removeOverlay.run()
		instance = null
		super.onDestroy()
	}

	override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

	override fun onInterrupt() {}

	private fun show() {
		handler.removeCallbacks(afterSleep)
		removeOverlay.run()
		val params = LayoutParams(
			LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
			LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN,
			PixelFormat.OPAQUE,
		).apply {
			layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
			fitInsetsTypes = 0
		}
		overlay = countView(this).also { getSystemService(WindowManager::class.java).addView(it, params) }
	}

	/**
	 * After a redraw's screen-off and its activity's stop, whichever is later, so a redraw's activity is gone before the
	 * check starts a new one. The panel must be off before the overlay goes; hold the CPU so this isn't postponed to the next wake.
	 */
	private fun afterSleepLater() {
		wakeLock.acquire(OVERLAY_KEEP_MS + 1000)
		handler.removeCallbacks(afterSleep)
		handler.postDelayed(afterSleep, OVERLAY_KEEP_MS)
	}

	companion object {
		const val OVERLAY_KEEP_MS = 1000L

		@Volatile
		private var instance: CountLock? = null

		fun lock(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false

		/** False if the service isn't running. */
		fun showOverlay(): Boolean = instance?.show() != null

		fun hideOverlayLater() {
			instance?.afterSleepLater()
		}
	}
}

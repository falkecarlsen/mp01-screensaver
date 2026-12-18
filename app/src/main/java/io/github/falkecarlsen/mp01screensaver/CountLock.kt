package io.github.falkecarlsen.mp01screensaver

import android.accessibilityservice.AccessibilityService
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
	// A change that landed while the screen was on for a redraw was skipped (not asleep): check again now it's off.
	private val afterRedraw = Runnable {
		CountListener.settle(this)
		removeOverlay.run()
	}
	private val wakeLock by lazy {
		getSystemService(PowerManager::class.java)
			.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mp01screensaver:overlay")
			.apply { setReferenceCounted(false) }
	}

	override fun onServiceConnected() {
		instance = this
	}

	override fun onDestroy() {
		handler.removeCallbacks(afterRedraw)
		removeOverlay.run()
		instance = null
		super.onDestroy()
	}

	override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

	override fun onInterrupt() {}

	private fun show() {
		handler.removeCallbacks(afterRedraw)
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

	private fun hideLater() {
		// The panel must be off before the overlay goes; hold the CPU so the removal isn't postponed to the next wake.
		wakeLock.acquire(OVERLAY_KEEP_MS + 1000)
		handler.postDelayed(afterRedraw, OVERLAY_KEEP_MS)
	}

	companion object {
		const val OVERLAY_KEEP_MS = 1000L

		@Volatile
		private var instance: CountLock? = null

		fun lock(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false

		/** False if the service isn't running. */
		fun showOverlay(): Boolean = instance?.show() != null

		fun hideOverlayLater() {
			instance?.hideLater()
		}
	}
}

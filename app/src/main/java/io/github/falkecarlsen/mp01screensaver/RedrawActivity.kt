package io.github.falkecarlsen.mp01screensaver

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.WindowInsets

/** Turns the screen on over the lock screen; the count is drawn in CountLock's overlay, then the phone is locked again. */
class RedrawActivity : Activity() {
	private val lock = Runnable {
		if (!CountLock.lock()) Log.w(TAG, "lock failed: accessibility service not enabled; screen timeout will end this")
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setShowWhenLocked(true)
		setTurnScreenOn(true)
		if (!CountLock.showOverlay()) {
			// No accessibility service: draw here (the status bar may then end up on the panel).
			setContentView(countView(this))
			window.insetsController?.hide(WindowInsets.Type.systemBars())
		}
	}

	override fun onResume() {
		super.onResume()
		window.decorView.postDelayed(lock, REFRESH_MS)
	}

	override fun onPause() {
		window.decorView.removeCallbacks(lock)
		super.onPause()
	}

	override fun onStop() {
		super.onStop()
		// Screen is off by now, so removing windows doesn't change the panel.
		CountLock.hideOverlayLater()
		finish()
	}

	companion object {
		const val TAG = "RedrawActivity"
		/** Time for the e-ink panel to show the frame before sleep. */
		const val REFRESH_MS = 1000L
	}
}

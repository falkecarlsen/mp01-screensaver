package io.github.falkecarlsen.mp01screensaver

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.WindowInsets

/** Turns the screen on over the lock screen, draws the count, and locks again once the e-ink panel has refreshed. */
class RedrawActivity : Activity() {
	private val lock = Runnable {
		if (!CountLock.lock()) Log.w(TAG, "lock failed: accessibility service not enabled; screen timeout will end this")
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setShowWhenLocked(true)
		setTurnScreenOn(true)
		setContentView(countView(this))
		window.insetsController?.hide(WindowInsets.Type.systemBars())
	}

	override fun onResume() {
		super.onResume()
		// Same margin as Minimal's own Dream, which sleeps 1.5 s after drawing.
		window.decorView.postDelayed(lock, 1500)
	}

	override fun onPause() {
		window.decorView.removeCallbacks(lock)
		super.onPause()
	}

	override fun onStop() {
		super.onStop()
		// Screen is off by now, so removing the window doesn't change the panel.
		finish()
	}

	companion object {
		const val TAG = "RedrawActivity"
	}
}

package io.github.falkecarlsen.mp01screensaver

import android.graphics.Color
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.util.Log
import android.view.Gravity
import android.widget.TextView

/**
 * Draws the notification count once, black on white; the e-ink panel keeps the frame after sleep.
 * Power key: Minimal's framework sleeps the phone 2 s after starting the Dream.
 * Screen timeout: nothing sleeps the phone for us, so finish() and the power manager sleeps it.
 */
class CountDream : DreamService() {
	private val handler = Handler(Looper.getMainLooper())
	private val finishLater = Runnable { finish() }

	override fun onAttachedToWindow() {
		super.onAttachedToWindow()
		isInteractive = false
		isFullscreen = true
		val n = CountListener.count()
		Log.i(TAG, "count=$n")
		setContentView(TextView(this).apply {
			text = n?.toString() ?: "?"
			textSize = 200f
			typeface = Typeface.DEFAULT_BOLD
			gravity = Gravity.CENTER
			setTextColor(Color.BLACK)
			setBackgroundColor(Color.WHITE)
		})
	}

	override fun onDreamingStarted() {
		super.onDreamingStarted()
		// Later than the power key's 2 s sleep, so it only fires on the timeout path.
		handler.postDelayed(finishLater, 3000)
	}

	override fun onDreamingStopped() {
		handler.removeCallbacks(finishLater)
		super.onDreamingStopped()
	}

	companion object {
		const val TAG = "CountDream"
	}
}

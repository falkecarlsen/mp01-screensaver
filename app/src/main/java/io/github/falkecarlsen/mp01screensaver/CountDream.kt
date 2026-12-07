package io.github.falkecarlsen.mp01screensaver

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.util.Log
import android.view.Gravity
import android.widget.TextView

/** The count (0 drawn as chosen: 0, ✓ or nothing), large, in the chosen font, black on white. Also records it as what the panel shows. */
fun countView(context: Context): TextView {
	val n = CountListener.count()
	CountListener.shown = n
	Log.i("CountView", "count=$n")
	return TextView(context).apply {
		text = if (n == 0) SettingsActivity.zeroText(context) else n?.toString() ?: "?"
		textSize = 200f
		typeface = SettingsActivity.typeface(context)
		gravity = Gravity.CENTER
		setTextColor(Color.BLACK)
		setBackgroundColor(Color.WHITE)
	}
}

/**
 * Draws the notification count once; the e-ink panel keeps the frame after sleep.
 * Power key: Minimal's framework sleeps the phone 2 s after starting the Dream.
 * Screen timeout: nothing sleeps the phone for us. finish() isn't enough (a held wake lock wakes the phone again),
 * so lock through the accessibility service, which forces sleep and keeps the frame.
 */
class CountDream : DreamService() {
	private val handler = Handler(Looper.getMainLooper())
	private val sleepLater = Runnable { if (!CountLock.lock()) finish() }

	override fun onAttachedToWindow() {
		super.onAttachedToWindow()
		isInteractive = false
		isFullscreen = true
		setContentView(countView(this))
	}

	override fun onDreamingStarted() {
		super.onDreamingStarted()
		// Same margin as Minimal's own Dream, which sleeps 1.5 s after drawing.
		handler.postDelayed(sleepLater, 1500)
	}

	override fun onDreamingStopped() {
		handler.removeCallbacks(sleepLater)
		super.onDreamingStopped()
	}
}

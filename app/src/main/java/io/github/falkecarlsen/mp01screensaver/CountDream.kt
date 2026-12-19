package io.github.falkecarlsen.mp01screensaver

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.TextView

/**
 * The count, large, in the chosen font, black on white (0 drawn as chosen: 0, ✓ or nothing), with an optional small line
 * at the bottom: the apps (newest first) and the time of the newest notification. Also records the count as what the panel shows.
 */
fun countView(context: Context): View {
	val f = CountListener.frame(context)
	CountListener.shown = f
	val n = f.n
	Log.i("CountView", "count=$n")
	val font = SettingsActivity.typeface(context)
	return FrameLayout(context).apply {
		setBackgroundColor(Color.WHITE)
		addView(TextView(context).apply {
			text = countText(context, n)
			textSize = 200f
			typeface = font
			gravity = Gravity.CENTER
			setTextColor(Color.BLACK)
		}, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
		if (f.small.isNotEmpty()) addView(TextView(context).apply {
			text = f.small
			textSize = 22f
			typeface = font
			gravity = Gravity.CENTER
			setTextColor(Color.BLACK)
			setPadding(24, 0, 24, 32)
		}, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
	}
}

/** The count as drawn: 0 as chosen (0, ✓ or nothing), "?" without notification access. */
fun countText(context: Context, n: Int?) = if (n == 0) SettingsActivity.zeroText(context) else n?.toString() ?: "?"

/** The app's name, or its package name if it can't be looked up. */
fun appLabel(context: Context, pkg: String): String = runCatching {
	context.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() }
}.getOrDefault(pkg)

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

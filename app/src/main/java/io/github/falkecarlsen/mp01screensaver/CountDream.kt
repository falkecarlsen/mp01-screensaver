package io.github.falkecarlsen.mp01screensaver

import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.text.format.DateFormat
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.TextView
import java.util.Date

/**
 * The count, large, in the chosen font, black on white (0 drawn as chosen: 0, ✓ or nothing), with an optional small line
 * at the bottom: the apps (newest first) and the time of the newest notification. Also records the count as what the panel shows.
 */
fun countView(context: Context): View {
	val counted = CountListener.counted(context)
	val n = counted?.size
	CountListener.shown = n
	Log.i("CountView", "count=$n")
	val font = SettingsActivity.typeface(context)
	val small = buildList {
		if (SettingsActivity.showApps(context) && !counted.isNullOrEmpty()) {
			add(appsByRecency(counted).entries.joinToString(" · ") { "${appLabel(context, it.key)} ${it.value}" })
		}
		if (SettingsActivity.showTime(context) && !counted.isNullOrEmpty()) {
			add("Newest ${DateFormat.getTimeFormat(context).format(Date(counted.maxOf { it.time }))}")
		}
	}.joinToString("\n")
	return FrameLayout(context).apply {
		setBackgroundColor(Color.WHITE)
		addView(TextView(context).apply {
			text = if (n == 0) SettingsActivity.zeroText(context) else n?.toString() ?: "?"
			textSize = 200f
			typeface = font
			gravity = Gravity.CENTER
			setTextColor(Color.BLACK)
		}, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
		if (small.isNotEmpty()) addView(TextView(context).apply {
			text = small
			textSize = 22f
			typeface = font
			gravity = Gravity.CENTER
			setTextColor(Color.BLACK)
			setPadding(24, 0, 24, 32)
		}, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
	}
}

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

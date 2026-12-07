package io.github.falkecarlsen.mp01screensaver

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.TypedValue
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView

/** The app's one setting: how long the count must stay unchanged before the sleeping screen is updated. */
class SettingsActivity : Activity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val pad = dp(16)
		val current = waitSeconds(this)
		val choices = RadioGroup(this).apply {
			for (s in CHOICES) addView(RadioButton(context).apply {
				id = s
				text = label(s)
				setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
				setPadding(pad / 2, pad / 2, 0, pad / 2)
				isChecked = s == current
			})
			setOnCheckedChangeListener { _, s -> prefs(context).edit().putInt(KEY, s).apply() }
		}
		setContentView(ScrollView(this).apply {
			addView(LinearLayout(context).apply {
				orientation = LinearLayout.VERTICAL
				setPadding(pad, pad, pad, pad)
				addView(TextView(context).apply {
					text = "Wait before updating"
					setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
				})
				addView(TextView(context).apply {
					text = "While the phone sleeps, the number is updated once the notification count has stayed the same this long. " +
						"A longer wait means fewer updates: less battery, and fewer flashes when the light is on."
					setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
					setPadding(0, pad / 2, 0, pad)
				})
				addView(choices)
			})
		})
	}

	private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

	companion object {
		private const val KEY = "wait_seconds"
		private const val DEFAULT = 10
		/** Seconds; also used as the radio buttons' ids. */
		private val CHOICES = intArrayOf(5, 10, 30, 60, 120, 300, 900)

		private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

		private fun label(s: Int) = if (s < 60) "$s seconds" else if (s == 60) "1 minute" else "${s / 60} minutes"

		fun waitSeconds(context: Context) = prefs(context).getInt(KEY, DEFAULT)

		fun waitMs(context: Context) = waitSeconds(context) * 1000L
	}
}

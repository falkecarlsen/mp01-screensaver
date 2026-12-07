package io.github.falkecarlsen.mp01screensaver

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.widget.CheckBox
import android.widget.EditText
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
		}
		val seconds = EditText(this).apply {
			inputType = InputType.TYPE_CLASS_NUMBER
			setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
			setText(current.toString())
			hint = "$MIN–$MAX"
		}
		// Presets fill the field; the field saves. check() with the already-checked id doesn't call back, so no loop.
		choices.setOnCheckedChangeListener { _, s ->
			if (s != -1 && seconds.text.toString() != s.toString()) seconds.setText(s.toString())
		}
		seconds.addTextChangedListener(object : TextWatcher {
			override fun afterTextChanged(e: Editable) {
				val s = e.toString().toIntOrNull()
				if (s == null || s !in MIN..MAX) {
					seconds.error = "Whole seconds, $MIN–$MAX"
					return
				}
				prefs(this@SettingsActivity).edit().putInt(KEY, s).apply()
				choices.check(if (s in CHOICES) s else -1)
			}

			override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
			override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
		})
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
				addView(TextView(context).apply {
					text = "Or any number of seconds:"
					setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
					setPadding(0, pad, 0, 0)
				})
				addView(seconds)
				addView(CheckBox(context).apply {
					text = "Show ✓ instead of 0"
					setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
					setPadding(pad / 2, pad / 2, 0, pad / 2)
					isChecked = tickForZero(context)
					setOnCheckedChangeListener { _, on -> prefs(context).edit().putBoolean(KEY_TICK, on).apply() }
				}, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = pad })
			})
		})
	}

	private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

	companion object {
		private const val KEY = "wait_seconds"
		private const val KEY_TICK = "tick_for_zero"
		private const val DEFAULT = 10
		/** Android delays app alarms to at least 5 s ahead (`min_futurity`), so less would be a lie. */
		private const val MIN = 5
		private const val MAX = 86_400
		/** Seconds; also used as the radio buttons' ids. */
		private val CHOICES = intArrayOf(5, 10, 30, 60, 120, 300, 900)

		private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

		private fun label(s: Int) = if (s < 60) "$s seconds" else if (s == 60) "1 minute" else "${s / 60} minutes"

		fun waitSeconds(context: Context) = prefs(context).getInt(KEY, DEFAULT).coerceIn(MIN, MAX)

		fun tickForZero(context: Context) = prefs(context).getBoolean(KEY_TICK, false)

		fun waitMs(context: Context) = waitSeconds(context) * 1000L
	}
}

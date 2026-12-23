package io.github.falkecarlsen.mp01screensaver

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

/** Settings: what the sleeping screen shows, in which font, what counts, and how long to wait before updating. */
class SettingsActivity : Activity() {
	private val pad by lazy { (16 * resources.displayMetrics.density).toInt() }

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val p = prefs(this)
		val preview = TextView(this).apply {
			setTextSize(TypedValue.COMPLEX_UNIT_SP, 48f)
			setTextColor(Color.BLACK)
			setPadding(0, pad / 2, 0, pad / 2)
		}
		val fontButtons = mutableListOf<RadioButton>()
		fun refresh() {
			val tf = typeface(this)
			preview.typeface = tf
			preview.text = "0123456789 ✓"
			fontButtons.forEachIndexed { i, b -> b.typeface = typeface(FONTS[i].first, weight(this)) }
		}

		// Wait before updating: presets fill the field; the field saves. check() with the checked id doesn't call back, so no loop.
		val current = waitSeconds(this)
		val waitChoices = radioGroup(WAIT_CHOICES.map(::waitLabel), WAIT_CHOICES.indexOf(current))
		val seconds = EditText(this).apply {
			inputType = InputType.TYPE_CLASS_NUMBER
			setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
			setText(current.toString())
			hint = "0 or 5–86400"
		}
		waitChoices.setOnCheckedChangeListener { _, id ->
			val s = WAIT_CHOICES.getOrNull(id)
			if (s != null && seconds.text.toString() != s.toString()) seconds.setText(s.toString())
		}
		seconds.addTextChangedListener(object : TextWatcher {
			override fun afterTextChanged(e: Editable) {
				val s = e.toString().toIntOrNull()
				if (s == null || !validWait(s)) {
					seconds.error = "Whole seconds: 0, or 5–86400"
					return
				}
				p.edit().putInt(KEY_WAIT, s).apply()
				waitChoices.check(WAIT_CHOICES.indexOf(s))
			}

			override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
			override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
		})

		val zeroChoices = radioGroup(ZERO.map { it.second }, ZERO.indexOfFirst { it.first == zero(this) }).apply {
			setOnCheckedChangeListener { _, i -> p.edit().putString(KEY_ZERO, ZERO[i].first).apply() }
		}

		val fontChoices = radioGroup(FONTS.map { it.second }, FONTS.indexOfFirst { it.first == fontFamily(this) }, pad / 4).apply {
			for (i in 0 until childCount) fontButtons += getChildAt(i) as RadioButton
			setOnCheckedChangeListener { _, i -> p.edit().putString(KEY_FONT, FONTS[i].first).apply(); refresh() }
		}

		val weightLabel = label("")
		fun showWeight() { weightLabel.text = "Weight ${weight(this)}" }
		val weightBar = SeekBar(this).apply {
			max = 8 // 100..900 in steps of 100
			progress = weight(this@SettingsActivity) / 100 - 1
			setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
				override fun onProgressChanged(bar: SeekBar, v: Int, fromUser: Boolean) {
					p.edit().putInt(KEY_WEIGHT, (v + 1) * 100).apply()
					showWeight()
					refresh()
				}

				override fun onStartTrackingTouch(bar: SeekBar) {}
				override fun onStopTrackingTouch(bar: SeekBar) {}
			})
		}
		showWeight()
		refresh()

		val weightRow = LinearLayout(this).apply {
			orientation = LinearLayout.HORIZONTAL
			gravity = Gravity.CENTER_VERTICAL
			addView(weightLabel)
			addView(weightBar, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
			addView(Button(context).apply {
				text = "Reset"
				setOnClickListener { weightBar.progress = DEFAULT_WEIGHT / 100 - 1 }
			})
		}
		val secondsRow = LinearLayout(this).apply {
			orientation = LinearLayout.HORIZONTAL
			gravity = Gravity.CENTER_VERTICAL
			addView(label("Or any number of seconds:"))
			addView(seconds, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
		}

		val apps = CountListener.appsNow()
		val countTab = section(label(if (apps == null) "Notification access is off, so no apps can be listed." else "Count notifications from:"))
		val excluded = excludedApps(this)
		((apps?.keys ?: emptySet()) + excluded).map { it to appLabel(this, it) }.sortedBy { it.second.lowercase() }.forEach { (pkg, name) ->
			countTab.addView(checkBox("$name (${apps?.get(pkg) ?: 0})", pkg !in excluded) { on ->
				val now = excludedApps(this).toMutableSet()
				if (on) now -= pkg else now += pkg
				p.edit().putStringSet(KEY_EXCLUDED, now).apply()
			})
		}
		countTab.addView(label("Apps without notifications right now aren't listed; ones you've unticked stay listed."))
		countTab.addView(checkBox("Only notifications that make a sound or vibrate", alertOnly(this)) { p.edit().putBoolean(KEY_ALERT_ONLY, it).apply() })
		countTab.addView(checkBox("Also notifications that Do Not Disturb hides (they come back when it ends)", countHidden(this)) { p.edit().putBoolean(KEY_COUNT_HIDDEN, it).apply() })

		val sections = listOf(
			"Show" to section(label("When there are no notifications, show:"), zeroChoices,
				label("At the bottom, in small text:"),
				checkBox("Time of the newest notification", showTime(this)) { p.edit().putBoolean(KEY_SHOW_TIME, it).apply() },
				checkBox("Which apps (anyone holding the phone can read them)", showApps(this)) { p.edit().putBoolean(KEY_SHOW_APPS, it).apply() },
				label("The home screen widget (Notification count) shows the same, in the same font."),
				checkBox("Tapping the widget opens the notifications", widgetTapOpens(this)) { p.edit().putBoolean(KEY_WIDGET_TAP, it).apply() }),
			"Font" to section(preview, weightRow,
				label("Fonts on the phone. Ones without the chosen weight get the nearest, thickened or thinned by Android."), fontChoices),
			"Count" to countTab,
			"Wait" to section(
				label("While the phone sleeps, the number is updated once the notification count has stayed the same this long. " +
					"A longer wait means fewer updates: less battery, and fewer flashes when the light is on. 0 updates at once, as the notification vibrates."),
				waitChoices, secondsRow,
				checkBox("While asleep during Do Not Disturb, update only when the number drops (it catches up when DND ends and when you press power)", quietInDnd(this)) {
					p.edit().putBoolean(KEY_QUIET_DND, it).apply()
				}),
		)
		val tabs = sections.map { (name, _) ->
			TextView(this).apply {
				text = name
				gravity = Gravity.CENTER
				setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
				setPadding(0, pad / 2, 0, pad / 2)
				isClickable = true
				isFocusable = true
			}
		}
		// Tabs instead of one long page: scrolling smears on e-ink. Selected tab is inverted.
		fun show(i: Int) {
			p.edit().putInt(KEY_TAB, i).apply()
			sections.forEachIndexed { j, (_, v) -> v.visibility = if (j == i) View.VISIBLE else View.GONE }
			tabs.forEachIndexed { j, t ->
				t.isSelected = j == i
				t.setTextColor(if (j == i) Color.WHITE else Color.BLACK)
				t.background = GradientDrawable().apply {
					setColor(if (j == i) Color.BLACK else Color.WHITE)
					setStroke(2, Color.BLACK)
				}
			}
		}
		tabs.forEachIndexed { i, t -> t.setOnClickListener { show(i) } }
		show(p.getInt(KEY_TAB, 0).coerceIn(sections.indices))

		setContentView(LinearLayout(this).apply {
			orientation = LinearLayout.VERTICAL
			setPadding(pad, pad / 2, pad, 0)
			addView(LinearLayout(context).apply {
				for (t in tabs) addView(t, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
			})
			addView(ScrollView(context).apply {
				addView(LinearLayout(context).apply {
					orientation = LinearLayout.VERTICAL
					setPadding(0, 0, 0, pad)
					for ((_, v) in sections) addView(v)
				})
			})
		})
	}

	// Font, zero and small-line changes show on the widget when leaving the settings.
	override fun onPause() {
		super.onPause()
		CountWidget.update(this)
	}

	private fun section(vararg views: View) = LinearLayout(this).apply {
		orientation = LinearLayout.VERTICAL
		for (v in views) addView(v)
	}

	private fun checkBox(t: String, on: Boolean, onChange: (Boolean) -> Unit) = CheckBox(this).apply {
		text = t
		setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
		setPadding(pad / 2, pad / 4, 0, pad / 4)
		isChecked = on
		setOnCheckedChangeListener { _, v -> onChange(v) }
	}

	private fun label(t: String) = TextView(this).apply {
		text = t
		setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
		setPadding(0, pad / 2, 0, pad / 2)
	}

	/** Radio buttons with ids 0 until labels.size, so the checked id is the index. */
	private fun radioGroup(labels: List<String>, checked: Int, vpad: Int = pad / 2) = RadioGroup(this).apply {
		labels.forEachIndexed { i, l ->
			addView(RadioButton(context).apply {
				id = i
				text = l
				setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
				setPadding(pad / 2, vpad, 0, vpad)
				isChecked = i == checked
			})
		}
	}

	companion object {
		private const val KEY_WAIT = "wait_seconds"
		private const val KEY_ZERO = "zero"
		private const val KEY_FONT = "font"
		private const val KEY_WEIGHT = "weight"
		private const val KEY_TAB = "tab"
		private const val KEY_SHOW_TIME = "show_time"
		private const val KEY_SHOW_APPS = "show_apps"
		private const val KEY_EXCLUDED = "excluded_apps"
		private const val KEY_ALERT_ONLY = "alert_only"
		private const val KEY_COUNT_HIDDEN = "count_hidden_by_dnd"
		private const val KEY_QUIET_DND = "quiet_in_dnd"
		private const val KEY_WIDGET_TAP = "widget_tap_opens_notifications"
		private const val DEFAULT_WAIT = 5
		private const val DEFAULT_WEIGHT = 700
		private val WAIT_CHOICES = listOf(0, 5, 10, 30, 60, 120, 300, 900)
		private val ZERO = listOf("digit" to "0", "tick" to "✓", "blank" to "Nothing (blank screen)")
		/** Font families from /system/etc/fonts.xml on the MP01. */
		private val FONTS = listOf(
			"sans-serif" to "Roboto",
			"sans-serif-condensed" to "Roboto Condensed",
			"source-sans-pro" to "Source Sans Pro",
			"serif" to "Noto Serif",
			"monospace" to "Droid Sans Mono",
			"serif-monospace" to "Cutive Mono",
			"casual" to "Coming Soon",
			"cursive" to "Dancing Script",
			"sans-serif-smallcaps" to "Carrois Gothic SC",
		)

		private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

		private fun waitLabel(s: Int) = if (s == 0) "Immediately" else if (s < 60) "$s seconds" else if (s == 60) "1 minute" else "${s / 60} minutes"

		fun waitSeconds(context: Context) = prefs(context).getInt(KEY_WAIT, DEFAULT_WAIT).takeIf(::validWait) ?: DEFAULT_WAIT

		fun waitMs(context: Context) = waitSeconds(context) * 1000L

		fun zero(context: Context): String = prefs(context).getString(KEY_ZERO, null) ?: "digit"

		/** What to draw for a count of 0. */
		fun zeroText(context: Context) = when (zero(context)) {
			"tick" -> "✓"
			"blank" -> ""
			else -> "0"
		}

		fun fontFamily(context: Context): String = prefs(context).getString(KEY_FONT, null)?.takeIf { f -> FONTS.any { it.first == f } } ?: "sans-serif"

		fun weight(context: Context) = prefs(context).getInt(KEY_WEIGHT, DEFAULT_WEIGHT).coerceIn(100, 900)

		fun showTime(context: Context) = prefs(context).getBoolean(KEY_SHOW_TIME, true)

		fun showApps(context: Context) = prefs(context).getBoolean(KEY_SHOW_APPS, false)

		/** Copy: the set SharedPreferences returns must not be changed. */
		fun excludedApps(context: Context): Set<String> = prefs(context).getStringSet(KEY_EXCLUDED, null)?.toSet() ?: emptySet()

		fun alertOnly(context: Context) = prefs(context).getBoolean(KEY_ALERT_ONLY, false)

		fun countHidden(context: Context) = prefs(context).getBoolean(KEY_COUNT_HIDDEN, false)

		fun quietInDnd(context: Context) = prefs(context).getBoolean(KEY_QUIET_DND, true)

		fun widgetTapOpens(context: Context) = prefs(context).getBoolean(KEY_WIDGET_TAP, true)

		fun typeface(family: String, weight: Int): Typeface = Typeface.create(Typeface.create(family, Typeface.NORMAL), weight, false)

		fun typeface(context: Context) = typeface(fontFamily(context), weight(context))
	}
}

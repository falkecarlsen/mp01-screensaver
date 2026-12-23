package io.github.falkecarlsen.mp01screensaver

/** One active notification, reduced to what the counting rule looks at. */
data class Item(val pkg: String, val clearable: Boolean, val summary: Boolean, val importance: Int, val time: Long = 0, val hidden: Boolean = false)

/** Android's NotificationManager.IMPORTANCE_DEFAULT: the lowest importance that makes a sound or vibrates. */
const val IMPORTANCE_ALERTING = 3

/**
 * Counts notifications the user can dismiss, without group summaries (they would count a conversation twice),
 * from apps not excluded, and if [alertOnly], only those that make a sound or vibrate.
 * Those Do Not Disturb hides from the notification shade count only if [countHidden].
 */
fun counts(i: Item, excluded: Set<String>, alertOnly: Boolean, countHidden: Boolean) =
	i.clearable && (countHidden || !i.hidden) && !i.summary && i.pkg !in excluded && (!alertOnly || i.importance >= IMPORTANCE_ALERTING)

/** Apps and their counts, the app with the newest notification first. */
fun appsByRecency(items: List<Item>) = items.sortedByDescending { it.time }.groupingBy { it.pkg }.eachCount()

/** What the panel shows: the count (null without notification access) and the small line at the bottom ("" for none). */
data class Frame(val n: Int?, val small: String)

/** The small line: the apps (newest first) and the time of the newest, each if chosen; empty at 0. */
fun smallLine(counted: List<Item>?, showApps: Boolean, showTime: Boolean, label: (String) -> String, time: (Long) -> String): String {
	if (counted.isNullOrEmpty()) return ""
	return listOfNotNull(
		if (showApps) appsByRecency(counted).entries.joinToString(" · ") { "${label(it.key)} ${it.value}" } else null,
		if (showTime) "Newest ${time(counted.maxOf { it.time })}" else null,
	).joinToString("\n")
}

/**
 * Whether a settled frame [f] is redrawn while [asleep]: only if it differs from what the panel [shown]s.
 * When [quiet] (DND), only a drop in the count: dismissing elsewhere at night should still clear the panel.
 */
fun redraws(f: Frame, shown: Frame?, asleep: Boolean, quiet: Boolean) =
	asleep && f.n != null && f != shown && (!quiet || shown?.n?.let { f.n < it } == true)

/** A wait the alarm can keep: 0 (at once) or 5 s (Android's floor for app alarms, `min_futurity`) to 24 h. */
fun validWait(s: Int) = s == 0 || s in 5..86_400

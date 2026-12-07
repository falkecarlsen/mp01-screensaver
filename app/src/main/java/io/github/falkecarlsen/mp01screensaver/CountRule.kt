package io.github.falkecarlsen.mp01screensaver

/** One active notification, reduced to what the counting rule looks at. */
data class Item(val pkg: String, val clearable: Boolean, val summary: Boolean, val importance: Int)

/** Android's NotificationManager.IMPORTANCE_DEFAULT: the lowest importance that makes a sound or vibrates. */
const val IMPORTANCE_ALERTING = 3

/**
 * Counts notifications the user can dismiss, without group summaries (they would count a conversation twice),
 * from apps not excluded, and if [alertOnly], only those that make a sound or vibrate.
 */
fun counts(i: Item, excluded: Set<String>, alertOnly: Boolean) =
	i.clearable && !i.summary && i.pkg !in excluded && (!alertOnly || i.importance >= IMPORTANCE_ALERTING)

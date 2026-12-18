package io.github.falkecarlsen.mp01screensaver

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Bound by the system while notification access is granted; the Dream reads the count through it.
 * While the phone sleeps, a count change schedules a redraw (wake → draw → lock) once the count has stayed
 * unchanged for the user's "wait before updating" time. Each change moves the alarm, so a burst gives one redraw.
 * A wait of 0 redraws at once, while the notification's vibration lands.
 */
class CountListener : NotificationListenerService() {
	override fun onListenerConnected() {
		instance = this
	}

	override fun onListenerDisconnected() {
		instance = null
	}

	override fun onNotificationPosted(sbn: StatusBarNotification?) = scheduleRedraw()

	override fun onNotificationRemoved(sbn: StatusBarNotification?) = scheduleRedraw()

	// DND ended: catch up on new notifications that quiet mode didn't draw.
	override fun onInterruptionFilterChanged(interruptionFilter: Int) {
		if (interruptionFilter == INTERRUPTION_FILTER_ALL) scheduleRedraw()
	}

	private fun scheduleRedraw() {
		val wait = SettingsActivity.waitMs(this)
		// Alarms fire no sooner than 5 s, so 0 skips them.
		if (wait == 0L) return settle(this)
		// An alarm, not a held wake lock: the CPU can sleep through a long wait. Same PendingIntent = replaces the last one.
		getSystemService(AlarmManager::class.java).setExactAndAllowWhileIdle(
			AlarmManager.ELAPSED_REALTIME_WAKEUP,
			SystemClock.elapsedRealtime() + wait,
			PendingIntent.getBroadcast(this, 0, Intent(this, Settled::class.java), PendingIntent.FLAG_IMMUTABLE),
		)
	}

	/** The alarm: the count has stayed unchanged for the whole wait. */
	class Settled : BroadcastReceiver() {
		override fun onReceive(context: Context, intent: Intent) = settle(context)
	}

	companion object {
		const val TAG = "CountListener"

		/** Redraws if the count differs from the panel and the phone sleeps (see [redraws]). */
		fun settle(context: Context) {
			val n = count(context)
			val asleep = !context.getSystemService(PowerManager::class.java).isInteractive
			val dnd = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
			Log.i(TAG, "settled: count=$n shown=$shown asleep=$asleep dnd=$dnd")
			if (redraws(n, shown, asleep, dnd && SettingsActivity.quietInDnd(context))) {
				context.startActivity(Intent(context, RedrawActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
			}
		}

		@Volatile
		private var instance: CountListener? = null

		/** The number last drawn on the panel (by the Dream or a redraw). */
		@Volatile
		var shown: Int? = null

		/** All active notifications. Null without notification access. */
		private fun items(): List<Item>? = instance?.let { l ->
			val ranking = l.currentRanking
			val r = Ranking()
			l.activeNotifications?.map {
				Item(
					it.packageName,
					it.isClearable,
					it.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
					if (ranking.getRanking(it.key, r)) r.importance else IMPORTANCE_ALERTING,
					it.postTime,
				)
			}
		}

		/** The notifications that count under the user's settings. Null without notification access. */
		fun counted(context: Context): List<Item>? {
			val excluded = SettingsActivity.excludedApps(context)
			val alertOnly = SettingsActivity.alertOnly(context)
			return items()?.filter { counts(it, excluded, alertOnly) }
		}

		fun count(context: Context): Int? = counted(context)?.size

		/** For the Count tab: apps with notifications now and how many, ignoring the app and sound filters. Null without access. */
		fun appsNow(): Map<String, Int>? = items()?.filter { counts(it, emptySet(), false) }?.groupingBy { it.pkg }?.eachCount()
	}
}

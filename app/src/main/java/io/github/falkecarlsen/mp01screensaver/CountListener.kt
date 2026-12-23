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
import android.text.format.DateFormat
import android.util.Log
import java.util.Date

/**
 * Bound by the system while notification access is granted; the Dream reads the count through it.
 * While the phone sleeps, a count change schedules a redraw (wake → draw → lock) once the count has stayed
 * unchanged for the user's "wait before updating" time. Each change moves the alarm, so a burst gives one redraw.
 * Only changes to what the panel would show count: a progress bar updating every second must not hold the alarm off forever.
 * A wait of 0 redraws at once, while the notification's vibration lands.
 */
class CountListener : NotificationListenerService() {
	/** The frame the pending alarm (or immediate settle) was for. */
	private var scheduled: Frame? = null

	override fun onListenerConnected() {
		instance = this
		CountWidget.update(this)
	}

	override fun onListenerDisconnected() {
		instance = null
	}

	override fun onNotificationPosted(sbn: StatusBarNotification?) = onChange()

	override fun onNotificationRemoved(sbn: StatusBarNotification?) = onChange()

	// DND turning on or off hides or shows notifications without posting or removing any.
	override fun onNotificationRankingUpdate(rankingMap: RankingMap?) = onChange()

	private fun onChange() {
		val f = frame(this)
		if (f == scheduled) return
		scheduled = f
		CountWidget.update(this)
		scheduleRedraw()
	}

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

		/** Redraws if the frame differs from the panel and the phone sleeps (see [redraws]). */
		fun settle(context: Context) {
			val f = frame(context)
			val asleep = !context.getSystemService(PowerManager::class.java).isInteractive
			val dnd = context.getSystemService(NotificationManager::class.java).currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
			Log.i(TAG, "settled: count=${f.n} shown=${shown?.n} asleep=$asleep dnd=$dnd")
			if (redraws(f, shown, asleep, dnd && SettingsActivity.quietInDnd(context))) {
				context.startActivity(Intent(context, RedrawActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
			}
		}

		@Volatile
		private var instance: CountListener? = null

		/** The frame last drawn on the panel (by the Dream or a redraw). */
		@Volatile
		var shown: Frame? = null

		/** All active notifications. Null without notification access. */
		private fun items(): List<Item>? = instance?.let { l ->
			val ranking = l.currentRanking
			val r = Ranking()
			l.activeNotifications?.map {
				val ranked = ranking.getRanking(it.key, r)
				Item(
					it.packageName,
					it.isClearable,
					it.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
					if (ranked) r.importance else IMPORTANCE_ALERTING,
					it.postTime,
					ranked && r.suppressedVisualEffects and NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST != 0,
				)
			}
		}

		/** The notifications that count under the user's settings. Null without notification access. */
		fun counted(context: Context): List<Item>? {
			val excluded = SettingsActivity.excludedApps(context)
			val alertOnly = SettingsActivity.alertOnly(context)
			val countHidden = SettingsActivity.countHidden(context)
			return items()?.filter { counts(it, excluded, alertOnly, countHidden) }
		}

		/** What the panel would show now. */
		fun frame(context: Context): Frame {
			val counted = counted(context)
			val small = smallLine(counted, SettingsActivity.showApps(context), SettingsActivity.showTime(context), { appLabel(context, it) }) {
				DateFormat.getTimeFormat(context).format(Date(it))
			}
			return Frame(counted?.size, small)
		}

		/** For the Count tab: apps with notifications now and how many, ignoring the app, sound and hidden filters. Null without access. */
		fun appsNow(): Map<String, Int>? = items()?.filter { counts(it, emptySet(), false, true) }?.groupingBy { it.pkg }?.eachCount()
	}
}

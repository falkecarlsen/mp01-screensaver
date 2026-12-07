package io.github.falkecarlsen.mp01screensaver

import android.app.Notification
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Bound by the system while notification access is granted; the Dream reads the count through it.
 * While the phone sleeps, a count change schedules a redraw (wake → draw → lock) once the count has been stable for 10 s.
 */
class CountListener : NotificationListenerService() {
	private val handler = Handler(Looper.getMainLooper())
	private val redraw = Runnable { redrawIfStale() }
	private val wakeLock by lazy {
		getSystemService(PowerManager::class.java)
			.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mp01screensaver:settle")
			.apply { setReferenceCounted(false) }
	}

	override fun onListenerConnected() {
		instance = this
	}

	override fun onListenerDisconnected() {
		instance = null
	}

	override fun onNotificationPosted(sbn: StatusBarNotification?) = scheduleRedraw()

	override fun onNotificationRemoved(sbn: StatusBarNotification?) = scheduleRedraw()

	private fun scheduleRedraw() {
		handler.removeCallbacks(redraw)
		// Handler time stops while the CPU suspends, so hold the CPU awake through the wait.
		wakeLock.acquire(SETTLE_MS + 1000)
		handler.postDelayed(redraw, SETTLE_MS)
	}

	private fun redrawIfStale() {
		val n = count()
		val asleep = !getSystemService(PowerManager::class.java).isInteractive
		Log.i(TAG, "settled: count=$n shown=$shown asleep=$asleep")
		if (asleep && n != null && n != shown) {
			startActivity(Intent(this, RedrawActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
		}
		wakeLock.release()
	}

	companion object {
		const val TAG = "CountListener"
		const val SETTLE_MS = 10_000L

		@Volatile
		private var instance: CountListener? = null

		/** The number last drawn on the panel (by the Dream or a redraw). */
		@Volatile
		var shown: Int? = null

		/** Notifications the user can dismiss, without group summaries (they would count a conversation twice). Null without access. */
		fun count(): Int? = instance?.activeNotifications?.count {
			it.isClearable && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
		}
	}
}

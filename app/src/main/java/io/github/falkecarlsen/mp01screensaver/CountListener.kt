package io.github.falkecarlsen.mp01screensaver

import android.app.Notification
import android.service.notification.NotificationListenerService

/** Bound by the system while notification access is granted; the Dream reads the count through it. */
class CountListener : NotificationListenerService() {
	override fun onListenerConnected() {
		instance = this
	}

	override fun onListenerDisconnected() {
		instance = null
	}

	companion object {
		@Volatile
		private var instance: CountListener? = null

		/** Notifications the user can dismiss, without group summaries (they would count a conversation twice). Null without access. */
		fun count(): Int? = instance?.activeNotifications?.count {
			it.isClearable && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
		}
	}
}

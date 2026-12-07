package io.github.falkecarlsen.mp01screensaver

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/** Only used to lock the phone after a redraw; it reads no screen content and receives no events. */
class CountLock : AccessibilityService() {
	override fun onServiceConnected() {
		instance = this
	}

	override fun onDestroy() {
		instance = null
		super.onDestroy()
	}

	override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

	override fun onInterrupt() {}

	companion object {
		@Volatile
		private var instance: CountLock? = null

		fun lock(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
	}
}

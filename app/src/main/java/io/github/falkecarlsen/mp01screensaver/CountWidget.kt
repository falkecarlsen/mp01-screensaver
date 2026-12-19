package io.github.falkecarlsen.mp01screensaver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log

/**
 * Home screen widget: the count and the small line, drawn like the Dream (same rule, font and zero choice).
 * Drawn into a bitmap, since a widget's text can't take the chosen font. Updated by [CountListener] when the frame changes.
 */
class CountWidget : AppWidgetProvider() {
	override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = update(context)

	override fun onReceive(context: Context, intent: Intent) {
		if (intent.action == ACTION_TAP) expandNotifications(context) else super.onReceive(context, intent)
	}

	companion object {
		private const val ACTION_TAP = "io.github.falkecarlsen.mp01screensaver.WIDGET_TAP"
		// shortcut: one fixed bitmap size, scaled to fit the widget; draw at the widget's own size if scaling blurs the digits.
		private const val W = 600
		private const val H = 300

		fun update(context: Context) {
			val manager = AppWidgetManager.getInstance(context)
			val ids = manager.getAppWidgetIds(ComponentName(context, CountWidget::class.java))
			if (ids.isEmpty()) return
			val f = CountListener.frame(context)
			val views = android.widget.RemoteViews(context.packageName, R.layout.count_widget).apply {
				setImageViewBitmap(R.id.count, draw(context, countText(context, f.n), f.small))
				setContentDescription(R.id.count, if (f.n == null) "No notification access" else "${f.n} notifications")
				setOnClickPendingIntent(R.id.count, if (!SettingsActivity.widgetTapOpens(context)) null else PendingIntent.getBroadcast(
					context, 0, Intent(context, CountWidget::class.java).setAction(ACTION_TAP), PendingIntent.FLAG_IMMUTABLE))
			}
			manager.updateAppWidget(ids, views)
		}

		private fun draw(context: Context, count: String, small: String): Bitmap {
			val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
			val c = Canvas(b)
			c.drawColor(Color.WHITE)
			val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
				typeface = SettingsActivity.typeface(context)
				color = Color.BLACK
				textAlign = Paint.Align.CENTER
			}
			val countHeight = if (small.isEmpty()) H else H * 3 / 4
			paint.textSize = countHeight * 0.85f
			c.drawText(count, W / 2f, countHeight / 2f - (paint.descent() + paint.ascent()) / 2, paint)
			if (small.isNotEmpty()) {
				paint.textSize = H / 9f
				while (paint.measureText(small) > W && paint.textSize > 12) paint.textSize -= 2
				c.drawText(small, W / 2f, H - paint.descent(), paint)
			}
			return b
		}

		/** No public API outside SystemUI; StatusBarManager.expandNotificationsPanel() is hidden but callable (EXPAND_STATUS_BAR). */
		private fun expandNotifications(context: Context) {
			try {
				context.getSystemService("statusbar").let { it.javaClass.getMethod("expandNotificationsPanel").invoke(it) }
			} catch (e: Exception) {
				Log.w("CountWidget", "can't open notifications", e)
			}
		}
	}
}

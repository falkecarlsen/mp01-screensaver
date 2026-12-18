package io.github.falkecarlsen.mp01screensaver

import org.junit.Assert.assertEquals
import org.junit.Test

class CountRuleTest {
	private val chat = Item("chat", clearable = true, summary = false, importance = 4)
	private val quiet = Item("news", clearable = true, summary = false, importance = 2)
	private val summary = Item("chat", clearable = true, summary = true, importance = 4)
	private val ongoing = Item("music", clearable = false, summary = false, importance = 2)
	private val all = listOf(chat, quiet, summary, ongoing)

	private fun count(excluded: Set<String> = emptySet(), alertOnly: Boolean = false) = all.count { counts(it, excluded, alertOnly) }

	@Test fun countsDismissableWithoutSummaries() = assertEquals(2, count())

	@Test fun excludedAppDoesNotCount() = assertEquals(1, count(excluded = setOf("chat")))

	@Test fun alertOnlySkipsSilent() = assertEquals(1, count(alertOnly = true))

	@Test fun bothFilters() = assertEquals(0, count(excluded = setOf("chat"), alertOnly = true))

	@Test fun defaultImportanceAlerts() = assertEquals(true, counts(chat.copy(importance = 3), emptySet(), true))

	@Test fun appsOrderedByNewest() = assertEquals(
		listOf("news" to 1, "chat" to 2),
		appsByRecency(listOf(chat.copy(time = 3), quiet.copy(time = 4), chat.copy(time = 1))).toList(),
	)

	@Test fun redrawsOnChangeWhileAsleep() {
		assertEquals(true, redraws(3, 2, asleep = true, quiet = false))
		assertEquals(false, redraws(2, 2, asleep = true, quiet = false))
		assertEquals(false, redraws(3, 2, asleep = false, quiet = false))
		assertEquals(false, redraws(null, 2, asleep = true, quiet = false))
	}

	@Test fun dndOnlyRedrawsDrops() {
		assertEquals(true, redraws(1, 2, asleep = true, quiet = true))
		assertEquals(false, redraws(3, 2, asleep = true, quiet = true))
		assertEquals(false, redraws(0, null, asleep = true, quiet = true))
	}
}

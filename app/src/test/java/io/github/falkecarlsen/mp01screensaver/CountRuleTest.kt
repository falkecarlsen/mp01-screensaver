package io.github.falkecarlsen.mp01screensaver

import org.junit.Assert.assertEquals
import org.junit.Test

class CountRuleTest {
	private val chat = Item("chat", clearable = true, summary = false, importance = 4)
	private val quiet = Item("news", clearable = true, summary = false, importance = 2)
	private val summary = Item("chat", clearable = true, summary = true, importance = 4)
	private val ongoing = Item("music", clearable = false, summary = false, importance = 2)
	private val all = listOf(chat, quiet, summary, ongoing)

	private fun count(excluded: Set<String> = emptySet(), alertOnly: Boolean = false) = all.count { counts(it, excluded, alertOnly, countHidden = false) }

	@Test fun countsDismissableWithoutSummaries() = assertEquals(2, count())

	@Test fun hiddenByDndCountsOnlyIfChosen() {
		assertEquals(false, counts(chat.copy(hidden = true), emptySet(), false, countHidden = false))
		assertEquals(true, counts(chat.copy(hidden = true), emptySet(), false, countHidden = true))
	}

	@Test fun excludedAppDoesNotCount() = assertEquals(1, count(excluded = setOf("chat")))

	@Test fun alertOnlySkipsSilent() = assertEquals(1, count(alertOnly = true))

	@Test fun bothFilters() = assertEquals(0, count(excluded = setOf("chat"), alertOnly = true))

	@Test fun defaultImportanceAlerts() = assertEquals(true, counts(chat.copy(importance = 3), emptySet(), true, false))

	@Test fun appsOrderedByNewest() = assertEquals(
		listOf("news" to 1, "chat" to 2),
		appsByRecency(listOf(chat.copy(time = 3), quiet.copy(time = 4), chat.copy(time = 1))).toList(),
	)

	private fun f(n: Int?, small: String = "") = Frame(n, small)

	@Test fun redrawsOnChangeWhileAsleep() {
		assertEquals(true, redraws(f(3), f(2), asleep = true, quiet = false))
		assertEquals(false, redraws(f(2), f(2), asleep = true, quiet = false))
		assertEquals(false, redraws(f(3), f(2), asleep = false, quiet = false))
		assertEquals(false, redraws(f(null), f(2), asleep = true, quiet = false))
	}

	// A chat updating its one notification keeps the count; the newest time must still move.
	@Test fun redrawsWhenOnlyTheSmallLineChanges() =
		assertEquals(true, redraws(f(1, "Newest 15:30"), f(1, "Newest 14:03"), asleep = true, quiet = false))

	@Test fun dndOnlyRedrawsDrops() {
		assertEquals(true, redraws(f(1), f(2), asleep = true, quiet = true))
		assertEquals(false, redraws(f(3), f(2), asleep = true, quiet = true))
		assertEquals(false, redraws(f(0), null, asleep = true, quiet = true))
		assertEquals(false, redraws(f(2, "Newest 15:30"), f(2, "Newest 14:03"), asleep = true, quiet = true))
	}

	@Test fun smallLineAppsNewestFirstThenTime() {
		val items = listOf(chat.copy(time = 3), quiet.copy(time = 4))
		fun line(apps: Boolean, time: Boolean, of: List<Item>? = items) = smallLine(of, apps, time, { it }, { "t$it" })
		assertEquals("news 1 · chat 1\nNewest t4", line(apps = true, time = true))
		assertEquals("Newest t4", line(apps = false, time = true))
		assertEquals("", line(apps = false, time = false))
		assertEquals("", line(apps = true, time = true, of = emptyList()))
		assertEquals("", line(apps = true, time = true, of = null))
	}

	// Android fires app alarms no sooner than 5 s.
	@Test fun waitsTheAlarmCanKeep() {
		assertEquals(listOf(true, false, false, true, true, false), listOf(0, 1, 4, 5, 86_400, 86_401).map(::validWait))
	}
}

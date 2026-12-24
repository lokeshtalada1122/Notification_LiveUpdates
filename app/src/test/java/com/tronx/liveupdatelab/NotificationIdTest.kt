package com.tronx.liveupdatelab

import com.tronx.liveupdatelab.gen.Coverage
import com.tronx.liveupdatelab.gen.ScenarioCatalog
import com.tronx.liveupdatelab.model.TemplateKind
import com.tronx.liveupdatelab.notify.NotificationFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationIdTest {
    @Test
    fun notificationIdsAreStableAndUnique() {
        val scenarios = (
            TemplateKind.entries.flatMap { ScenarioCatalog.list(it, Coverage.Full) } +
                ScenarioCatalog.newIn17() +
                ScenarioCatalog.mustNot() +
                ScenarioCatalog.compliance()
            ).distinctBy { it.id }
        assertTrue(scenarios.size > 1)
        val ids = scenarios.map { scenario ->
            val first = NotificationFactory.notificationIdFor(scenario.id)
            val second = NotificationFactory.notificationIdFor(scenario.id)
            assertEquals(first, second)
            assertNotEquals(0, first)
            assertNotEquals(NotificationFactory.NOTIFICATION_ID, first)
            scenario.id to first
        }
        assertEquals(ids.map { it.second }.toSet().size, scenarios.size)
    }
}

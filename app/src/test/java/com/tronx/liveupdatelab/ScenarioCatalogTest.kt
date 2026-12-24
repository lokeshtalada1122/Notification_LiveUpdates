package com.tronx.liveupdatelab

import com.tronx.liveupdatelab.gen.Coverage
import com.tronx.liveupdatelab.gen.Factor
import com.tronx.liveupdatelab.gen.GenMode
import com.tronx.liveupdatelab.gen.Pairwise
import com.tronx.liveupdatelab.gen.ScenarioCatalog
import com.tronx.liveupdatelab.model.TemplateKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioCatalogTest {
    @Test
    fun pairwiseCoversEveryPair() {
        val factors = listOf(
            Factor("a", listOf("1", "2")),
            Factor("b", listOf("x", "y", "z")),
            Factor("c", listOf("p", "q")),
        )
        val rows = Pairwise.cover(factors)
        assertEquals(rows, Pairwise.cover(factors))
        for (i in factors.indices) {
            for (j in i + 1 until factors.size) {
                for (left in factors[i].levels) {
                    for (right in factors[j].levels) {
                        assertTrue(
                            rows.any {
                                it[factors[i].name] == left && it[factors[j].name] == right
                            },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun progressPairwiseCoversAllPairs() {
        val factors = ScenarioCatalog.progressFactors()
        val rows = ScenarioCatalog.list(TemplateKind.Progress, GenMode.Pairwise)
        assertEquals(rows.map { it.id }, ScenarioCatalog.list(TemplateKind.Progress, GenMode.Pairwise).map { it.id })
        assertEquals(rows.map { it.id }.distinct().size, rows.size)
        assertEquals(rows.size, ScenarioCatalog.progressPairwiseCount())
        for (i in factors.indices) {
            for (j in i + 1 until factors.size) {
                for (left in factors[i].levels) {
                    for (right in factors[j].levels) {
                        assertTrue(
                            rows.any { row ->
                                progressLevel(factors[i].name, row.params) == left &&
                                    progressLevel(factors[j].name, row.params) == right
                            },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun idsAreStable() {
        val first = ScenarioCatalog.list(TemplateKind.Progress, GenMode.Each)
        val second = ScenarioCatalog.list(TemplateKind.Progress, GenMode.Each)
        assertEquals(first.map { it.id }, second.map { it.id })
        assertEquals(first.map { it.id }, first.map { it.id }.distinct())
        first.forEach { scenario ->
            assertEquals(scenario.id, ScenarioCatalog.idOf(scenario.template, scenario.params))
        }
        assertEquals("PROG", first.first().id)
        assertTrue(first.any { it.id == "PROG-ind" })
        assertTrue(first.any { it.id == "PROG-p0" })
        assertTrue(first.any { it.id == "PROG-p100" })
        assertTrue(first.any { it.id == "PROG-seg3" })
        assertTrue(first.any { it.id == "PROG-segmany" })
        assertTrue(first.any { it.id == "PROG-sem" })
        assertTrue(first.any { it.id == "PROG-pt4" })
        assertTrue(first.any { it.id == "PROG-tracker" })
        assertTrue(first.any { it.id == "PROG-styled" })
        assertTrue(first.any { it.id == "PROG-act3" })
        assertTrue(first.any { it.id == "PROG-time" })
        assertTrue(first.any { it.id == "PROG-chiplong" })

        val edges = ScenarioCatalog.list(TemplateKind.Progress, GenMode.Edge)
        assertEquals(edges.map { it.id }, ScenarioCatalog.list(TemplateKind.Progress, GenMode.Edge).map { it.id })
        assertEquals(listOf("PROG-edge-many", "PROG-edge-ar", "PROG-edge-hi", "PROG-edge-long"), edges.map { it.id })
        assertTrue(edges.all { it.expectedPromoted })

        val blocked = ScenarioCatalog.mustNot()
        assertEquals(blocked.map { it.id }, ScenarioCatalog.mustNot().map { it.id })
        assertEquals(
            listOf("NOPIC", "NOMED", "NOMSG", "NOCV", "NOONG", "NOGRP", "STD-noreq"),
            blocked.map { it.id },
        )
        assertTrue(blocked.all { !it.expectedPromoted })
    }

    @Test
    fun smokeIdsAreStable() {
        assertEquals(
            listOf("STD", "STD-act3", "STD-chip", "STD-time", "STD-notitle"),
            ScenarioCatalog.list(TemplateKind.Standard, Coverage.Smoke).map { it.id },
        )
        val standard = ScenarioCatalog.list(TemplateKind.Standard, Coverage.Smoke)
        assertFalse(standard.last().expectedPromoted)
        assertTrue(standard.dropLast(1).all { it.expectedPromoted })
        assertEquals(standard.map { it.id }, ScenarioCatalog.list(TemplateKind.Standard, Coverage.Full).map { it.id })
        assertEquals(standard.map { it.id }, ScenarioCatalog.list(TemplateKind.Standard, GenMode.Pairwise).map { it.id })
        assertTrue(standard.none { ScenarioCatalog.isNewIn17(it) })

        assertEquals(
            listOf("BIG-short", "BIG-long", "BIG-max", "BIG-long-act3", "BIG-hi"),
            ScenarioCatalog.list(TemplateKind.BigText, Coverage.Smoke).map { it.id },
        )
        assertEquals(
            listOf("CALL-in", "CALL-in-ver", "CALL-on", "CALL-on-ver", "CALL-scr", "CALL-scr-ver", "CALL-icon"),
            ScenarioCatalog.list(TemplateKind.Call, Coverage.Smoke).map { it.id },
        )
        val calls = ScenarioCatalog.list(TemplateKind.Call, Coverage.Smoke)
        assertTrue(calls.all { it.expectedPromoted })
        assertEquals("Ongoing", calls.first { it.id == "CALL-on" }.params.title)
        assertEquals(
            com.tronx.liveupdatelab.model.ChronometerMode.CountUp,
            calls.first { it.id == "CALL-on" }.params.chronometer,
        )
        assertTrue(calls.first { it.id == "CALL-in-ver" }.params.text.isNotEmpty())
        assertTrue(calls.first { it.id == "CALL-in" }.params.text.isEmpty())
        assertTrue(calls.first { it.id == "CALL-icon" }.params.title.isEmpty())

        assertEquals(listOf("PROG"), ScenarioCatalog.list(TemplateKind.Progress, Coverage.Smoke).map { it.id })
        val metric = ScenarioCatalog.list(TemplateKind.Metric, Coverage.Smoke)
        assertEquals(listOf("MET", "MET-show", "MET-half", "MET-one", "MET-colors"), metric.map { it.id })
        assertTrue(metric.all { ScenarioCatalog.isNewIn17(it) })
        assertTrue(metric.all { it.expectedPromoted })
        val show = metric.first { it.id == "MET-show" }
        assertEquals(3, show.params.metrics.size)
        assertEquals(listOf("danger", "safe", "info"), show.params.metrics.map { it.role })
        assertTrue(show.params.metrics.first().critical)
        assertEquals("", show.params.shortCriticalText)

        val full = ScenarioCatalog.list(TemplateKind.Progress, Coverage.Full)
        assertTrue(full.size > ScenarioCatalog.list(TemplateKind.Progress, Coverage.Smoke).size)
        assertTrue(full.any { it.id == "PROG-edge-ar" })
        assertTrue(full.any { it.id == "PROG-sem" })
        val fresh = ScenarioCatalog.newIn17()
        assertTrue(fresh.any { it.id == "PROG-sem" })
        assertTrue(fresh.any { it.id == "PROG-color-safe" && ScenarioCatalog.isNewIn17(it) })
        assertTrue(fresh.any { it.id == "PROG-color-app" })
        assertTrue(fresh.any { it.id == "MET" && ScenarioCatalog.isNewIn17(it) })
        assertTrue(fresh.any { it.id == "MET-danger" && ScenarioCatalog.isNewIn17(it) })
    }

    @Test
    fun pairwiseOnlyRunsForProgressAndMetric() {
        for (kind in listOf(TemplateKind.Standard, TemplateKind.BigText, TemplateKind.Call)) {
            assertEquals(
                ScenarioCatalog.list(kind, Coverage.Smoke).map { it.id },
                ScenarioCatalog.list(kind, GenMode.Pairwise).map { it.id },
            )
        }
        assertTrue(ScenarioCatalog.progressPairwiseCount() > 1)
        assertTrue(ScenarioCatalog.metricPairwiseCount() > 1)
    }

    @Test
    fun metricPairwiseCoversAllPairs() {
        val factors = ScenarioCatalog.metricFactors()
        val rows = ScenarioCatalog.list(TemplateKind.Metric, GenMode.Pairwise)
        assertEquals(rows.map { it.id }.distinct().size, rows.size)
        assertEquals(rows.size, ScenarioCatalog.metricPairwiseCount())
        for (i in factors.indices) {
            for (j in i + 1 until factors.size) {
                for (left in factors[i].levels) {
                    for (right in factors[j].levels) {
                        assertTrue(
                            rows.any { row ->
                                metricLevel(factors[i].name, row.params) == left &&
                                    metricLevel(factors[j].name, row.params) == right
                            },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun metricAndComplianceIdsAreStable() {
        val each = ScenarioCatalog.list(TemplateKind.Metric, GenMode.Each)
        assertEquals(each.map { it.id }, ScenarioCatalog.list(TemplateKind.Metric, GenMode.Each).map { it.id })
        assertEquals(each.map { it.id }.distinct().size, each.size)
        each.forEach { scenario ->
            assertEquals(scenario.id, ScenarioCatalog.idOf(scenario.template, scenario.params))
        }
        assertEquals("MET", each.first().id)
        assertTrue(each.any { it.id == "MET-m3" })
        assertTrue(each.any { it.id == "MET-unit" })
        assertTrue(each.any { it.id == "MET-long" })
        assertTrue(each.any { it.id == "MET-nolabel" })
        assertTrue(each.any { it.id == "MET-crit" })
        assertTrue(each.any { it.id == "MET-chip" })
        assertTrue(each.any { it.id == "MET-safe" })
        assertTrue(each.any { it.id == "MET-info" })
        assertTrue(each.all { ScenarioCatalog.isNewIn17(it) })

        val edges = ScenarioCatalog.list(TemplateKind.Metric, GenMode.Edge)
        assertEquals(listOf("MET-edge-crit", "MET-edge-long", "MET-edge-hi"), edges.map { it.id })
        val crit = edges.first { it.id == "MET-edge-crit" }
        assertTrue(crit.params.shortCriticalText.isEmpty())
        assertTrue(crit.params.metrics.first().critical)
        assertEquals("Chip shows the critical metric", crit.detail)
        assertEquals(3, edges.first { it.id == "MET-edge-long" }.params.metrics.size)
        assertTrue(edges.first { it.id == "MET-edge-long" }.params.metrics.all { it.unit == "km" && it.value.length > 8 })
        assertTrue(edges.first { it.id == "MET-edge-hi" }.params.metrics.first().label.any { it.code > 127 })

        val compliance = ScenarioCatalog.compliance()
        assertEquals(listOf("CDD-PROG", "CDD-MET"), compliance.map { it.id })
        assertTrue(compliance.all { it.expectedPromoted && it.detail?.contains("Card stays expanded") == true })
        assertEquals(3, compliance.first { it.id == "CDD-PROG" }.params.actionCount)
        assertTrue(compliance.first { it.id == "CDD-PROG" }.params.trackerIcon)
        assertEquals(3, compliance.first { it.id == "CDD-MET" }.params.metrics.size)
        assertTrue(compliance.first { it.id == "CDD-MET" }.params.metrics.all { it.label.isNotEmpty() && it.unit.isNotEmpty() })
    }

    private fun metricLevel(axis: String, params: com.tronx.liveupdatelab.model.LabParams): String {
        return when (axis) {
            "count" -> when {
                params.metrics.size <= 1 -> "default"
                params.metrics.size == 2 -> "m2"
                params.metrics.size >= 3 -> "m3"
                else -> "other"
            }
            "unit" -> if (params.metrics.isNotEmpty() && params.metrics.all { it.unit == "km" }) "unit" else "default"
            "value" -> if (params.metrics.isNotEmpty() && params.metrics.all { it.value.length > 8 }) "long" else "default"
            "label" -> if (params.metrics.isNotEmpty() && params.metrics.all { it.label.isBlank() }) "nolabel" else "default"
            "critical" -> if (params.metrics.firstOrNull()?.critical == true) "crit" else "default"
            "chip" -> if (params.shortCriticalText.isNotEmpty()) "chip" else "default"
            "role" -> when (params.role) {
                "safe" -> "safe"
                "caution" -> "caution"
                "danger" -> "danger"
                "info" -> "info"
                "" -> "default"
                else -> "other"
            }
            else -> error(axis)
        }
    }

    private fun progressLevel(axis: String, params: com.tronx.liveupdatelab.model.LabParams): String {
        return when (axis) {
            "mode" -> if (params.indeterminate) "ind" else "default"
            "progress" -> when (params.progress) {
                50 -> "default"
                0 -> "p0"
                100 -> "p100"
                else -> "other"
            }
            "segments" -> when {
                params.segments.size <= 1 -> "default"
                params.segments.size == 3 -> "seg3"
                params.segments.size >= 10 -> "segmany"
                else -> "other"
            }
            "colors" -> if (params.role.equals("danger", ignoreCase = true)) "sem" else "default"
            "points" -> when (params.points.size) {
                0 -> "default"
                1 -> "pt1"
                else -> if (params.points.size >= 4) "pt4" else "other"
            }
            "tracker" -> if (params.trackerIcon) "tracker" else "default"
            "styled" -> if (params.styledByProgress) "styled" else "default"
            "actions" -> if (params.actionCount == 3) "act3" else "default"
            "chip" -> when {
                params.shortCriticalText == ScenarioCatalog.CHIP_TOO_LONG -> "chiplong"
                params.shortCriticalText.isNotEmpty() -> "chip"
                params.chronometer != com.tronx.liveupdatelab.model.ChronometerMode.Off -> "time"
                else -> "default"
            }
            else -> error(axis)
        }
    }
}

package com.tronx.liveupdatelab

import com.tronx.liveupdatelab.model.ExtrasMapper
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.MetricSpec
import com.tronx.liveupdatelab.model.PointSpec
import com.tronx.liveupdatelab.model.PresetJson
import com.tronx.liveupdatelab.model.SegmentSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetJsonTest {
    @Test
    fun presetJsonRoundTrip() {
        val params = LabParams.Progress(
            title = "Driver arriving",
            progress = 70,
            role = "danger",
            segments = listOf(SegmentSpec(length = 40, color = LabParams.COLOR_RED)),
            points = listOf(PointSpec(position = 20, color = LabParams.COLOR_ORANGE)),
            metrics = listOf(MetricSpec(label = "Steps", value = "12", unit = "st", critical = true)),
        )
        val text = PresetJson.encodeOne(PresetJson.Stored("delivery", params.kind.name, params))
        val decoded = PresetJson.decode(text)
        assertEquals(0, decoded.skipped)
        assertEquals(1, decoded.presets.size)
        assertEquals("delivery", decoded.presets[0].name)
        assertEquals(params, decoded.presets[0].params)

        val bundle = PresetJson.encodeAll(listOf(decoded.presets[0], decoded.presets[0].copy(name = "other")))
        val many = PresetJson.decode(bundle)
        assertEquals(listOf("delivery", "other"), many.presets.map { it.name })
    }

    @Test
    fun invalidPresetEntriesAreSkipped() {
        val good = PresetJson.encodeOne(
            PresetJson.Stored("ok", "Standard", LabParams.Standard(title = "Hi")),
        )
        val text = """{"presets":[$good, {"name":"broken"}, {"name":""}]}"""
        val decoded = PresetJson.decode(text)
        assertEquals(listOf("ok"), decoded.presets.map { it.name })
        assertEquals(2, decoded.skipped)
        assertTrue(PresetJson.decode("not json").presets.isEmpty())
    }

    @Test
    fun extrasMapOntoFieldsByName() {
        val result = ExtrasMapper.apply(
            LabParams.Progress(),
            mapOf(
                "title" to "Driver arriving",
                "progress" to 70,
                "role" to "danger",
                "nope" to "x",
            ),
        )
        assertEquals("Driver arriving", result.params.title)
        assertEquals(70, result.params.progress)
        assertEquals("danger", result.params.role)
        assertEquals(listOf("nope"), result.ignored)
        assertTrue(result.params is LabParams.Progress)
    }
}

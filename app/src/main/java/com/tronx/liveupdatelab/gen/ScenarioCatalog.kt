package com.tronx.liveupdatelab.gen

import com.tronx.liveupdatelab.model.ChronometerMode
import com.tronx.liveupdatelab.model.ExtraStyle
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.AnimateSpec
import com.tronx.liveupdatelab.model.MetricSpec
import com.tronx.liveupdatelab.model.PointSpec
import com.tronx.liveupdatelab.model.Scenario
import com.tronx.liveupdatelab.model.SegmentSpec
import com.tronx.liveupdatelab.model.TemplateKind

enum class GenMode {
    Each,
    Pairwise,
    Edge,
}

enum class Coverage {
    Smoke,
    Full,
}

/**
 * Builds scenarios from [LabParams]. Ids are the template prefix plus a token for
 * each field that is not the default, in a fixed field order.
 */
object ScenarioCatalog {
    const val LONG_TITLE = "Your driver is arriving at the north entrance by the blue pillar"
    const val LONG_TEXT =
        "The vehicle is moving through traffic and should reach the north gate shortly after the light."
    const val MAX_TEXT = "MMMMMMMMMM"
    const val CHIP_SHORT = "2 min"
    const val CHIP_MAX = "1234567"
    const val CHIP_TOO_LONG = "ARRIVING SOON PLEASE WAIT"
    const val SUB_TEXT = "North gate"
    const val ARABIC_TITLE = "السائق في الطريق الآن"
    const val ARABIC_TEXT = "سيصل خلال دقيقتين إلى البوابة الشمالية"
    const val HINDI_TITLE = "ड्राइवर आ रहा है"
    const val HINDI_TEXT = "दो मिनट में उत्तर गेट पर पहुंचेगा"
    const val HINDI_LONG =
        "ड्राइवर उत्तर गेट की ओर आ रहा है। गाड़ी ट्रैफिक में है और कुछ ही मिनटों में पहुँचेगी। कृपया गेट पर प्रतीक्षा करें और सामान तैयार रखें।"
    private const val VERIFY = "This number is verified"
    private const val SHORT_VALUE = "12"
    private const val LONG_VALUE = "12345678901234567890"
    private const val UNIT = "km"
    private val METRIC_LABELS = listOf("Steps", "Time", "Km")
    private val HINDI_LABELS = listOf("कदम", "दूरी", "समय")
    private const val CDD_CHECK =
        "Manual check:\n• Every field visible when expanded\n• Card stays expanded\n• Colors readable"
    private const val CHIP_EXPECT = "Chip shows the critical metric"
    const val LONG_ACTION = "Open the full trip details and contact the driver"

    private val maxText = MAX_TEXT.repeat(40)

    private val axes = listOf(
        axis(
            "title",
            level("", LabParams.DEFAULT_TITLE) { copy(title = it) },
            level("title0", "") { copy(title = it) },
            level("titleL", LONG_TITLE) { copy(title = it) },
        ),
        axis(
            "text",
            level("", LabParams.DEFAULT_TEXT) { copy(text = it) },
            level("text0", "") { copy(text = it) },
            level("textL", LONG_TEXT) { copy(text = it) },
        ),
        axis(
            "sub",
            level("", "") { copy(subText = it) },
            level("sub", SUB_TEXT) { copy(subText = it) },
        ),
        axis(
            "chip",
            level("", "") { copy(shortCriticalText = it) },
            level("chip", CHIP_SHORT) { copy(shortCriticalText = it) },
            level("chipmax", CHIP_MAX) { copy(shortCriticalText = it) },
            level("chiplong", CHIP_TOO_LONG) { copy(shortCriticalText = it) },
        ),
        axis(
            "ongoing",
            level("", true) { edited(ongoing = it) },
            level("nongoing", false) { edited(ongoing = it) },
        ),
        axis(
            "request",
            level("", true) { edited(requestPromotedOngoing = it) },
            level("noreq", false) { edited(requestPromotedOngoing = it) },
        ),
        axis(
            "color",
            level("", LabParams.COLOR_BLUE) { edited(color = it) },
            level("nocolor", LabParams.COLOR_NONE) { edited(color = it) },
            level("green", LabParams.COLOR_GREEN) { edited(color = it) },
            level("orange", LabParams.COLOR_ORANGE) { edited(color = it) },
            level("red", LabParams.COLOR_RED) { edited(color = it) },
        ),
        axis(
            "actions",
            level("", 0) { edited(actionCount = it) },
            level("act1", 1) { edited(actionCount = it) },
            level("act2", 2) { edited(actionCount = it) },
            level("act3", 3) { edited(actionCount = it) },
        ),
        axis(
            "chrono",
            level("", ChronometerMode.Off) { edited(chronometer = it) },
            level("up", ChronometerMode.CountUp) { edited(chronometer = it) },
            level("down", ChronometerMode.CountDown) { edited(chronometer = it) },
        ),
    )

    fun list(template: TemplateKind, coverage: Coverage): List<Scenario> = when (coverage) {
        Coverage.Smoke -> smoke(template)
        Coverage.Full -> full(template)
    }

    /** Adb RUN still asks for each, pairwise, or edge. Smoke-only templates ignore that and return the fixed set. */
    fun list(template: TemplateKind, mode: GenMode): List<Scenario> = when {
        smokeOnly(template) -> smoke(template)
        template == TemplateKind.Progress -> when (mode) {
            GenMode.Each -> progressEach()
            GenMode.Pairwise -> progressPairwise()
            GenMode.Edge -> progressEdges()
        }
        template == TemplateKind.Metric -> when (mode) {
            GenMode.Each -> metricEach()
            GenMode.Pairwise -> metricPairwise()
            GenMode.Edge -> metricEdges()
        }
        else -> when (mode) {
            GenMode.Each -> each(template)
            GenMode.Pairwise -> pairwise(template)
            GenMode.Edge -> edges(template)
        }
    }

    fun progressPairwiseCount(): Int = progressPairwise().size

    fun metricPairwiseCount(): Int = metricPairwise().size

    fun metricFactors(): List<Factor> = metricAxes.map { field ->
        Factor(field.name, field.levels.map { level -> level.token.ifEmpty { DEFAULT } })
    }

    fun progressFactors(): List<Factor> = progressAxes.map { field ->
        Factor(field.name, field.levels.map { level -> level.token.ifEmpty { DEFAULT } })
    }

    fun newIn17(): List<Scenario> {
        val progressRoles = list(TemplateKind.Progress, Coverage.Full).filter { semanticRole(it.params.role) }
        return (progressColors() + metricColorSet() + progressRoles).distinctBy { it.id }
    }

    fun compliance(): List<Scenario> {
        val progress = progressBase().edited(
            subText = SUB_TEXT,
            actionCount = 3,
            segments = segmentSpecs(3, semantic = false),
            points = pointSpecs(4, semantic = false),
            trackerIcon = true,
        )
        val metric = metricBase().edited(
            subText = SUB_TEXT,
            actionCount = 3,
            metrics = List(3) { index ->
                MetricSpec(label = METRIC_LABELS[index], value = SHORT_VALUE, unit = UNIT)
            },
        )
        return listOf(
            make("CDD-PROG", TemplateKind.Progress, progress, ExtraStyle.None, null, CDD_CHECK),
            make("CDD-MET", TemplateKind.Metric, metric, ExtraStyle.None, null, CDD_CHECK),
        )
    }

    fun isNewIn17(scenario: Scenario): Boolean {
        if (scenario.template == TemplateKind.Metric) return true
        if (semanticRole(scenario.params.role)) return true
        return scenario.params.metrics.any { semanticRole(it.role) }
    }

    fun mustNot(): List<Scenario> {
        val blocked = listOf(
            must("NOPIC", TemplateKind.Standard, LabParams.of(TemplateKind.Standard), ExtraStyle.BigPicture),
            must("NOMED", TemplateKind.Standard, LabParams.of(TemplateKind.Standard), ExtraStyle.Media),
            must("NOMSG", TemplateKind.Standard, LabParams.of(TemplateKind.Standard), ExtraStyle.Messaging),
            must("NOCV", TemplateKind.Standard, LabParams.of(TemplateKind.Standard), ExtraStyle.CustomView),
            must(
                "NOONG",
                TemplateKind.Standard,
                LabParams.of(TemplateKind.Standard).edited(ongoing = false),
                ExtraStyle.None,
            ),
            must("NOGRP", TemplateKind.Standard, LabParams.of(TemplateKind.Standard), ExtraStyle.GroupSummary),
        )
        val standard = LabParams.of(TemplateKind.Standard).edited(requestPromotedOngoing = false)
        val notRequested = make(
            idOf(TemplateKind.Standard, standard),
            TemplateKind.Standard,
            standard,
            ExtraStyle.None,
            actionLabels = null,
        )
        return blocked + notRequested
    }

    fun idOf(template: TemplateKind, params: LabParams): String {
        if (template == TemplateKind.Progress) return progressId(params)
        if (template == TemplateKind.Metric) return metricId(params)
        val tokens = mutableListOf(prefix(template))
        for (field in axes) {
            val match = field.levels.firstOrNull { it.matches(params) }
            val token = match?.token
            if (token == null) {
                tokens += field.name + "X"
            } else if (token.isNotEmpty()) {
                tokens += token
            }
        }
        return tokens.joinToString("-")
    }

    fun factors(): List<Factor> = axes.map { field ->
        Factor(field.name, field.levels.map { level -> level.token.ifEmpty { DEFAULT } })
    }

    private fun smokeOnly(template: TemplateKind): Boolean = when (template) {
        TemplateKind.Standard, TemplateKind.BigText, TemplateKind.Call -> true
        TemplateKind.Progress, TemplateKind.Metric -> false
    }

    private fun smoke(template: TemplateKind): List<Scenario> = when (template) {
        TemplateKind.Standard -> listOf(
            scenario("STD", LabParams.of(TemplateKind.Standard)),
            scenario("STD-act3", LabParams.of(TemplateKind.Standard).edited(actionCount = 3)),
            scenario("STD-chip", LabParams.of(TemplateKind.Standard).edited(shortCriticalText = CHIP_SHORT)),
            scenario("STD-time", LabParams.of(TemplateKind.Standard).edited(chronometer = ChronometerMode.CountUp)),
            scenario("STD-notitle", LabParams.of(TemplateKind.Standard).edited(title = "")),
        )
        TemplateKind.BigText -> listOf(
            scenario("BIG-short", LabParams.of(TemplateKind.BigText).edited(text = "Hi")),
            scenario("BIG-long", LabParams.of(TemplateKind.BigText).edited(text = LONG_TEXT)),
            scenario("BIG-max", LabParams.of(TemplateKind.BigText).edited(text = maxText)),
            scenario("BIG-long-act3", LabParams.of(TemplateKind.BigText).edited(text = LONG_TEXT, actionCount = 3)),
            scenario("BIG-hi", LabParams.of(TemplateKind.BigText).edited(title = HINDI_TITLE, text = HINDI_LONG)),
        )
        TemplateKind.Call -> listOf(
            call("CALL-in", "Incoming", verify = false, countUp = false),
            call("CALL-in-ver", "Incoming", verify = true, countUp = false),
            call("CALL-on", "Ongoing", verify = false, countUp = true),
            call("CALL-on-ver", "Ongoing", verify = true, countUp = true),
            call("CALL-scr", "Screening", verify = false, countUp = false),
            call("CALL-scr-ver", "Screening", verify = true, countUp = false),
            call("CALL-icon", "", verify = false, countUp = false),
        )
        TemplateKind.Progress -> {
            val params = progressBase()
            listOf(scenario(progressId(params), params))
        }
        TemplateKind.Metric -> metricSmoke()
    }

    private fun full(template: TemplateKind): List<Scenario> = when {
        smokeOnly(template) -> smoke(template)
        template == TemplateKind.Progress ->
            (progressEach() + progressPairwise() + progressEdges() + progressColors()).distinctBy { it.id }
        template == TemplateKind.Metric ->
            (metricEach() + metricPairwise() + metricEdges()).distinctBy { it.id }
        else -> (each(template) + pairwise(template) + edges(template)).distinctBy { it.id }
    }

    private fun call(id: String, name: String, verify: Boolean, countUp: Boolean): Scenario {
        return scenario(
            id,
            LabParams.of(TemplateKind.Call).edited(
                title = name,
                text = if (verify) VERIFY else "",
                chronometer = if (countUp) ChronometerMode.CountUp else ChronometerMode.Off,
            ),
        )
    }

    private fun scenario(id: String, params: LabParams, detail: String? = null): Scenario =
        make(id, params.kind, params, ExtraStyle.None, actionLabels = null, detail)

    private val appColors = intArrayOf(
        LabParams.COLOR_BLUE,
        LabParams.COLOR_GREEN,
        LabParams.COLOR_ORANGE,
        LabParams.COLOR_RED,
    )

    private val progressAxes = listOf(
        Axis(
            "mode",
            listOf(
                Level("", { it.edited(indeterminate = false) }, { !it.indeterminate }),
                Level("ind", { it.edited(indeterminate = true) }, { it.indeterminate }),
            ),
        ),
        Axis(
            "progress",
            listOf(
                Level("", { it.edited(progress = 50) }, { it.progress == 50 }),
                Level("p0", { it.edited(progress = 0) }, { it.progress == 0 }),
                Level("p100", { it.edited(progress = 100) }, { it.progress == 100 }),
            ),
        ),
        Axis(
            "segments",
            listOf(
                Level("", { it.edited(segments = segmentSpecs(1, semanticRole(it.role))) }, { it.segments.size <= 1 }),
                Level("seg3", { it.edited(segments = segmentSpecs(3, semanticRole(it.role))) }, { it.segments.size == 3 }),
                Level("segmany", { it.edited(segments = segmentSpecs(10, semanticRole(it.role))) }, { it.segments.size >= 10 }),
            ),
        ),
        Axis(
            "colors",
            listOf(
                Level("", { colorSegments(it, semantic = false) }, { !semanticRole(it.role) }),
                Level("sem", { colorSegments(it, semantic = true) }, { semanticRole(it.role) }),
            ),
        ),
        Axis(
            "points",
            listOf(
                Level("", { it.edited(points = pointSpecs(0, semanticRole(it.role))) }, { it.points.isEmpty() }),
                Level("pt1", { it.edited(points = pointSpecs(1, semanticRole(it.role))) }, { it.points.size == 1 }),
                Level("pt4", { it.edited(points = pointSpecs(4, semanticRole(it.role))) }, { it.points.size >= 4 }),
            ),
        ),
        Axis(
            "tracker",
            listOf(
                Level("", { it.edited(trackerIcon = false) }, { !it.trackerIcon }),
                Level("tracker", { it.edited(trackerIcon = true) }, { it.trackerIcon }),
            ),
        ),
        Axis(
            "styled",
            listOf(
                Level("", { it.edited(styledByProgress = false) }, { !it.styledByProgress }),
                Level("styled", { it.edited(styledByProgress = true) }, { it.styledByProgress }),
            ),
        ),
        Axis(
            "actions",
            listOf(
                Level("", { it.edited(actionCount = 0) }, { it.actionCount == 0 }),
                Level("act3", { it.edited(actionCount = 3) }, { it.actionCount == 3 }),
            ),
        ),
        Axis(
            "chip",
            listOf(
                Level("", { it.edited(chronometer = ChronometerMode.Off, shortCriticalText = "") }, { chipToken(it).isEmpty() }),
                Level("time", { it.edited(chronometer = ChronometerMode.CountUp, shortCriticalText = "") }, { chipToken(it) == "time" }),
                Level("chip", { it.edited(chronometer = ChronometerMode.Off, shortCriticalText = CHIP_SHORT) }, { chipToken(it) == "chip" }),
                Level(
                    "chiplong",
                    { it.edited(chronometer = ChronometerMode.Off, shortCriticalText = CHIP_TOO_LONG) },
                    { chipToken(it) == "chiplong" },
                ),
            ),
        ),
    )

    private fun progressBase(): LabParams {
        var params = LabParams.of(TemplateKind.Progress)
        for (field in progressAxes) {
            params = field.levels.first().apply(params)
        }
        return params
    }

    private fun progressEach(): List<Scenario> {
        val base = progressBase()
        val scenarios = mutableListOf(scenario(progressId(base), base))
        for (field in progressAxes) {
            for (level in field.levels) {
                if (level.token.isEmpty()) continue
                val params = level.apply(base)
                scenarios += scenario(progressId(params), params)
            }
        }
        return scenarios
    }

    private fun progressPairwise(): List<Scenario> {
        return Pairwise.cover(progressFactors()).map { row ->
            var params = LabParams.of(TemplateKind.Progress)
            for (field in progressAxes) {
                val key = row.getValue(field.name)
                val level = field.levels.first { it.token.ifEmpty { DEFAULT } == key }
                params = level.apply(params)
            }
            scenario(progressId(params), params)
        }
    }

    private fun progressEdges(): List<Scenario> {
        val base = progressBase()
        return listOf(
            scenario(
                "PROG-edge-many",
                base.edited(
                    segments = segmentSpecs(12, semantic = false),
                    points = pointSpecs(4, semantic = false),
                ),
            ),
            scenario(
                "PROG-edge-ar",
                base.edited(title = ARABIC_TITLE, text = ARABIC_TEXT),
            ),
            scenario(
                "PROG-edge-hi",
                base.edited(title = HINDI_TITLE, text = HINDI_TEXT),
            ),
            make(
                "PROG-edge-long",
                TemplateKind.Progress,
                base.edited(title = LONG_TITLE, actionCount = 3),
                ExtraStyle.None,
                listOf(LONG_ACTION, LONG_ACTION, LONG_ACTION),
            ),
        )
    }

    private fun progressId(params: LabParams): String {
        val tokens = mutableListOf(prefix(TemplateKind.Progress))
        for (field in progressAxes) {
            val token = field.levels.firstOrNull { it.matches(params) }?.token
            if (token == null) tokens += field.name + "X" else if (token.isNotEmpty()) tokens += token
        }
        return tokens.joinToString("-")
    }

    private fun semanticRole(role: String): Boolean = role.lowercase() in SEMANTIC_ROLES

    private fun colorSegments(params: LabParams, semantic: Boolean): LabParams {
        val count = params.segments.size.coerceAtLeast(1)
        return params.edited(
            role = if (semantic) "danger" else "",
            segments = segmentSpecs(count, semantic),
        )
    }

    private fun segmentSpecs(count: Int, semantic: Boolean): List<SegmentSpec> {
        val n = count.coerceAtLeast(1)
        val base = 100 / n
        val extra = 100 - base * n
        return List(n) { index ->
            SegmentSpec(
                length = (base + if (index == 0) extra else 0).coerceAtLeast(1),
                color = if (semantic) 0 else appColors[index % appColors.size],
            )
        }
    }

    private fun pointSpecs(count: Int, semantic: Boolean): List<PointSpec> {
        val positions = when {
            count <= 0 -> emptyList()
            count == 1 -> listOf(50)
            else -> listOf(20, 40, 60, 80)
        }
        return positions.mapIndexed { index, position ->
            PointSpec(position, if (semantic) 0 else appColors[index % appColors.size])
        }
    }

    private fun chipToken(params: LabParams): String = when {
        params.shortCriticalText == CHIP_TOO_LONG -> "chiplong"
        params.shortCriticalText.isNotEmpty() -> "chip"
        params.chronometer != ChronometerMode.Off -> "time"
        else -> ""
    }

    private val metricAxes = listOf(
        Axis(
            "count",
            listOf(
                Level("", { it.edited(metrics = freshMetrics(1)) }, { it.metrics.size <= 1 }),
                Level("m2", { it.edited(metrics = freshMetrics(2)) }, { it.metrics.size == 2 }),
                Level("m3", { it.edited(metrics = freshMetrics(3)) }, { it.metrics.size >= 3 }),
            ),
        ),
        Axis(
            "unit",
            listOf(
                Level("", { mapMetrics(it) { metric -> metric.copy(unit = "") } }, { it.metrics.all { metric -> metric.unit.isEmpty() } }),
                Level("unit", { mapMetrics(it) { metric -> metric.copy(unit = UNIT) } }, { it.metrics.isNotEmpty() && it.metrics.all { metric -> metric.unit == UNIT } }),
            ),
        ),
        Axis(
            "value",
            listOf(
                Level("", { mapMetrics(it) { metric -> metric.copy(value = SHORT_VALUE) } }, { it.metrics.all { metric -> metric.value == SHORT_VALUE } }),
                Level("long", { mapMetrics(it) { metric -> metric.copy(value = LONG_VALUE) } }, { it.metrics.isNotEmpty() && it.metrics.all { metric -> metric.value == LONG_VALUE } }),
            ),
        ),
        Axis(
            "label",
            listOf(
                Level("", { labelMetrics(it, METRIC_LABELS) }, { defaultMetricLabels(it) }),
                Level("nolabel", { labelMetrics(it, List(3) { "" }) }, { it.metrics.isNotEmpty() && it.metrics.all { metric -> metric.label.isBlank() } }),
            ),
        ),
        Axis(
            "critical",
            listOf(
                Level("", { mapMetrics(it) { metric -> metric.copy(critical = false) } }, { it.metrics.none { metric -> metric.critical } }),
                Level("crit", { markCritical(it) }, { it.metrics.firstOrNull()?.critical == true }),
            ),
        ),
        Axis(
            "chip",
            listOf(
                Level("", { it.edited(shortCriticalText = "") }, { it.shortCriticalText.isEmpty() }),
                Level("chip", { it.edited(shortCriticalText = CHIP_SHORT) }, { it.shortCriticalText.isNotEmpty() }),
            ),
        ),
        Axis(
            "role",
            listOf(
                Level("", { paintRole(it, "") }, { it.role.isEmpty() && it.metrics.all { metric -> metric.role.isEmpty() } }),
                Level("safe", { paintRole(it, "safe") }, { it.role == "safe" && it.metrics.all { metric -> metric.role == "safe" } }),
                Level("caution", { paintRole(it, "caution") }, { it.role == "caution" && it.metrics.all { metric -> metric.role == "caution" } }),
                Level("danger", { paintRole(it, "danger") }, { it.role == "danger" && it.metrics.all { metric -> metric.role == "danger" } }),
                Level("info", { paintRole(it, "info") }, { it.role == "info" && it.metrics.all { metric -> metric.role == "info" } }),
            ),
        ),
    )

    private fun metricSmoke(): List<Scenario> = listOf(
        scenario(metricId(metricBase()), metricBase()),
        scenario("MET-show", metricShowcase()),
        scenario(
            "MET-half",
            LabParams.of(TemplateKind.Metric).edited(
                title = "Ride",
                text = "2.4 km left",
                metrics = listOf(
                    MetricSpec(label = "ETA", value = "12", unit = "min", critical = true, role = "caution"),
                    MetricSpec(label = "Left", value = "2.4", unit = "km", role = "info"),
                ),
            ),
        ),
        scenario(
            "MET-one",
            LabParams.of(TemplateKind.Metric).edited(
                title = "Heart rate",
                text = "Resting",
                metrics = listOf(
                    MetricSpec(label = "Heart", value = "62", unit = "bpm", critical = true, role = "safe"),
                ),
            ),
        ),
        scenario(
            "MET-colors",
            LabParams.of(TemplateKind.Metric).edited(
                title = "Workout",
                text = "Live",
                metrics = listOf(
                    MetricSpec(label = "Safe", value = "82", unit = "bpm", role = "safe"),
                    MetricSpec(label = "Care", value = "128", unit = "bpm", critical = true, role = "caution"),
                    MetricSpec(label = "Risk", value = "166", unit = "bpm", role = "danger"),
                ),
            ),
        ),
    )

    private fun metricShowcase(): LabParams = LabParams.of(TemplateKind.Metric).edited(
        title = "Morning run",
        text = "On track",
        shortCriticalText = "",
        animate = AnimateSpec(metrics = true),
        metrics = listOf(
            MetricSpec(label = "Heart", value = "142", unit = "bpm", critical = true, role = "danger"),
            MetricSpec(label = "Pace", value = "5:40", unit = "/km", role = "safe"),
            MetricSpec(label = "Dist", value = "4.2", unit = "km", role = "info"),
        ),
    )

    private fun metricBase(): LabParams {
        var params = LabParams.of(TemplateKind.Metric)
        for (field in metricAxes) {
            params = field.levels.first().apply(params)
        }
        return params
    }

    private fun metricEach(): List<Scenario> {
        val base = metricBase()
        val scenarios = mutableListOf(scenario(metricId(base), base))
        for (field in metricAxes) {
            for (level in field.levels) {
                if (level.token.isEmpty()) continue
                val params = level.apply(base)
                scenarios += scenario(metricId(params), params)
            }
        }
        return scenarios
    }

    private fun metricPairwise(): List<Scenario> {
        return Pairwise.cover(metricFactors()).map { row ->
            var params = LabParams.of(TemplateKind.Metric)
            for (field in metricAxes) {
                val key = row.getValue(field.name)
                val level = field.levels.first { it.token.ifEmpty { DEFAULT } == key }
                params = level.apply(params)
            }
            scenario(metricId(params), params)
        }
    }

    private fun metricEdges(): List<Scenario> {
        val base = metricBase()
        val critical = base.edited(metrics = base.metrics.mapIndexed { index, metric -> metric.copy(critical = index == 0) })
        val longMetrics = List(3) { index ->
            MetricSpec(label = METRIC_LABELS[index], value = LONG_VALUE, unit = UNIT)
        }
        val hindi = List(3) { index ->
            MetricSpec(label = HINDI_LABELS[index], value = SHORT_VALUE)
        }
        return listOf(
            scenario("MET-edge-crit", critical, CHIP_EXPECT),
            scenario("MET-edge-long", base.edited(metrics = longMetrics)),
            scenario("MET-edge-hi", base.edited(metrics = hindi)),
        )
    }

    private fun metricId(params: LabParams): String {
        val tokens = mutableListOf(prefix(TemplateKind.Metric))
        for (field in metricAxes) {
            val token = field.levels.firstOrNull { it.matches(params) }?.token
            if (token == null) tokens += field.name + "X" else if (token.isNotEmpty()) tokens += token
        }
        return tokens.joinToString("-")
    }

    private fun metricColorSet(): List<Scenario> {
        val each = metricEach()
        val roles = listOf("MET-safe", "MET-caution", "MET-danger", "MET-info", "MET")
        return roles.map { id -> each.first { it.id == id } }
    }

    private fun progressColors(): List<Scenario> {
        val base = progressBase()
        val roles = listOf("safe", "caution", "danger", "info").map { role ->
            scenario(
                "PROG-color-$role",
                base.edited(role = role, segments = segmentSpecs(1, semantic = true)),
            )
        }
        return roles + scenario("PROG-color-app", base)
    }

    private fun freshMetrics(count: Int): List<MetricSpec> =
        List(count.coerceIn(1, 3)) { index ->
            MetricSpec(label = METRIC_LABELS[index], value = SHORT_VALUE)
        }

    private fun mapMetrics(params: LabParams, block: (MetricSpec) -> MetricSpec): LabParams {
        val metrics = params.metrics.ifEmpty { freshMetrics(1) }
        return params.edited(metrics = metrics.map(block))
    }

    private fun labelMetrics(params: LabParams, labels: List<String>): LabParams {
        val metrics = params.metrics.ifEmpty { freshMetrics(1) }
        return params.edited(metrics = metrics.mapIndexed { index, metric ->
            metric.copy(label = labels.getOrElse(index) { "" })
        })
    }

    private fun defaultMetricLabels(params: LabParams): Boolean {
        if (params.metrics.isEmpty()) return true
        return params.metrics.map { it.label } == METRIC_LABELS.take(params.metrics.size)
    }

    private fun markCritical(params: LabParams): LabParams {
        val metrics = params.metrics.ifEmpty { freshMetrics(1) }
        return params.edited(metrics = metrics.mapIndexed { index, metric ->
            metric.copy(critical = index == 0)
        })
    }

    private fun paintRole(params: LabParams, role: String): LabParams {
        return mapMetrics(params) { metric -> metric.copy(role = role) }.edited(role = role)
    }

    private fun each(template: TemplateKind): List<Scenario> {
        val base = LabParams.of(template)
        val scenarios = mutableListOf(make(idOf(template, base), template, base, ExtraStyle.None, null))
        for (field in axes) {
            for (level in field.levels) {
                if (level.token.isEmpty()) continue
                val params = level.apply(base)
                scenarios += make(idOf(template, params), template, params, ExtraStyle.None, null)
            }
        }
        return scenarios
    }

    private fun pairwise(template: TemplateKind): List<Scenario> {
        return Pairwise.cover(factors()).map { row ->
            var params = LabParams.of(template)
            for (field in axes) {
                val key = row.getValue(field.name)
                val level = field.levels.first { it.token.ifEmpty { DEFAULT } == key }
                params = level.apply(params)
            }
            make(idOf(template, params), template, params, ExtraStyle.None, null)
        }
    }

    private fun edges(template: TemplateKind): List<Scenario> {
        val prefix = prefix(template)
        val base = LabParams.of(template)
        return listOf(
            make("$prefix-edge-max", template, base.edited(title = maxText, text = maxText), ExtraStyle.None, null),
            make("$prefix-edge-notitle", template, base.edited(title = ""), ExtraStyle.None, null),
            make(
                "$prefix-edge-actions",
                template,
                base.edited(actionCount = 3),
                ExtraStyle.None,
                listOf(LONG_ACTION, LONG_ACTION, LONG_ACTION),
            ),
            make(
                "$prefix-edge-chip",
                template,
                base.edited(shortCriticalText = CHIP_TOO_LONG),
                ExtraStyle.None,
                null,
            ),
            make(
                "$prefix-edge-ar",
                template,
                base.edited(title = ARABIC_TITLE, text = ARABIC_TEXT),
                ExtraStyle.None,
                null,
            ),
            make(
                "$prefix-edge-hi",
                template,
                base.edited(title = HINDI_TITLE, text = HINDI_TEXT),
                ExtraStyle.None,
                null,
            ),
        )
    }

    private fun must(
        id: String,
        template: TemplateKind,
        params: LabParams,
        extra: ExtraStyle,
    ): Scenario = make(id, template, params, extra, actionLabels = null)

    private fun make(
        id: String,
        template: TemplateKind,
        params: LabParams,
        extra: ExtraStyle,
        actionLabels: List<String>?,
        detail: String? = null,
    ): Scenario = Scenario(
        id = id,
        template = template,
        params = params,
        expectedPromoted = expectsPromotion(params, extra),
        extra = extra,
        actionLabels = actionLabels,
        detail = detail,
    )

    /**
     * Mirrors Notification.hasPromotableCharacteristics for what this app actually posts.
     * Call and Metric still have a title when the title field is blank, because the factory
     * fills a person name or metric label. A long chip string does not block promotion.
     */
    fun expectsPromotion(params: LabParams, extra: ExtraStyle): Boolean {
        if (extra != ExtraStyle.None) return false
        if (!params.requestPromotedOngoing || !params.ongoing) return false
        if (params.title.isBlank() &&
            params.kind != TemplateKind.Call &&
            params.kind != TemplateKind.Metric
        ) {
            return false
        }
        return params.kind == TemplateKind.Standard ||
            params.kind == TemplateKind.BigText ||
            params.kind == TemplateKind.Call ||
            params.kind == TemplateKind.Progress ||
            params.kind == TemplateKind.Metric
    }

    fun prefix(template: TemplateKind): String = when (template) {
        TemplateKind.Standard -> "STD"
        TemplateKind.BigText -> "BIG"
        TemplateKind.Call -> "CALL"
        TemplateKind.Progress -> "PROG"
        TemplateKind.Metric -> "MET"
    }

    private fun axis(name: String, vararg levels: Level): Axis = Axis(name, levels.toList())

    private fun <T> level(
        token: String,
        value: T,
        setField: LabParams.(T) -> LabParams,
    ): Level = Level(
        token = token,
        apply = { params -> params.setField(value) },
        matches = { params -> params.setField(value).sameFields(params) },
    )

    private const val DEFAULT = "default"

    private val SEMANTIC_ROLES = setOf("info", "safe", "caution", "danger")
}

private data class Axis(
    val name: String,
    val levels: List<Level>,
)

private data class Level(
    val token: String,
    val apply: (LabParams) -> LabParams,
    val matches: (LabParams) -> Boolean,
)

private fun LabParams.sameFields(other: LabParams): Boolean {
    return title == other.title &&
        text == other.text &&
        subText == other.subText &&
        shortCriticalText == other.shortCriticalText &&
        ongoing == other.ongoing &&
        requestPromotedOngoing == other.requestPromotedOngoing &&
        color == other.color &&
        actionCount == other.actionCount &&
        chronometer == other.chronometer &&
        kind == other.kind
}

private fun LabParams.copy(
    title: String = this.title,
    text: String = this.text,
    subText: String = this.subText,
    shortCriticalText: String = this.shortCriticalText,
): LabParams = edited(
    title = title,
    text = text,
    subText = subText,
    shortCriticalText = shortCriticalText,
)

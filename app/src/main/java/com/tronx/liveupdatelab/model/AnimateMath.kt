package com.tronx.liveupdatelab.model

import kotlinx.serialization.Serializable

@Serializable
data class AnimateSpec(
    val progress: Boolean = false,
    val chronometer: Boolean = false,
    val metrics: Boolean = false,
    val text: Boolean = false,
    val step: Int = 10,
    val intervalMs: Long = 2_000,
) {
    val enabled: Boolean
        get() = progress || chronometer || metrics || text
}

object AnimateMath {
    const val MAX_PROGRESS = 100

    /**
     * Clamps [current] into 0..[max]. A positive step that would pass [max] wraps to 0.
     * A negative step stops at 0. A zero step leaves the clamped value in place.
     */
    fun nextProgress(current: Int, step: Int, max: Int = MAX_PROGRESS): Int {
        val limit = max.coerceAtLeast(0)
        val start = current.coerceIn(0, limit)
        if (step == 0 || limit == 0) return start
        val next = start + step
        return when {
            next > limit -> 0
            next < 0 -> 0
            else -> next
        }
    }

    fun nextText(base: String, tick: Int): String = "$base $tick"

    /**
     * Steps each reading up by one unit. A clock (`5:40`) gains one second, a decimal
     * (`4.2`) gains one in the last place, and a whole number gains 1.
     * The critical reading stays put when another reading can move, so the chip does not flicker.
     */
    fun stepMetrics(
        metrics: List<MetricSpec>,
        label: String = "Value",
        value: String = "0",
    ): List<MetricSpec> {
        val source = metrics.ifEmpty {
            listOf(MetricSpec(label = label.ifBlank { "Value" }, value = value.ifBlank { "0" }, critical = true))
        }
        val holdCritical = source.any { !it.critical }
        return source.map { item ->
            if (holdCritical && item.critical) item else item.copy(value = stepValue(item.value))
        }
    }

    fun stepValue(raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return "1"
        stepClock(text)?.let { return it }
        stepDecimal(text)?.let { return it }
        text.toLongOrNull()?.let { return (it + 1).toString() }
        return if (text.endsWith(" ·")) text.removeSuffix(" ·") else "$text ·"
    }

    private fun stepClock(text: String): String? {
        val match = CLOCK.matchEntire(text) ?: return null
        val minutes = match.groupValues[1].toIntOrNull() ?: return null
        val seconds = match.groupValues[2].toIntOrNull() ?: return null
        val next = minutes * 60 + seconds + 1
        return "${next / 60}:${(next % 60).toString().padStart(2, '0')}"
    }

    private fun stepDecimal(text: String): String? {
        val match = DECIMAL.matchEntire(text) ?: return null
        val sign = match.groupValues[1]
        val whole = match.groupValues[2]
        val fraction = match.groupValues[3]
        val combined = (whole + fraction).toLongOrNull() ?: return null
        val digits = (combined + 1).toString().padStart(fraction.length + 1, '0')
        val split = digits.length - fraction.length
        return sign + digits.substring(0, split) + "." + digits.substring(split)
    }

    private val CLOCK = Regex("""^(\d+):(\d{2})$""")
    private val DECIMAL = Regex("""^(-?)(\d+)\.(\d+)$""")
}

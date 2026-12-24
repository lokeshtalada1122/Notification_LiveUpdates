package com.tronx.liveupdatelab.model

import kotlinx.serialization.Serializable

@Serializable
data class SegmentSpec(
    val length: Int = 34,
    val color: Int = LabParams.COLOR_BLUE,
)

@Serializable
data class PointSpec(
    val position: Int = 50,
    val color: Int = LabParams.COLOR_RED,
)

@Serializable
data class MetricSpec(
    val label: String = "Steps",
    val value: String = "1200",
    val unit: String = "",
    val critical: Boolean = false,
    val role: String = "",
)

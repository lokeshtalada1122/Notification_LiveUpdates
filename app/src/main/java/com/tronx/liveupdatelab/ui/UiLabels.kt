package com.tronx.liveupdatelab.ui

import com.tronx.liveupdatelab.gen.Coverage
import com.tronx.liveupdatelab.model.ChronometerMode
import com.tronx.liveupdatelab.model.TemplateKind

internal fun TemplateKind.plain(): String = when (this) {
    TemplateKind.Standard -> "Standard"
    TemplateKind.BigText -> "Big text"
    TemplateKind.Call -> "Call"
    TemplateKind.Progress -> "Progress"
    TemplateKind.Metric -> "Metrics"
}

internal fun ChronometerMode.plain(): String = when (this) {
    ChronometerMode.Off -> "Off"
    ChronometerMode.CountUp -> "Count up"
    ChronometerMode.CountDown -> "Count down"
}

internal fun Coverage.plain(): String = when (this) {
    Coverage.Smoke -> "Quick"
    Coverage.Full -> "Full"
}

internal fun templatePlain(name: String): String =
    TemplateKind.entries.find { it.name == name }?.plain() ?: name

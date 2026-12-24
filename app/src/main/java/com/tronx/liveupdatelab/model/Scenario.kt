package com.tronx.liveupdatelab.model

data class Scenario(
    val id: String,
    val template: TemplateKind,
    val params: LabParams,
    val expectedPromoted: Boolean,
    val extra: ExtraStyle = ExtraStyle.None,
    val actionLabels: List<String>? = null,
    val detail: String? = null,
)

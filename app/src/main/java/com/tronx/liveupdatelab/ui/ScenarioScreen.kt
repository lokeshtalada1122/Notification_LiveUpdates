package com.tronx.liveupdatelab.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tronx.liveupdatelab.gen.Coverage
import com.tronx.liveupdatelab.gen.ScenarioCatalog
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.Scenario
import com.tronx.liveupdatelab.model.TemplateKind
import com.tronx.liveupdatelab.notify.NotificationFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("UNUSED_PARAMETER")
fun ScenarioScreen(
    onEdit: (LabParams) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var coverage by remember { mutableStateOf(Coverage.Smoke) }
    var delaySec by remember { mutableFloatStateOf(1f) }
    var showOptions by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<Map<String, NotificationFactory.PostStatus>>(emptyMap()) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var openGroups by remember { mutableStateOf(setOf<String>()) }
    var running by remember { mutableStateOf(false) }
    var runIndex by remember { mutableIntStateOf(0) }
    var runTotal by remember { mutableIntStateOf(0) }
    var postJob by remember { mutableStateOf<Job?>(null) }

    val groups = remember(coverage) {
        TemplateKind.entries.map { kind ->
            val listed = ScenarioCatalog.list(kind, coverage)
            val extra = if (coverage == Coverage.Full) {
                ScenarioCatalog.compliance().filter { it.template == kind }
            } else {
                emptyList()
            }
            kind to (listed + extra).distinctBy { it.id }
        }
    }
    val mustNot = remember { ScenarioCatalog.mustNot() }
    val byId = remember(groups) {
        (groups.flatMap { it.second } + mustNot).associateBy { it.id }
    }

    fun postOne(scenario: Scenario) {
        val status = NotificationFactory.post(
            context,
            scenario.params,
            NotificationFactory.notificationIdFor(scenario.id),
            scenario.extra,
            scenario.actionLabels,
            scenario.id,
        )
        results = results + (scenario.id to status)
    }

    fun runScenarios(list: List<Scenario>) {
        if (list.isEmpty() || running) return
        postJob?.cancel()
        postJob = scope.launch {
            running = true
            runTotal = list.size
            runIndex = 0
            try {
                list.forEachIndexed { index, scenario ->
                    postOne(scenario)
                    runIndex = index + 1
                    if (index < list.lastIndex) delay((delaySec * 1000).toLong())
                }
            } finally {
                running = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { showOptions = true }) { Text("Run options") }
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(groups, key = { it.first.name }) { (kind, scenarios) ->
                GroupCard(
                    title = kind.plain(),
                    badge = scenarios.any { ScenarioCatalog.isNewIn17(it) },
                    count = scenarios.size,
                    coverageLabel = if (kind == TemplateKind.Progress || kind == TemplateKind.Metric) {
                        coverage.name
                    } else {
                        Coverage.Smoke.name
                    },
                    expanded = kind.name in openGroups,
                    onToggle = {
                        openGroups = if (kind.name in openGroups) openGroups - kind.name else openGroups + kind.name
                    },
                    onRunAll = { runScenarios(scenarios) },
                    runEnabled = !running && scenarios.isNotEmpty(),
                    scenarios = scenarios,
                    results = results,
                    selecting = selecting,
                    selected = selected,
                    onToggleSelected = { id ->
                        selected = if (id in selected) selected - id else selected + id
                    },
                    onPost = ::postOne,
                    onStartSelection = { id ->
                        selecting = true
                        selected = selected + id
                    },
                )
            }
            item(key = "must-not") {
                GroupCard(
                    title = "Should NOT be promoted",
                    badge = false,
                    count = mustNot.size,
                    coverageLabel = null,
                    explanation = "These should stay ordinary notifications. Android should not promote them.",
                    expanded = "must-not" in openGroups,
                    onToggle = {
                        openGroups = if ("must-not" in openGroups) openGroups - "must-not" else openGroups + "must-not"
                    },
                    onRunAll = { runScenarios(mustNot) },
                    runEnabled = !running && mustNot.isNotEmpty(),
                    scenarios = mustNot,
                    results = results,
                    selecting = selecting,
                    selected = selected,
                    onToggleSelected = { id ->
                        selected = if (id in selected) selected - id else selected + id
                    },
                    onPost = ::postOne,
                    onStartSelection = { id ->
                        selecting = true
                        selected = selected + id
                    },
                )
            }
        }
        if (running) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("$runIndex / $runTotal", style = MaterialTheme.typography.titleSmall)
                LinearProgressIndicator(
                    progress = { if (runTotal == 0) 0f else runIndex / runTotal.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { postJob?.cancel() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Stop") }
            }
        }
        if (selecting) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val chosen = selected.mapNotNull { byId[it] }
                        runScenarios(chosen)
                    },
                    enabled = !running && selected.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) { Text("Post selected") }
                OutlinedButton(
                    onClick = {
                        selecting = false
                        selected = emptySet()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Clear") }
            }
        }
    }

    if (showOptions) {
        ModalBottomSheet(onDismissRequest = { showOptions = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Run options", style = MaterialTheme.typography.titleMedium)
                Text("Pause ${"%.1f".format(delaySec)} s between posts")
                Slider(
                    value = delaySec,
                    onValueChange = { delaySec = it },
                    valueRange = 0.5f..5f,
                    steps = 8,
                )
                Text("Coverage")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Coverage.entries.forEach { item ->
                        FilterChip(
                            selected = coverage == item,
                            onClick = { coverage = item },
                            label = { Text(item.name) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupCard(
    title: String,
    badge: Boolean,
    count: Int,
    coverageLabel: String?,
    explanation: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRunAll: () -> Unit,
    runEnabled: Boolean,
    scenarios: List<Scenario>,
    results: Map<String, NotificationFactory.PostStatus>,
    selecting: Boolean,
    selected: Set<String>,
    onToggleSelected: (String) -> Unit,
    onPost: (Scenario) -> Unit,
    onStartSelection: (String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .combinedClickable(onClick = onToggle, onLongClick = onToggle),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        if (badge) {
                            Text(
                                "NEW in 17",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    Text(
                        "$count scenarios" + (coverageLabel?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (explanation != null) {
                        Text(explanation, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(onClick = onRunAll, enabled = runEnabled) { Text("Run all") }
            }
            if (expanded) {
                scenarios.forEach { scenario ->
                    ScenarioLine(
                        scenario = scenario,
                        status = results[scenario.id],
                        selecting = selecting,
                        checked = scenario.id in selected,
                        onChecked = { onToggleSelected(scenario.id) },
                        onPost = { onPost(scenario) },
                        onLongPress = { onStartSelection(scenario.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenarioLine(
    scenario: Scenario,
    status: NotificationFactory.PostStatus?,
    selecting: Boolean,
    checked: Boolean,
    onChecked: () -> Unit,
    onPost: () -> Unit,
    onLongPress: () -> Unit,
) {
    val result = when {
        status == null -> "Not run"
        status.promoted == true -> "✓"
        else -> "✗"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (selecting) onChecked() else onPost() },
                onLongClick = onLongPress,
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Checkbox(checked = checked, onCheckedChange = { onChecked() })
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(readableName(scenario), style = MaterialTheme.typography.bodyLarge)
            Text(scenario.id, style = MaterialTheme.typography.bodySmall)
        }
        Text(result, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun readableName(scenario: Scenario): String {
    specialNames[scenario.id]?.let { return it }
    val parts = scenario.id.split('-')
    val body = if (parts.first() in prefixes) parts.drop(1) else parts
    if (body.isEmpty()) return scenario.template.plain()
    return body.joinToString(", ") { token -> words[token] ?: token.replaceFirstChar { it.uppercase() } }
}

private val prefixes = setOf("STD", "BIG", "CALL", "PROG", "MET", "CDD")

private val specialNames = mapOf(
    "NOPIC" to "Big picture",
    "NOMED" to "Media",
    "NOMSG" to "Messaging",
    "NOCV" to "Custom view",
    "NOONG" to "Not ongoing",
    "NOGRP" to "Group summary",
    "CDD-PROG" to "All progress fields",
    "CDD-MET" to "All metric fields",
    "MET-show" to "Best look",
    "MET-half" to "Two readings",
    "MET-one" to "One reading",
    "MET-colors" to "Mixed colors",
)

private val words = mapOf(
    "act3" to "3 buttons",
    "chip" to "Chip text",
    "chiplong" to "Long chip text",
    "time" to "Timer",
    "notitle" to "No title",
    "noreq" to "Promotion off",
    "short" to "Short text",
    "long" to "Long text",
    "max" to "Maximum text",
    "hi" to "Hindi",
    "ar" to "Arabic",
    "in" to "Incoming",
    "on" to "Ongoing",
    "scr" to "Screening",
    "icon" to "Icon only",
    "ver" to "Verified",
    "ind" to "Indeterminate",
    "p0" to "Empty bar",
    "p100" to "Full bar",
    "seg3" to "3 sections",
    "segmany" to "Many sections",
    "sem" to "Semantic color",
    "pt1" to "1 marker",
    "pt4" to "4 markers",
    "tracker" to "Tracker icon",
    "styled" to "Styled by progress",
    "m2" to "2 numbers",
    "m3" to "3 numbers",
    "unit" to "With units",
    "nolabel" to "No name",
    "crit" to "Critical number",
    "safe" to "Safe",
    "caution" to "Caution",
    "danger" to "Danger",
    "info" to "Info",
    "edge" to "Edge",
    "many" to "Many sections",
    "color" to "Color",
    "app" to "App colors",
)

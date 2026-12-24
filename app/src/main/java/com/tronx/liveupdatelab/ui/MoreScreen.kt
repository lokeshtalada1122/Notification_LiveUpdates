package com.tronx.liveupdatelab.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tronx.liveupdatelab.LabApp
import com.tronx.liveupdatelab.data.ResultEntity
import com.tronx.liveupdatelab.data.ResultsLog
import com.tronx.liveupdatelab.model.LabParams
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MoreSection { Presets, Results, Help }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    onEdit: (LabParams) -> Unit,
    onGoToPost: () -> Unit,
    onGoToTests: () -> Unit,
    onShowIntro: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    var section by remember { mutableStateOf(MoreSection.Presets) }
    Column(Modifier.fillMaxSize()) {
        FlowRow(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MoreSection.entries.forEach { item ->
                FilterChip(
                    selected = section == item,
                    onClick = { section = item },
                    label = {
                        Text(
                            when (item) {
                                MoreSection.Presets -> "Presets"
                                MoreSection.Results -> "Results"
                                MoreSection.Help -> "Help"
                            },
                        )
                    },
                )
            }
        }
        when (section) {
            MoreSection.Presets -> PresetsTab(
                onEdit = onEdit,
                onGoToPost = onGoToPost,
                modifier = Modifier.weight(1f),
            )
            MoreSection.Results -> ResultsPane(Modifier.weight(1f), onGoToTests = onGoToTests)
            MoreSection.Help -> HelpPane(
                Modifier.weight(1f).padding(horizontal = 16.dp),
                onShowIntro = onShowIntro,
                onOpenSetup = onOpenSetup,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultsPane(modifier: Modifier = Modifier, onGoToTests: () -> Unit) {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<ResultEntity>>(emptyList()) }
    var tick by remember { mutableIntStateOf(0) }
    var passOnly by remember { mutableStateOf(false) }
    var failOnly by remember { mutableStateOf(false) }
    var template by remember { mutableStateOf<String?>(null) }
    var exportedPath by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tick) {
        val app = context.applicationContext as LabApp
        rows = app.database.results().all()
    }
    val templates = rows.map { it.template }.distinct()
    val shown = rows.filter { row ->
        val pass = row.actual != null && row.actual == row.expected
        val outcomeOk = when {
            passOnly -> pass
            failOnly -> !pass
            else -> true
        }
        outcomeOk && (template == null || row.template == template)
    }
    Column(modifier.padding(horizontal = 16.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = passOnly,
                onClick = {
                    passOnly = !passOnly
                    if (passOnly) failOnly = false
                },
                label = { Text("Pass") },
            )
            FilterChip(
                selected = failOnly,
                onClick = {
                    failOnly = !failOnly
                    if (failOnly) passOnly = false
                },
                label = { Text("Fail") },
            )
            templates.forEach { name ->
                FilterChip(
                    selected = template == name,
                    onClick = { template = if (template == name) null else name },
                    label = { Text(templatePlain(name)) },
                )
            }
        }
        Button(
            onClick = {
                ResultsLog.export(context)
                val dir = context.getExternalFilesDir(null)
                exportedPath = if (dir == null) null else File(dir, ResultsLog.FILE_NAME).absolutePath
            },
            modifier = Modifier.padding(vertical = 8.dp),
        ) { Text("Export CSV") }
        exportedPath?.let { path ->
            Text(path, style = MaterialTheme.typography.bodySmall)
        }
        when {
            rows.isEmpty() -> EmptyList(
                message = "No results yet – Go to Test sets",
                action = "Go to Test sets",
                onAction = onGoToTests,
                modifier = Modifier.weight(1f),
            )
            shown.isEmpty() -> EmptyList(
                message = "No matching runs – Clear filters",
                action = "Clear filters",
                onAction = {
                    passOnly = false
                    failOnly = false
                    template = null
                },
                modifier = Modifier.weight(1f),
            )
            else -> ResultsTable(shown, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ResultsTable(rows: List<ResultEntity>, modifier: Modifier = Modifier) {
    val clock = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .horizontalScroll(rememberScrollState()),
    ) {
        ResultsHeader()
        HorizontalDivider()
        rows.forEach { row ->
            val pass = row.actual != null && row.actual == row.expected
            Row(Modifier.padding(vertical = 6.dp)) {
                TableCell(clock.format(Date(row.timestamp)), 120.dp)
                TableCell(row.id, 140.dp)
                TableCell(if (row.expected) "Promoted" else "Not promoted", 120.dp)
                TableCell(
                    when (row.actual) {
                        null -> "—"
                        true -> "Promoted"
                        false -> "Not promoted"
                    },
                    120.dp,
                )
                TableCell(if (pass) "Pass" else "Fail", 72.dp)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun ResultsHeader() {
    Row(Modifier.padding(vertical = 6.dp)) {
        TableCell("Time", 120.dp, header = true)
        TableCell("Scenario", 140.dp, header = true)
        TableCell("Expected", 120.dp, header = true)
        TableCell("Actual", 120.dp, header = true)
        TableCell("Result", 72.dp, header = true)
    }
}

@Composable
private fun TableCell(text: String, width: androidx.compose.ui.unit.Dp, header: Boolean = false) {
    Text(
        text,
        modifier = Modifier.width(width).padding(end = 8.dp),
        style = if (header) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
        maxLines = 2,
    )
}

@Composable
private fun HelpPane(
    modifier: Modifier = Modifier,
    onShowIntro: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("What is a Live Update", style = MaterialTheme.typography.titleMedium)
        Text("A Live Update is a promoted ongoing notification. It can stay on the shade, the lock screen, and the always-on display.")
        Text("How to test", style = MaterialTheme.typography.titleMedium)
        Text("Post one notification from Post, or open Test sets and run a group. Then check Active for what is on screen and Results for pass or fail.")
        Text("adb commands", style = MaterialTheme.typography.titleMedium)
        val context = LocalContext.current
        adbCommands.forEach { command ->
            Column {
                Text(command, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { copyText(context, command) }) { Text("Copy") }
            }
        }
        TextButton(onClick = onShowIntro) { Text("Show intro") }
        TextButton(onClick = onOpenSetup) { Text("Open setup") }
    }
}

private val adbCommands = listOf(
    "adb shell am broadcast -a com.tronx.liveupdatelab.POST --es id PROG",
    "adb shell am broadcast -a com.tronx.liveupdatelab.POST --es ids \"PROG,MET\"",
    "adb shell am broadcast -a com.tronx.liveupdatelab.RUN --es mode pairwise --es template PROGRESS",
    "adb shell am broadcast -a com.tronx.liveupdatelab.CANCEL_ALL",
    "adb shell am broadcast -a com.tronx.liveupdatelab.ANIMATE --es id PROG --ez on true",
)

private fun copyText(context: android.content.Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("adb", text))
}

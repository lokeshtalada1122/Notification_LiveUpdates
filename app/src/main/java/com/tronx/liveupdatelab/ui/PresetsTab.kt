package com.tronx.liveupdatelab.ui

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.tronx.liveupdatelab.LabApp
import com.tronx.liveupdatelab.data.PresetEntity
import com.tronx.liveupdatelab.data.paramsOrNull
import com.tronx.liveupdatelab.data.save
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.PresetJson
import com.tronx.liveupdatelab.notify.NotificationFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PresetsTab(
    onEdit: (LabParams) -> Unit,
    onGoToPost: () -> Unit = {},
    onPosted: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as LabApp
    val dao = app.database.presets()
    val presets by dao.observe().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<Map<String, NotificationFactory.PostStatus>>(emptyMap()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var delaySec by remember { mutableFloatStateOf(1f) }
    var stagger by remember { mutableStateOf(false) }
    var posting by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf<PresetEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val shown = presets.filter { preset ->
        query.isBlank() || preset.name.contains(query, ignoreCase = true) ||
            preset.template.contains(query, ignoreCase = true)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
        }.getOrNull()
        if (text == null) {
            Toast.makeText(context, "Could not read that file", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        val decoded = PresetJson.decode(text)
        scope.launch {
            decoded.presets.forEach { stored -> dao.save(stored.name, stored.params) }
            if (decoded.skipped > 0) {
                Toast.makeText(
                    context,
                    "Skipped ${decoded.skipped} invalid preset(s)",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun postPreset(preset: PresetEntity) {
        val params = preset.paramsOrNull()
        if (params == null) {
            Toast.makeText(context, "Invalid preset", Toast.LENGTH_SHORT).show()
            return
        }
        results = results + (
            preset.name to NotificationFactory.post(
                context,
                params,
                NotificationFactory.notificationIdFor(preset.name),
                logId = preset.name,
            )
            )
        onPosted()
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search presets") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { sharePresets(context, presets) }) { Text("Export JSON") }
            TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }) {
                Text("Import")
            }
        }
        if (presets.isEmpty()) {
            EmptyList(
                message = "No presets yet – Go to Post",
                action = "Go to Post",
                onAction = onGoToPost,
                modifier = Modifier.weight(1f),
            )
        } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(shown, key = { it.rowId }) { preset ->
                val params = preset.paramsOrNull()
                val status = results[preset.name]
                val mismatch = status != null && params != null &&
                    status.promoted != expects(params)
                Card(
                    onClick = { postPreset(preset) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (mismatch) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Checkbox(
                                checked = preset.name in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + preset.name else selected - preset.name
                                },
                            )
                            Column {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        Text(templatePlain(preset.template), style = MaterialTheme.typography.bodySmall)
                        val actual = when {
                            status == null -> "Not posted yet"
                            status.error != null -> status.error
                            status.promoted == true -> "Promoted"
                            status.promoted == false -> "Not promoted"
                            else -> "Not in the active list"
                        }
                        Text(actual)
                        if (mismatch) Text("Does not match", color = MaterialTheme.colorScheme.error)
                        Row {
                            TextButton(onClick = { params?.let(onEdit) }, enabled = params != null) { Text("Edit") }
                            TextButton(onClick = {
                                scope.launch { dao.save(preset.name + " copy", params ?: return@launch) }
                            }, enabled = params != null) { Text("Duplicate") }
                            TextButton(onClick = {
                                rename = preset
                                renameText = preset.name
                            }) { Text("Rename") }
                            TextButton(onClick = { scope.launch { dao.delete(preset) } }) { Text("Delete") }
                            TextButton(onClick = {
                                params?.let { sharePresets(context, listOf(preset)) }
                            }) { Text("Export") }
                        }
                    }
                }
            }
        }
        Text("Pause ${"%.1f".format(delaySec)} s between posts")
        Slider(
            value = delaySec,
            onValueChange = { delaySec = it },
            valueRange = 0.5f..5f,
            steps = 8,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val chosen = presets.filter { it.name in selected }
                    scope.launch {
                        posting = true
                        try {
                            chosen.forEachIndexed { index, preset ->
                                postPreset(preset)
                                if (stagger && index < chosen.lastIndex) delay((delaySec * 1000).toLong())
                            }
                        } finally {
                            posting = false
                        }
                    }
                },
                enabled = !posting && selected.isNotEmpty(),
                modifier = Modifier.weight(1f),
            ) { Text(if (posting) "Posting…" else "Post selected") }
            FilterChip(
                selected = stagger,
                onClick = { stagger = !stagger },
                label = { Text("Pause between posts") },
            )
        }
        }
    }

    if (rename != null) {
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Rename preset") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val entity = rename ?: return@TextButton
                    val params = entity.paramsOrNull() ?: return@TextButton
                    val name = renameText.trim()
                    if (name.isEmpty()) return@TextButton
                    scope.launch {
                        dao.save(name, params)
                        if (name != entity.name) dao.delete(entity)
                        rename = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Cancel") } },
        )
    }
}

private fun expects(params: LabParams): Boolean =
    com.tronx.liveupdatelab.gen.ScenarioCatalog.expectsPromotion(
        params,
        com.tronx.liveupdatelab.model.ExtraStyle.None,
    )

private fun sharePresets(context: android.content.Context, presets: List<PresetEntity>) {
    val stored = presets.mapNotNull { entity ->
        val params = entity.paramsOrNull() ?: return@mapNotNull null
        PresetJson.Stored(name = entity.name, template = entity.template, params = params)
    }
    if (stored.isEmpty()) {
        Toast.makeText(context, "Nothing to export", Toast.LENGTH_SHORT).show()
        return
    }
    val text = if (stored.size == 1) PresetJson.encodeOne(stored.first()) else PresetJson.encodeAll(stored)
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val safeName = stored.first().name.replace(Regex("""[^\w .\-]"""), "_").ifBlank { "preset" }
    val file = File(dir, if (stored.size == 1) "$safeName.json" else "presets.json")
    file.writeText(text)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri("presets", uri)
    }
    context.startActivity(Intent.createChooser(send, "Share presets"))
}

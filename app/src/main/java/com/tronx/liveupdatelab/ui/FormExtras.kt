package com.tronx.liveupdatelab.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tronx.liveupdatelab.R
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.MetricSpec
import com.tronx.liveupdatelab.model.PointSpec
import com.tronx.liveupdatelab.model.SegmentSpec

private val semanticColors = listOf(
    "" to "None",
    "safe" to "Safe",
    "caution" to "Caution",
    "danger" to "Danger",
    "info" to "Info",
)

internal val colorChoices = listOf(
    "None" to LabParams.COLOR_NONE,
    "Blue" to LabParams.COLOR_BLUE,
    "Green" to LabParams.COLOR_GREEN,
    "Orange" to LabParams.COLOR_ORANGE,
    "Red" to LabParams.COLOR_RED,
)

@Composable
fun TextWithFills(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    @StringRes hint: Int,
    singleLine: Boolean = true,
    error: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
    )
    FieldNote(hint)
}

@Composable
internal fun FieldNote(@StringRes id: Int) {
    Text(
        stringResource(id),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
internal fun SectionLabel(label: String) {
    Text(label, style = MaterialTheme.typography.titleSmall)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorChips(selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        colorChoices.forEach { (name, color) ->
            FilterChip(
                selected = selected == color,
                onClick = { onSelect(color) },
                label = { Text(name) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimateFields(params: LabParams, onChange: (LabParams) -> Unit) {
    val spec = params.animate
    SectionLabel("Animation for this notification")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = spec.progress,
            onClick = { onChange(params.edited(animate = spec.copy(progress = !spec.progress))) },
            label = { Text("Progress") },
        )
        FilterChip(
            selected = spec.chronometer,
            onClick = { onChange(params.edited(animate = spec.copy(chronometer = !spec.chronometer))) },
            label = { Text("Timer") },
        )
        FilterChip(
            selected = spec.metrics,
            onClick = { onChange(params.edited(animate = spec.copy(metrics = !spec.metrics))) },
            label = { Text("Numbers") },
        )
        FilterChip(
            selected = spec.text,
            onClick = { onChange(params.edited(animate = spec.copy(text = !spec.text))) },
            label = { Text("Text") },
        )
    }
    SectionLabel("Progress step")
    OutlinedTextField(
        value = spec.step.toString(),
        onValueChange = { text ->
            val step = text.toIntOrNull() ?: return@OutlinedTextField
            onChange(params.edited(animate = params.animate.copy(step = step)))
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
    SectionLabel("Interval")
    OutlinedTextField(
        value = (spec.intervalMs / 1000).toString(),
        onValueChange = { text ->
            val seconds = text.toIntOrNull() ?: return@OutlinedTextField
            onChange(params.edited(animate = params.animate.copy(intervalMs = seconds.coerceAtLeast(1) * 1000L)))
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}

@Composable
fun ProgressFields(params: LabParams, onChange: (LabParams) -> Unit) {
    val max = params.segments.sumOf { it.length.coerceAtLeast(1) }.takeIf { params.segments.isNotEmpty() } ?: 100
    SectionLabel("Progress ${params.progress.coerceIn(0, max)} / $max")
    Slider(
        value = params.progress.toFloat().coerceIn(0f, max.toFloat()),
        onValueChange = { onChange(params.edited(progress = it.toInt())) },
        valueRange = 0f..max.toFloat(),
    )
    FieldNote(R.string.field_progress)
    IconToggle("Indeterminate", params.indeterminate, R.string.field_indeterminate) {
        onChange(params.edited(indeterminate = it))
    }
    SectionLabel("Sections")
    params.segments.forEachIndexed { index, segment ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = segment.length.toString(),
                    onValueChange = { text ->
                        val length = text.toIntOrNull() ?: return@OutlinedTextField
                        onChange(params.edited(segments = params.segments.replace(index, segment.copy(length = length.coerceAtLeast(1)))))
                    },
                    label = { Text("Length") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                TextButton(onClick = {
                    onChange(params.edited(segments = params.segments.filterIndexed { i, _ -> i != index }))
                }) { Text("Remove") }
            }
            FieldNote(R.string.field_segment_length)
            Text("Color")
            ColorChips(segment.color) { color ->
                onChange(params.edited(segments = params.segments.replace(index, segment.copy(color = color))))
            }
            FieldNote(R.string.field_segment_color)
        }
    }
    TextButton(onClick = {
        onChange(params.edited(segments = params.segments + SegmentSpec()))
    }) { Text("Add section") }

    SectionLabel("Markers")
    params.points.forEachIndexed { index, point ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = point.position.toString(),
                    onValueChange = { text ->
                        val position = text.toIntOrNull() ?: return@OutlinedTextField
                        onChange(params.edited(points = params.points.replace(index, point.copy(position = position.coerceAtLeast(1)))))
                    },
                    label = { Text("Position") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                TextButton(onClick = {
                    onChange(params.edited(points = params.points.filterIndexed { i, _ -> i != index }))
                }) { Text("Remove") }
            }
            FieldNote(R.string.field_point_position)
            Text("Color")
            ColorChips(point.color) { color ->
                onChange(params.edited(points = params.points.replace(index, point.copy(color = color))))
            }
            FieldNote(R.string.field_point_color)
        }
    }
    TextButton(onClick = {
        onChange(params.edited(points = params.points + PointSpec()))
    }) { Text("Add marker") }
    IconToggle("Tracker icon", params.trackerIcon, R.string.field_tracker_icon) {
        onChange(params.edited(trackerIcon = it))
    }
    IconToggle("Start icon", params.startIcon, R.string.field_start_icon) {
        onChange(params.edited(startIcon = it))
    }
    IconToggle("End icon", params.endIcon, R.string.field_end_icon) {
        onChange(params.edited(endIcon = it))
    }
    IconToggle("Styled by progress", params.styledByProgress, R.string.field_styled) {
        onChange(params.edited(styledByProgress = it))
    }
}

@Composable
private fun IconToggle(
    label: String,
    checked: Boolean,
    @StringRes hint: Int,
    onChecked: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onChecked)
        }
        FieldNote(hint)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetricFields(params: LabParams, onChange: (LabParams) -> Unit) {
    params.metrics.forEachIndexed { index, metric ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextWithFills(
                "Name",
                metric.label,
                { text ->
                    onChange(params.edited(metrics = params.metrics.replace(index, metric.copy(label = text))))
                },
                hint = R.string.field_metric_name,
                error = if (metric.label.isBlank()) "Add a name, or a placeholder will be used." else null,
            )
            TextWithFills(
                "Value",
                metric.value,
                { text ->
                    onChange(params.edited(metrics = params.metrics.replace(index, metric.copy(value = text))))
                },
                hint = R.string.field_metric_value,
            )
            TextWithFills(
                "Unit",
                metric.unit,
                { text ->
                    onChange(params.edited(metrics = params.metrics.replace(index, metric.copy(unit = text))))
                },
                hint = R.string.field_metric_unit,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionLabel("Color")
                NewIn17Badge()
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                semanticColors.forEach { (role, name) ->
                    FilterChip(
                        selected = metric.role == role,
                        onClick = {
                            onChange(params.edited(metrics = params.metrics.replace(index, metric.copy(role = role))))
                        },
                        label = { Text(name) },
                    )
                }
            }
            FieldNote(R.string.field_metric_color)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = metric.critical,
                    onClick = {
                        onChange(
                            params.edited(
                                metrics = params.metrics.mapIndexed { i, item ->
                                    item.copy(critical = i == index)
                                },
                            ),
                        )
                    },
                )
                Text("Critical", modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    onChange(params.edited(metrics = params.metrics.filterIndexed { i, _ -> i != index }))
                }) { Text("Remove") }
            }
            FieldNote(R.string.field_critical)
        }
    }
    if (params.metrics.size < 3) {
        TextButton(onClick = {
            val critical = params.metrics.none { it.critical }
            onChange(params.edited(metrics = params.metrics + MetricSpec(unit = "km", critical = critical)))
        }) { Text("Add number") }
    }
}

private fun <T> List<T>.replace(index: Int, value: T): List<T> =
    mapIndexed { i, item -> if (i == index) value else item }

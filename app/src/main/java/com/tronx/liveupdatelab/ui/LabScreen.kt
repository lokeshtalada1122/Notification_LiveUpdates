package com.tronx.liveupdatelab.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tronx.liveupdatelab.R
import com.tronx.liveupdatelab.gen.ScenarioCatalog
import com.tronx.liveupdatelab.model.AnimateMath
import com.tronx.liveupdatelab.model.AnimateSpec
import com.tronx.liveupdatelab.model.ChronometerMode
import com.tronx.liveupdatelab.model.ExtraStyle
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.MetricSpec
import com.tronx.liveupdatelab.model.SegmentSpec
import kotlinx.coroutines.delay
import com.tronx.liveupdatelab.model.TemplateKind
import com.tronx.liveupdatelab.notify.NotificationFactory
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabScreen(
    incoming: LabParams? = null,
    incomingNonce: Int = 0,
    updateId: Int? = null,
    onRegisterBack: ((() -> Unit)?) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var params by remember { mutableStateOf(formDefaults(TemplateKind.Standard)) }
    val drafts = remember { mutableStateMapOf<TemplateKind, LabParams>() }
    var step by remember { mutableIntStateOf(1) }
    var boundId by remember { mutableStateOf<Int?>(null) }
    var postedId by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(incomingNonce) {
        if (incoming != null) {
            params = incoming
            drafts[incoming.kind] = incoming
            step = 2
            boundId = updateId
        }
    }

    fun backToTypes() {
        drafts[params.kind] = params
        step = 1
    }

    BackHandler(enabled = step == 2, onBack = ::backToTypes)
    SideEffect {
        onRegisterBack(if (step == 2) ::backToTypes else null)
    }
    DisposableEffect(Unit) {
        onDispose { onRegisterBack(null) }
    }

    fun post(id: Int, logId: String) {
        val posting = forPost(params)
        val status = NotificationFactory.post(context, posting, id, logId = logId)
        postedId = id
        val message = if (status.promoted == true) {
            "Posted – Promoted ✓"
        } else {
            "Posted – Not promoted: ${notPromotedReason(posting, status)}"
        }
        scope.launch { snackbar.showSnackbar(message) }
    }

    if (step == 1) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Choose a type", style = MaterialTheme.typography.titleMedium)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(TemplateKind.entries, key = { it.name }) { kind ->
                    TypeCard(
                        kind = kind,
                        onClick = {
                            drafts[params.kind] = params
                            params = drafts[kind] ?: formDefaults(kind)
                            step = 2
                        },
                    )
                }
            }
        }
        return
    }

    val showsChip = params.kind != TemplateKind.Call
    val showsOngoing = params.kind != TemplateKind.Call
    val titleError = if (
        params.title.isBlank() &&
        params.kind != TemplateKind.Call &&
        params.kind != TemplateKind.Metric
    ) {
        "Add a title or this will not be promoted."
    } else {
        null
    }
    val promoteError = if (!params.requestPromotedOngoing) {
        "Turn this on or the notification will not be promoted."
    } else {
        null
    }
    val stayError = if (showsOngoing && !params.ongoing) {
        "Turn this on or the notification will not be promoted."
    } else {
        null
    }
    val chipError = if (showsChip && params.shortCriticalText.length > 7) {
        "Longer than 7 characters and may not fit in the status-bar chip."
    } else {
        null
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Fill details", style = MaterialTheme.typography.titleMedium)
                NotesCard(params.kind)
                TextButton(onClick = ::backToTypes) { Text("Choose a type") }
                TypeFields(
                    params = params,
                    titleError = titleError,
                    chipError = chipError,
                    stayError = stayError,
                    promoteError = promoteError,
                    onChange = { params = it },
                )
            }
            SnackbarHost(hostState = snackbar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        boundId = null
                        val id = NotificationFactory.newCopyId()
                        post(id, "form-$id")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Post new") }
                Button(
                    onClick = {
                        val id = boundId ?: postedId
                        if (id == null) {
                            scope.launch { snackbar.showSnackbar("Nothing posted yet to update") }
                            return@Button
                        }
                        val logId = com.tronx.liveupdatelab.notify.LabAnimator.tracked(id)?.logId
                            ?: if (id == NotificationFactory.NOTIFICATION_ID) "form" else "form-$id"
                        post(id, logId)
                    },
                    enabled = boundId != null || postedId != null,
                    modifier = Modifier.weight(1f),
                ) { Text("Update existing") }
            }
        }
    }
}

@Composable
private fun TypeCard(kind: TemplateKind, onClick: () -> Unit) {
    val canPromote = ScenarioCatalog.expectsPromotion(LabParams.of(kind), ExtraStyle.None)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(typeIcon(kind), contentDescription = kind.plain())
            Text(kind.plain(), style = MaterialTheme.typography.titleSmall)
            Text(typeBlurb(kind), style = MaterialTheme.typography.bodySmall)
            if (kind == TemplateKind.Metric) NewIn17Badge()
            Text(
                if (canPromote) "Can be promoted ✓" else "Can be promoted ✗",
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun NotesCard(kind: TemplateKind) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Notes", style = MaterialTheme.typography.titleSmall)
            if (kind == TemplateKind.Metric) NewIn17Badge()
            Text(notesFor(kind))
            TypePreview(kind)
        }
    }
}

@Composable
internal fun NewIn17Badge() {
    Text(
        "NEW in Android 17",
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelMedium,
    )
}

private val PreviewCard = Color(0xFF1C1B1F)
private val PreviewMuted = Color(0xFFBDBDBD)
private val PreviewBar = Color(0xFF90CAF9)

@Composable
private fun TypePreview(kind: TemplateKind) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PreviewCard)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (kind) {
            TemplateKind.Standard -> ShadePreview(
                title = "Driver arriving",
                text = "2 min away",
                photo = R.drawable.photo_car,
                chip = "2 min",
            )
            TemplateKind.BigText -> {
                ShadePreview(
                    title = "Driver arriving",
                    text = "2 min away",
                    photo = R.drawable.photo_car,
                    chip = "2 min",
                )
                Text(
                    "The driver is two minutes away and will stop at the entrance.",
                    color = PreviewMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TemplateKind.Call -> CallPreview()
            TemplateKind.Progress -> ProgressPreview()
            TemplateKind.Metric -> MetricPreview()
        }
    }
}

@Composable
private fun ShadePreview(title: String, text: String, photo: Int, chip: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text(text, color = PreviewMuted, style = MaterialTheme.typography.bodySmall)
        }
        Image(
            painterResource(photo),
            contentDescription = null,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop,
        )
    }
    ChipLine(chip)
}

@Composable
private fun ProgressPreview() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Pick up in 5 min", color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text("Silver sedan", color = PreviewMuted, style = MaterialTheme.typography.bodySmall)
        }
        Image(
            painterResource(R.drawable.photo_car),
            contentDescription = null,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop,
        )
    }
    Box(modifier = Modifier.fillMaxWidth().height(22.dp)) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.25f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.45f)
                .height(4.dp)
                .background(PreviewBar),
        )
        Image(
            painterResource(R.drawable.ic_tracker_car),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = 96.dp)
                .size(22.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
    ChipLine("5 min")
}

@Composable
private fun CallPreview() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painterResource(R.drawable.photo_person),
            contentDescription = null,
            modifier = Modifier.size(40.dp).clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text("Alex", color = Color.White, style = MaterialTheme.typography.titleSmall)
            Text("Ongoing call", color = PreviewMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Answer", color = Color.White, style = MaterialTheme.typography.labelLarge)
        Text("Hang up", color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
    ChipLine("0:05")
}

@Composable
private fun MetricPreview() {
    var pace by remember { mutableStateOf("5:40") }
    var distance by remember { mutableStateOf("4.2") }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            pace = AnimateMath.stepValue(pace)
            distance = AnimateMath.stepValue(distance)
        }
    }
    Text("Morning run", color = Color.White, style = MaterialTheme.typography.titleSmall)
    Text("On track", color = PreviewMuted, style = MaterialTheme.typography.bodySmall)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        MetricReadout("Heart", "142", "bpm", Color(0xFFEF9A9A), critical = true)
        MetricReadout("Pace", pace, "/km", Color(0xFFA5D6A7), critical = false)
        MetricReadout("Dist", distance, "km", Color(0xFF90CAF9), critical = false)
    }
    ChipLine("142")
}

@Composable
private fun MetricReadout(label: String, value: String, unit: String, color: Color, critical: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = PreviewMuted, style = MaterialTheme.typography.labelSmall)
        Text(
            value,
            color = color,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(unit, color = color.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
        if (critical) {
            Text("Chip · AOD", color = color, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ChipLine(chip: String) {
    Text(chip, color = PreviewBar, style = MaterialTheme.typography.labelMedium)
}

private fun notesFor(kind: TemplateKind): String = when (kind) {
    TemplateKind.Standard ->
        "Basic notification. Title and text show in the shade; short chip text shows in the status bar chip when promoted. Can be promoted if ongoing and has a title."
    TemplateKind.BigText ->
        "Like Standard, plus long text shown only when expanded. Promoted cards are always expanded, so the long text is visible. Can be promoted."
    TemplateKind.Call ->
        "For phone or VoIP calls. Shows caller, call type and answer/decline/hang-up buttons; chip shows the call timer. Can be promoted."
    TemplateKind.Progress ->
        "For tasks with progress like delivery, ride or download. Bar made of segments and points with an optional moving tracker icon. Chip shows short text or progress. Can be promoted."
    TemplateKind.Metric ->
        "Shows up to 3 readings (label, value, unit), laid out full, halves or thirds. AOD and chip show only the critical reading. Semantic colors mark state: safe, caution, danger, info. Can be promoted."
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TypeFields(
    params: LabParams,
    titleError: String?,
    chipError: String?,
    stayError: String?,
    promoteError: String?,
    onChange: (LabParams) -> Unit,
) {
    val kind = params.kind
    TextWithFills(
        if (kind == TemplateKind.Call) "Caller name" else "Title",
        params.title,
        { onChange(params.edited(title = it)) },
        hint = if (kind == TemplateKind.Call) R.string.field_caller_name else R.string.field_title,
        error = titleError,
    )
    if (kind != TemplateKind.Call) {
        TextWithFills(
            "Text",
            params.text,
            { onChange(params.edited(text = it)) },
            hint = R.string.field_text,
            singleLine = false,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null)
            Text("Small icon")
        }
        FieldNote(R.string.field_small_icon)
    }
    if (kind == TemplateKind.Standard || kind == TemplateKind.BigText) {
        ToggleRow(
            "Large icon",
            params.largeIcon,
            { onChange(params.edited(largeIcon = it)) },
            hint = R.string.field_large_icon,
        )
    }
    if (kind == TemplateKind.Call) {
        ToggleRow(
            "Caller avatar",
            params.callerAvatar,
            { onChange(params.edited(callerAvatar = it)) },
            hint = R.string.field_caller_avatar,
        )
    }
    if (kind != TemplateKind.Call) {
        TextWithFills(
            "Status bar chip",
            params.shortCriticalText,
            { onChange(params.edited(shortCriticalText = it)) },
            hint = R.string.field_chip,
            error = chipError,
        )
    }
    if (kind == TemplateKind.Call) {
        SectionLabel("Call type")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("incoming" to "Incoming", "ongoing" to "Ongoing", "screening" to "Screening")
                .forEach { (value, label) ->
                    FilterChip(
                        selected = params.callType == value,
                        onClick = { onChange(params.edited(callType = value)) },
                        label = { Text(label) },
                    )
                }
        }
        FieldNote(R.string.field_call_type)
        SectionLabel("Buttons")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            callButtons(params.callType).forEach { (label, on) ->
                FilterChip(
                    selected = on,
                    onClick = {},
                    enabled = false,
                    label = { Text(label) },
                )
            }
        }
        FieldNote(R.string.field_call_buttons)
        TextWithFills(
            "Verification text",
            params.verificationText,
            { onChange(params.edited(verificationText = it)) },
            hint = R.string.field_verification,
        )
    }
    if (kind == TemplateKind.Standard || kind == TemplateKind.BigText || kind == TemplateKind.Call) {
        SectionLabel(if (kind == TemplateKind.Call) "Call timer" else "Timer")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChronometerMode.entries.forEach { mode ->
                FilterChip(
                    selected = params.chronometer == mode,
                    onClick = { onChange(params.edited(chronometer = mode)) },
                    label = { Text(mode.plain()) },
                )
            }
        }
        FieldNote(if (kind == TemplateKind.Call) R.string.field_call_timer else R.string.field_timer)
    }
    if (kind != TemplateKind.Call) {
        ToggleRow(
            label = "Ongoing",
            checked = params.ongoing,
            onChecked = { onChange(params.edited(ongoing = it)) },
            hint = R.string.field_ongoing,
            error = stayError,
        )
    }
    ToggleRow(
        label = "Promote as Live Update",
        checked = params.requestPromotedOngoing,
        onChecked = { onChange(params.edited(requestPromotedOngoing = it)) },
        hint = R.string.field_promote,
        error = promoteError,
    )
    if (kind == TemplateKind.Standard || kind == TemplateKind.BigText) {
        SectionLabel("Action buttons")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (0..3).forEach { count ->
                FilterChip(
                    selected = params.actionCount == count,
                    onClick = { onChange(params.edited(actionCount = count)) },
                    label = { Text(count.toString()) },
                )
            }
        }
        FieldNote(R.string.field_actions)
    }
    if (kind == TemplateKind.BigText) {
        TextWithFills(
            "Long text",
            params.bigText,
            { onChange(params.edited(bigText = it)) },
            hint = R.string.field_long_text,
            singleLine = false,
        )
        TextWithFills(
            "Expanded title",
            params.bigContentTitle,
            { onChange(params.edited(bigContentTitle = it)) },
            hint = R.string.field_expanded_title,
        )
        TextWithFills(
            "Summary text",
            params.summaryText,
            { onChange(params.edited(summaryText = it)) },
            hint = R.string.field_summary,
        )
    }
    if (kind == TemplateKind.Progress) ProgressFields(params, onChange)
    if (kind == TemplateKind.Metric) MetricFields(params, onChange)
}

private fun callButtons(callType: String): List<Pair<String, Boolean>> = when (callType) {
    "incoming" -> listOf("Answer" to true, "Decline" to true, "Hang up" to false)
    "screening" -> listOf("Answer" to true, "Decline" to false, "Hang up" to true)
    else -> listOf("Answer" to false, "Decline" to false, "Hang up" to true)
}

private fun typeIcon(kind: TemplateKind): ImageVector = when (kind) {
    TemplateKind.Standard -> Icons.Filled.Notifications
    TemplateKind.BigText -> Icons.Filled.Menu
    TemplateKind.Call -> Icons.Filled.Phone
    TemplateKind.Progress -> Icons.Filled.PlayArrow
    TemplateKind.Metric -> Icons.Filled.Star
}

private fun typeBlurb(kind: TemplateKind): String = when (kind) {
    TemplateKind.Standard -> "Title and a short line of text."
    TemplateKind.BigText -> "A longer message when you expand it."
    TemplateKind.Call -> "An ongoing call card."
    TemplateKind.Progress -> "A bar that fills as work finishes."
    TemplateKind.Metric -> "Up to three numbers on the card."
}

private fun formDefaults(kind: TemplateKind): LabParams {
    val timed = kind == TemplateKind.Standard || kind == TemplateKind.BigText || kind == TemplateKind.Call
    val actions = kind == TemplateKind.Standard || kind == TemplateKind.BigText
    return LabParams.of(kind).edited(
        title = when (kind) {
            TemplateKind.Call -> "Alex"
            TemplateKind.Metric -> "Morning run"
            else -> LabParams.DEFAULT_TITLE
        },
        text = if (kind == TemplateKind.Metric) "On track" else LabParams.DEFAULT_TEXT,
        shortCriticalText = if (kind == TemplateKind.Call || kind == TemplateKind.Metric) "" else "2 min",
        color = LabParams.COLOR_NONE,
        subText = "",
        actionCount = if (actions) 1 else 0,
        chronometer = if (timed) ChronometerMode.CountUp else ChronometerMode.Off,
        largeIcon = kind == TemplateKind.Standard || kind == TemplateKind.BigText,
        bigText = if (kind == TemplateKind.BigText) {
            "The driver is two minutes away and will stop at the entrance."
        } else {
            ""
        },
        bigContentTitle = if (kind == TemplateKind.BigText) "Driver arriving" else "",
        summaryText = if (kind == TemplateKind.BigText) "Arriving soon" else "",
        callerAvatar = kind == TemplateKind.Call,
        verificationText = if (kind == TemplateKind.Call) "Verified" else "",
        styledByProgress = kind == TemplateKind.Progress,
        segments = if (kind == TemplateKind.Progress) listOf(SegmentSpec()) else emptyList(),
        metrics = if (kind == TemplateKind.Metric) {
            listOf(
                MetricSpec(label = "Heart", value = "142", unit = "bpm", critical = true, role = "danger"),
                MetricSpec(label = "Pace", value = "5:40", unit = "/km", role = "safe"),
                MetricSpec(label = "Dist", value = "4.2", unit = "km", role = "info"),
            )
        } else {
            emptyList()
        },
    )
}

private fun forPost(params: LabParams): LabParams {
    val base = params.edited(
        text = "",
        subText = "",
        shortCriticalText = "",
        ongoing = false,
        color = LabParams.COLOR_NONE,
        actionCount = 0,
        chronometer = ChronometerMode.Off,
        progress = 0,
        role = "",
        segments = emptyList(),
        points = emptyList(),
        metrics = emptyList(),
        animate = AnimateSpec(),
        indeterminate = false,
        trackerIcon = false,
        styledByProgress = false,
        largeIcon = false,
        bigText = "",
        bigContentTitle = "",
        summaryText = "",
        callType = "ongoing",
        callerAvatar = false,
        verificationText = "",
        startIcon = false,
        endIcon = false,
    )
    return when (params.kind) {
        TemplateKind.Standard -> base.edited(
            title = params.title,
            text = params.text,
            largeIcon = params.largeIcon,
            shortCriticalText = params.shortCriticalText,
            chronometer = params.chronometer,
            ongoing = params.ongoing,
            requestPromotedOngoing = params.requestPromotedOngoing,
            actionCount = params.actionCount.coerceIn(0, 3),
        )
        TemplateKind.BigText -> base.edited(
            title = params.title,
            text = params.text,
            largeIcon = params.largeIcon,
            shortCriticalText = params.shortCriticalText,
            chronometer = params.chronometer,
            ongoing = params.ongoing,
            requestPromotedOngoing = params.requestPromotedOngoing,
            actionCount = params.actionCount.coerceIn(0, 3),
            bigText = params.bigText,
            bigContentTitle = params.bigContentTitle,
            summaryText = params.summaryText,
        )
        TemplateKind.Call -> base.edited(
            title = params.title,
            chronometer = params.chronometer,
            requestPromotedOngoing = params.requestPromotedOngoing,
            callType = params.callType,
            callerAvatar = params.callerAvatar,
            verificationText = params.verificationText,
            ongoing = params.callType == "ongoing",
        )
        TemplateKind.Progress -> base.edited(
            title = params.title,
            text = params.text,
            shortCriticalText = params.shortCriticalText,
            ongoing = params.ongoing,
            requestPromotedOngoing = params.requestPromotedOngoing,
            progress = params.progress,
            indeterminate = params.indeterminate,
            segments = params.segments,
            points = params.points,
            trackerIcon = params.trackerIcon,
            startIcon = params.startIcon,
            endIcon = params.endIcon,
            styledByProgress = params.styledByProgress,
        )
        TemplateKind.Metric -> base.edited(
            title = params.title,
            text = params.text,
            shortCriticalText = params.shortCriticalText,
            ongoing = params.ongoing,
            requestPromotedOngoing = params.requestPromotedOngoing,
            metrics = params.metrics.take(3),
            animate = AnimateSpec(metrics = true),
        )
    }
}

private fun notPromotedReason(params: LabParams, status: NotificationFactory.PostStatus): String {
    status.error?.let { return it }
    if (!params.requestPromotedOngoing) return "Promote as Live Update is off"
    if (!params.ongoing) return "it does not stay on screen"
    if (params.title.isBlank() &&
        params.kind != TemplateKind.Call &&
        params.kind != TemplateKind.Metric
    ) {
        return "the title is empty"
    }
    if (status.promoted == null) return "it is not in the active list"
    return "Android did not promote it"
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    @StringRes hint: Int,
    error: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label)
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
            Switch(checked = checked, onCheckedChange = onChecked)
        }
        FieldNote(hint)
    }
}

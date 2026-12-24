package com.tronx.liveupdatelab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.notify.LabAnimator
import com.tronx.liveupdatelab.notify.NotificationFactory

@Composable
fun ActiveScreen(
    onEdit: (LabParams, Int) -> Unit,
    onGoToPost: () -> Unit,
) {
    val context = LocalContext.current
    val animating by LabAnimator.animating.collectAsState()
    var items by remember { mutableStateOf(emptyList<NotificationFactory.ActiveItem>()) }
    var refresh by remember { mutableIntStateOf(0) }
    fun reload() {
        items = runCatching { NotificationFactory.activeItems(context) }.getOrDefault(emptyList())
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refresh) { reload() }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedButton(
            onClick = {
                NotificationFactory.cancelAll(context)
                refresh++
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) { Text("Cancel all") }
        if (items.isEmpty()) {
            EmptyList(
                message = "Nothing posted yet – Go to Post",
                action = "Go to Post",
                onAction = onGoToPost,
                modifier = Modifier.weight(1f),
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { item ->
                    val tracked = LabAnimator.tracked(item.notificationId)
                    val title = tracked?.params?.title?.ifBlank { "No title" } ?: item.label
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(templatePlain(item.template), style = MaterialTheme.typography.bodySmall)
                            Text(item.notificationId.toString(), style = MaterialTheme.typography.bodySmall)
                            Text(if (item.promoted) "Promoted ✓" else "Not promoted ✗")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Animate")
                                Switch(
                                    checked = item.notificationId in animating,
                                    enabled = tracked != null,
                                    onCheckedChange = { on ->
                                        LabAnimator.setCardAnimating(context, item.notificationId, on)
                                    },
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = {
                                        val params = tracked?.params ?: return@TextButton
                                        onEdit(params, item.notificationId)
                                    },
                                    enabled = tracked != null,
                                ) { Text("Edit & update") }
                                TextButton(onClick = {
                                    NotificationFactory.cancel(context, item.notificationId)
                                    refresh++
                                }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmptyList(
    message: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onAction) { Text(action) }
    }
}

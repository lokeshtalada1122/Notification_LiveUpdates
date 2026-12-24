package com.tronx.liveupdatelab.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.notify.NotificationFactory

private class PostBack {
    var action: (() -> Unit)? = null
}

private val ReadyGreen = Color(0xFF2E7D32)
private val SetupRed = Color(0xFFC62828)

private data class Destination(
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell() {
    val context = LocalContext.current
    var dest by remember { mutableIntStateOf(0) }
    var incoming by remember { mutableStateOf<LabParams?>(null) }
    var incomingNonce by remember { mutableIntStateOf(0) }
    var showSetup by remember { mutableStateOf(false) }
    var updateId by remember { mutableStateOf<Int?>(null) }
    val postBack = remember { PostBack() }
    var showPostBack by remember { mutableStateOf(false) }
    val prefs = remember {
        context.getSharedPreferences("lab_ui", android.content.Context.MODE_PRIVATE)
    }
    var showIntro by remember { mutableStateOf(!prefs.getBoolean("intro_done", false)) }
    var notificationsGranted by remember { mutableStateOf(false) }
    var canPromote by remember { mutableStateOf(false) }
    val destinations = listOf(
        Destination("Post", Icons.Filled.Edit),
        Destination("Test sets", Icons.AutoMirrored.Filled.List),
        Destination("Active", Icons.Filled.Notifications),
        Destination("More", Icons.Filled.MoreVert),
    )

    fun refreshStatus() {
        notificationsGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        canPromote = runCatching { NotificationFactory.canPostPromoted(context) }.getOrDefault(false)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val ready = notificationsGranted && canPromote
    fun finishIntro(openSetup: Boolean) {
        prefs.edit().putBoolean("intro_done", true).apply()
        showIntro = false
        if (openSetup) showSetup = true
    }
    fun edit(params: LabParams, notificationId: Int? = null) {
        incoming = params
        updateId = notificationId
        incomingNonce += 1
        dest = 0
        showSetup = false
    }

    if (showIntro) {
        IntroPages(
            onSkip = { finishIntro(openSetup = false) },
            onDone = { finishIntro(openSetup = true) },
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(destinations[dest].label) },
                navigationIcon = {
                    if (dest == 0 && !showSetup && showPostBack) {
                        IconButton(onClick = { postBack.action?.invoke() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    Surface(
                        onClick = { showSetup = true },
                        color = if (ready) ReadyGreen else SetupRed,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Text(
                            if (ready) "Ready" else "Setup needed",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                destinations.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = dest == index,
                        onClick = { dest = index },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            when {
                showSetup -> SetupPage(
                    notificationsGranted = notificationsGranted,
                    canPromote = canPromote,
                    onClose = { showSetup = false },
                    onFixNotifications = { openNotificationSettings(context) },
                    onFixPromotion = { openPromotionSettings(context) },
                )
                dest == 0 -> LabScreen(
                    incoming = incoming,
                    incomingNonce = incomingNonce,
                    updateId = updateId,
                    onRegisterBack = { action ->
                        postBack.action = action
                        val show = action != null
                        if (showPostBack != show) showPostBack = show
                    },
                )
                dest == 1 -> ScenarioScreen(onEdit = { edit(it) })
                dest == 2 -> ActiveScreen(
                    onEdit = { params, id -> edit(params, id) },
                    onGoToPost = { dest = 0 },
                )
                else -> MoreScreen(
                    onEdit = { edit(it) },
                    onGoToPost = { dest = 0 },
                    onGoToTests = { dest = 1 },
                    onShowIntro = { showIntro = true },
                    onOpenSetup = { showSetup = true },
                )
            }
        }
    }

}

@Composable
private fun SetupPage(
    notificationsGranted: Boolean,
    canPromote: Boolean,
    onClose: () -> Unit,
    onFixNotifications: () -> Unit,
    onFixPromotion: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Setup", style = MaterialTheme.typography.headlineSmall)
        Text("Allow notifications and live updates for this app.")
        SetupRow("Notifications", notificationsGranted, onFixNotifications)
        SetupRow("Live updates for this app", canPromote, onFixPromotion)
        TextButton(onClick = onClose) { Text("Close") }
    }
}

@Composable
private fun SetupRow(label: String, allowed: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label)
            Text(
                if (allowed) "Allowed" else "Not allowed",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TextButton(onClick = onFix) { Text("Fix") }
    }
}

private fun openNotificationSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    launchSettings(context, intent)
}

private fun openPromotionSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    launchSettings(context, intent)
}

private fun launchSettings(context: android.content.Context, intent: Intent) {
    if (context !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

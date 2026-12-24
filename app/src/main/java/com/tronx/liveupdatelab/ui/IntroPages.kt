package com.tronx.liveupdatelab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun IntroPages(
    onSkip: () -> Unit,
    onDone: () -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    val title = when (page) {
        0 -> "What this app does"
        1 -> "How to post"
        else -> "How to run test sets"
    }
    val body = when (page) {
        0 -> "LiveUpdate Lab posts live-update notifications and checks whether Android promoted them. Nothing leaves this device."
        1 -> "Open Post, choose a type, fill in the title, and tap Post new. The snackbar tells you if it was promoted."
        else -> "Open Test sets, expand a group, and tap Run all. Active shows what is on screen. Results records pass or fail."
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Intro ${page + 1} of 3", style = MaterialTheme.typography.labelLarge)
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(body, style = MaterialTheme.typography.bodyLarge)
        Column(modifier = Modifier.weight(1f)) {}
        Button(
            onClick = { if (page < 2) page++ else onDone() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (page < 2) "Next" else "Continue") }
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text("Skip") }
    }
}

package com.tronx.liveupdatelab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tronx.liveupdatelab.ui.AppShell
import com.tronx.liveupdatelab.ui.theme.LiveUpdateLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LiveUpdateLabTheme {
                AppShell()
            }
        }
    }
}

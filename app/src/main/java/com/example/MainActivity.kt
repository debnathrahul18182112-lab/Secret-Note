package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SecretNoteApp
import com.example.ui.SecretNoteViewModel
import com.example.ui.theme.SecretNoteTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SecretNoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SecretNoteTheme(themeId = uiState.settings.themeId) {
                SecretNoteApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Throttled to once every 15 seconds inside EclipseRemoteManager
        viewModel.refreshEclipseRemote(force = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uriString = intent.dataString
                if (!uriString.isNullOrBlank()) {
                    viewModel.handleIncomingSharedOrDeepLink(uriString)
                }
            }
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrBlank()) {
                        viewModel.handleIncomingSharedOrDeepLink(sharedText)
                    }
                }
            }
        }
    }
}

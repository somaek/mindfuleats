package com.mindfulpace.app

import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mindfulpace.app.domain.model.UserSettings
import com.mindfulpace.app.ui.DeepLinkRequest
import com.mindfulpace.app.ui.MindfulPaceApp
import com.mindfulpace.app.ui.theme.MindfulPaceTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val deepLinkFlow = MutableStateFlow<DeepLinkRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge()
        parseIntent(intent)

        val container = (application as MindfulPaceApplication).container

        setContent {
            val settings by container.repository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            val deepLink by deepLinkFlow.collectAsStateWithLifecycle()

            MindfulPaceTheme(themeMode = settings.themeMode) {
                MindfulPaceApp(
                    container = container,
                    deepLinkRequest = deepLink,
                    onDeepLinkConsumed = { deepLinkFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        intent ?: return
        val targetTab = intent.getStringExtra(EXTRA_OPEN_TAB)
        val rawHour = intent.getIntExtra(EXTRA_OPEN_HUNGER_HOUR, -1)
        val hungerHour = rawHour.takeIf { it in 0..23 }
        if (targetTab != null || hungerHour != null) {
            deepLinkFlow.value = DeepLinkRequest(
                targetTab = targetTab ?: TAB_TODAY,
                openHungerHour = hungerHour
            )
            intent.removeExtra(EXTRA_OPEN_TAB)
            intent.removeExtra(EXTRA_OPEN_HUNGER_HOUR)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val EXTRA_OPEN_HUNGER_HOUR = "extra_open_hunger_hour"

        const val TAB_TODAY = "today"
        const val TAB_TIMER = "timer"
        const val TAB_HISTORY = "history"
    }
}

package io.github.alikose35.cekiciasistan.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alikose35.cekiciasistan.call.CallWatcherService
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.data.appStore
import io.github.alikose35.cekiciasistan.data.edit
import io.github.alikose35.cekiciasistan.ui.theme.CekiciTheme
import io.github.alikose35.cekiciasistan.update.EXTRA_START_UPDATE
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Güncelleme bildirimine dokunularak açıldıysa true: indirme doğrudan başlar. */
    private var startUpdate by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        startUpdate = intent.getBooleanExtra(EXTRA_START_UPDATE, false)
        setContent { CekiciTheme { AppRoot(startUpdate, onStartUpdateConsumed = { startUpdate = false }) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_START_UPDATE, false)) startUpdate = true
    }

    override fun onResume() {
        super.onResume()
        // Her açılışta: servis yoksa başlar, izinler yeni verildiyse dinleyicileri ekler.
        CallWatcherService.start(this)
    }
}

private enum class Screen { HOME, TEMPLATES, IGNORED }

@Composable
private fun AppRoot(startUpdate: Boolean, onStartUpdateConsumed: () -> Unit) {
    val context = LocalContext.current
    val store = context.appStore
    val state by store.data.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val onEdit: ((AppState) -> AppState) -> Unit = { f -> scope.launch { store.edit(f) } }
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    Scaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val s = state ?: return@Box
            when (screen) {
                Screen.HOME -> HomeScreen(
                    state = s,
                    onEdit = onEdit,
                    onOpenTemplates = { screen = Screen.TEMPLATES },
                    onOpenIgnored = { screen = Screen.IGNORED },
                    startUpdate = startUpdate,
                    onStartUpdateConsumed = onStartUpdateConsumed,
                )
                Screen.TEMPLATES -> TemplatesScreen(s, onEdit, onBack = { screen = Screen.HOME })
                Screen.IGNORED -> IgnoredScreen(s, onEdit, onBack = { screen = Screen.HOME })
            }
        }
    }
}

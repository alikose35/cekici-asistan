package io.github.alikose35.cekiciasistan.popup

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.appScope
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.CallKind
import io.github.alikose35.cekiciasistan.core.MessageTemplate
import io.github.alikose35.cekiciasistan.core.PENDING_TTL_MS
import io.github.alikose35.cekiciasistan.core.PendingCall
import io.github.alikose35.cekiciasistan.core.PhoneNumbers
import io.github.alikose35.cekiciasistan.core.clearPending
import io.github.alikose35.cekiciasistan.core.directSendTemplate
import io.github.alikose35.cekiciasistan.core.ignoreNumber
import io.github.alikose35.cekiciasistan.core.markMessaged
import io.github.alikose35.cekiciasistan.core.removePending
import io.github.alikose35.cekiciasistan.data.appStore
import io.github.alikose35.cekiciasistan.data.edit
import io.github.alikose35.cekiciasistan.data.uiState
import io.github.alikose35.cekiciasistan.ui.theme.CekiciTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

/** Arama sonrası popup. Dışına dokununca veya geri tuşuyla kapanır; bekleyenler listede kalır. */
class PopupActivity : ComponentActivity() {
    private var demo by mutableStateOf(false)
    private var contentShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isDirectSend(intent)) directSend(intent) else showPopup(intent)
    }

    private fun showPopup(intent: Intent) {
        demo = intent.getBooleanExtra(EXTRA_DEMO, false)
        if (contentShown) return
        contentShown = true
        setContent {
            CekiciTheme {
                val state by appStore.uiState().collectAsStateWithLifecycle(initialValue = null)
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
                    contentAlignment = Alignment.Center,
                ) {
                    state?.let { PopupContent(it) }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Popup ekranda: bekleyen numaralar duyurulmuş sayılır, PopupLauncher'ın gecikmeli kontrolü ses çıkarmaz.
        val ctx = applicationContext
        appScope.launch { PendingNotifier.markSeen(ctx, ctx.appStore.data.first().pending.map { it.number }.toSet()) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isDirectSend(intent)) directSend(intent) else showPopup(intent)
    }

    private fun isDirectSend(intent: Intent) = intent.hasExtra(EXTRA_NUMBER) && intent.hasExtra(EXTRA_TEMPLATE_ID)

    /**
     * Bildirimdeki şablon tuşu: arayüz göstermeden WhatsApp'ı açar. Tuş eski kalmışsa (şablon sonradan
     * silindi) başka şablonun mesajını göndermek yerine popup'ı açar, Ali şablonu kendisi seçer.
     */
    private fun directSend(intent: Intent) {
        val number = intent.getStringExtra(EXTRA_NUMBER) ?: return finish()
        val templateId = intent.getStringExtra(EXTRA_TEMPLATE_ID) ?: return finish()
        lifecycleScope.launch {
            val state = try {
                appStore.data.first()
            } catch (e: IOException) {
                Log.e(LOG_TAG, "ayarlar okunamadı", e)
                return@launch finish()
            }
            val template = directSendTemplate(state.templates, templateId)
            if (template == null) {
                showPopup(intent)
                return@launch
            }
            send(state, PendingCall(number, CallKind.MISSED, 0), template, ignore = false, demo = false)
            finish()
        }
    }

    private fun send(state: AppState, call: PendingCall, template: MessageTemplate, ignore: Boolean, demo: Boolean) {
        val opened = WhatsAppLauncher.open(this, call.number, template.body, state.whatsappPackage)
        if (opened && !demo) {
            updateState { s -> s.markMessaged(call.number, System.currentTimeMillis()).let { if (ignore) it.ignoreNumber(call.number) else it } }
        }
    }

    private fun updateState(f: (AppState) -> AppState) {
        val ctx = applicationContext
        appScope.launch {
            val s = ctx.appStore.edit(f)
            PendingNotifier.update(ctx, s, alert = false)
        }
    }

    @Composable
    private fun PopupContent(state: AppState) {
        val now = remember(state) { System.currentTimeMillis() }
        val calls = if (demo) {
            listOf(PendingCall(DEMO_NUMBER, CallKind.MISSED, now))
        } else {
            state.pending.filter { now - it.timeMs <= PENDING_TTL_MS }
        }
        LaunchedEffect(calls.isEmpty()) { if (calls.isEmpty()) finish() }
        if (calls.isEmpty()) return

        Card(
            Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        ) {
            if (calls.size == 1) SingleCall(state, calls.first()) else CallList(state, calls)
        }
    }

    @Composable
    private fun SingleCall(state: AppState, call: PendingCall) {
        var ignore by remember(call.number) { mutableStateOf(false) }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Çekici işi miydi?", style = MaterialTheme.typography.titleLarge)
            Text("${PhoneNumbers.display(call.number)} · ${kindLabel(call.kind)} · ${timeLabel(call.timeMs)}")
            if (demo) Text("Deneme: WhatsApp bu sahte numara için \"kayıtlı değil\" diyebilir, bu normal.", style = MaterialTheme.typography.bodySmall)
            state.templates.forEach { t ->
                Button(onClick = { send(state, call, t, ignore, demo); finish() }, Modifier.fillMaxWidth()) { Text(t.title) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = ignore, onCheckedChange = { ignore = it })
                Text("Bu numarayı bir daha sorma")
            }
            Row {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    if (!demo) updateState { s -> if (ignore) s.ignoreNumber(call.number) else s.removePending(call.number) }
                    finish()
                }) { Text("Kapat") }
            }
        }
    }

    @Composable
    private fun CallList(state: AppState, calls: List<PendingCall>) {
        Column(Modifier.padding(16.dp)) {
            Text("Bekleyen aramalar (${calls.size})", style = MaterialTheme.typography.titleLarge)
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                calls.forEach { call ->
                    Text(
                        "${PhoneNumbers.display(call.number)} · ${kindLabel(call.kind)} ${timeLabel(call.timeMs)}",
                        Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.templates.forEach { t ->
                            OutlinedButton(onClick = {
                                send(state, call, t, ignore = false, demo = demo)
                                if (calls.size <= 1) finish()
                            }) { Text(t.title) }
                        }
                        TextButton(onClick = { updateState { it.removePending(call.number) } }) { Text("✕ Kaldır") }
                        TextButton(onClick = { updateState { it.ignoreNumber(call.number) } }) { Text("🚫 Sorma") }
                    }
                    HorizontalDivider(Modifier.padding(top = 8.dp))
                }
            }
            Row {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { updateState { it.clearPending() }; finish() }) { Text("Hepsini kapat") }
            }
        }
    }

    companion object {
        const val EXTRA_NUMBER = "number"
        const val EXTRA_TEMPLATE_ID = "templateId"
        const val EXTRA_DEMO = "demo"
        private const val DEMO_NUMBER = "905320000000"

        fun intent(context: Context): Intent =
            Intent(context, PopupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        fun demoIntent(context: Context): Intent = intent(context).putExtra(EXTRA_DEMO, true)

        fun sendIntent(context: Context, number: String, templateId: String): Intent =
            intent(context)
                .setAction("send:$number:$templateId")
                .putExtra(EXTRA_NUMBER, number)
                .putExtra(EXTRA_TEMPLATE_ID, templateId)
    }
}

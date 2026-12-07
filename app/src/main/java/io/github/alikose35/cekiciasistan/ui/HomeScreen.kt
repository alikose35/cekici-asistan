package io.github.alikose35.cekiciasistan.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alikose35.cekiciasistan.BuildConfig
import io.github.alikose35.cekiciasistan.appScope
import io.github.alikose35.cekiciasistan.core.CallKind
import io.github.alikose35.cekiciasistan.core.PendingCall
import io.github.alikose35.cekiciasistan.core.addPending
import io.github.alikose35.cekiciasistan.data.appStore
import io.github.alikose35.cekiciasistan.data.edit
import io.github.alikose35.cekiciasistan.popup.PopupActivity
import io.github.alikose35.cekiciasistan.popup.PopupLauncher
import kotlinx.coroutines.launch
import io.github.alikose35.cekiciasistan.call.CallWatcherService
import io.github.alikose35.cekiciasistan.call.ServiceStatus
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.Versions
import io.github.alikose35.cekiciasistan.core.WhatsApp
import io.github.alikose35.cekiciasistan.update.ReleaseInfo
import io.github.alikose35.cekiciasistan.update.UpdateChecker
import io.github.alikose35.cekiciasistan.update.UpdateInstaller

private data class Help(val text: String, val showSettings: Boolean)

private const val RESTRICTED_HELP =
    "İzin verilmedi. Ayarlar'ı açın, İzinler bölümünden izni açın.\n\n" +
        "İzin gri/kilitli görünüyorsa: Uygulama bilgisi ekranında sağ üstteki ⋮ menüsünden " +
        "\"Kısıtlı ayarlara izin ver\"e dokunun, sonra izni açın."

fun checkTitle(id: CheckId): String = when (id) {
    CheckId.PHONE_PERMS -> "Arama kaydı izni"
    CheckId.CONTACTS -> "Rehber izni"
    CheckId.NOTIFICATIONS -> "Bildirim izni"
    CheckId.OVERLAY -> "Diğer uygulamaların üzerinde gösterme"
    CheckId.BATTERY -> "Pil kısıtlaması kapalı"
    CheckId.WHATSAPP -> "WhatsApp"
    CheckId.SERVICE -> "Arka plan servisi"
    CheckId.INSTALL_SOURCES -> "Güncelleme kurma izni"
}

@Composable
fun HomeScreen(
    state: AppState,
    onEdit: ((AppState) -> AppState) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenIgnored: () -> Unit,
    startUpdate: Boolean = false,
    onStartUpdateConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    val serviceRunning by ServiceStatus.running.collectAsStateWithLifecycle()
    val checks = remember(state, tick, serviceRunning) { SetupChecks.evaluate(context, state) }
    val installedWa = remember(tick) { SetupChecks.installedWhatsApps(context) }
    var help by remember { mutableStateOf<Help?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        tick++
        if (result.values.any { !it }) help = Help(RESTRICTED_HELP, showSettings = true)
    }
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloading by remember { mutableStateOf(false) }

    fun startDownload(info: ReleaseInfo) {
        if (downloading) return
        downloading = true
        scope.launch {
            val apk = UpdateInstaller.download(context, info.apkUrl)
            downloading = false
            if (apk == null) {
                Toast.makeText(context, "İndirilemedi, internet bağlantısını kontrol edin", Toast.LENGTH_LONG).show()
            } else {
                UpdateInstaller.install(context, apk)
            }
        }
    }

    // Açılışta (ve güncelleme bildirimiyle açıldıysa) GitHub'daki son sürüme bak.
    LaunchedEffect(startUpdate) {
        val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
        update = info
        if (startUpdate) {
            onStartUpdateConsumed()
            if (info != null) startDownload(info)
        }
    }

    val packageUri = Uri.parse("package:${context.packageName}")
    fun open(action: String) = context.startActivity(Intent(action, packageUri))

    fun fix(id: CheckId) {
        when (id) {
            CheckId.PHONE_PERMS -> permLauncher.launch(arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG))
            CheckId.CONTACTS -> permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS))
            CheckId.NOTIFICATIONS -> permLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            CheckId.OVERLAY -> open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            CheckId.BATTERY -> open(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            CheckId.INSTALL_SOURCES -> open(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            CheckId.WHATSAPP -> help = Help("WhatsApp veya WhatsApp Business kurulu değil. Play Store'dan kurun.", showSettings = false)
            CheckId.SERVICE -> CallWatcherService.start(context)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Çekici Asistan", style = MaterialTheme.typography.headlineSmall)

        update?.let { info ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Yeni sürüm var (${info.tag})", Modifier.weight(1f))
                    Button(onClick = { startDownload(info) }, enabled = !downloading) {
                        Text(if (downloading) "İndiriliyor…" else "Güncelle")
                    }
                }
            }
        }

        StatusCard(checks, state, onFix = ::fix)

        Card(Modifier.fillMaxWidth()) {
            Text(
                "Samsung pil ayarı: Ayarlar → Pil → Arka plan kullanım sınırları → Hiç uyumayan uygulamalar → " +
                    "+ → Çekici Asistan. Bu yapılmazsa telefon uygulamayı uyutabilir.",
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        SwitchRow("Popup açık", state.popupEnabled) { v -> onEdit { it.copy(popupEnabled = v) } }
        SwitchRow("Test modu (rehberdekilere de popup)", state.testMode) { v -> onEdit { it.copy(testMode = v) } }

        NavRow("Mesaj şablonları (${state.templates.size})", onOpenTemplates)
        NavRow("Bir daha sorma listesi (${state.ignored.size})", onOpenIgnored)

        if (installedWa.size == 2) {
            val selected = WhatsApp.choosePackage(installedWa, state.whatsappPackage)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Mesajlar hangi uygulamayla açılsın?", style = MaterialTheme.typography.titleSmall)
                    listOf(WhatsApp.PKG_PERSONAL to "WhatsApp", WhatsApp.PKG_BUSINESS to "WhatsApp Business").forEach { (pkg, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onEdit { it.copy(whatsappPackage = pkg) } },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected == pkg, onClick = { onEdit { it.copy(whatsappPackage = pkg) } })
                            Text(label)
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = { context.startActivity(PopupActivity.demoIntent(context)) }, Modifier.fillMaxWidth()) {
            Text("Popup'ı dene")
        }

        if (BuildConfig.DEBUG) DebugTools(onEdit)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sürüm ${BuildConfig.VERSION_NAME}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = {
                scope.launch {
                    val latest = UpdateChecker.fetchLatest()
                    when {
                        latest == null -> Toast.makeText(context, "Kontrol edilemedi, internet bağlantısını kontrol edin", Toast.LENGTH_LONG).show()
                        Versions.isNewer(latest.tag, BuildConfig.VERSION_NAME) -> update = latest
                        else -> Toast.makeText(context, "Güncelsin (v${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                    }
                }
            }) { Text("Güncellemeleri kontrol et") }
        }
    }

    help?.let { h ->
        AlertDialog(
            onDismissRequest = { help = null },
            text = { Text(h.text) },
            confirmButton = {
                if (h.showSettings) {
                    TextButton(onClick = { help = null; open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }) { Text("Ayarları aç") }
                }
            },
            dismissButton = { TextButton(onClick = { help = null }) { Text("Kapat") } },
        )
    }
}

/** Sadece geliştirme sürümünde: cihazda deneme kolaylığı. */
@Composable
private fun DebugTools(onEdit: ((AppState) -> AppState) -> Unit) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Geliştirici araçları", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = {
                val app = context.applicationContext
                appScope.launch {
                    val now = System.currentTimeMillis()
                    val st = app.appStore.edit {
                        it.addPending(PendingCall("905320000001", CallKind.MISSED, now))
                            .addPending(PendingCall("905440000002", CallKind.REJECTED, now - 5 * 60_000))
                            .addPending(PendingCall("905050000003", CallKind.ANSWERED, now - 10 * 60_000))
                    }
                    PopupLauncher.markDue()
                    PopupLauncher.refresh(app, st, callIdle = true)
                }
            }) { Text("3 sahte bekleyen arama ekle") }
            TextButton(onClick = { onEdit { it.copy(lastMessagedAt = emptyMap()) } }) { Text("Son mesaj kayıtlarını temizle") }
        }
    }
}

@Composable
private fun StatusCard(checks: List<SetupCheck>, state: AppState, onFix: (CheckId) -> Unit) {
    val ok = SetupChecks.overallOk(checks)
    val colors = if (ok) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    }
    Card(Modifier.fillMaxWidth(), colors = colors) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (ok) "Çalışıyor ✅" else "Eksik ayarlar var", style = MaterialTheme.typography.titleMedium)
            checks.filter { !it.ok }.forEach { c ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(checkTitle(c.id) + if (c.blocking) "" else " (isteğe bağlı)")
                        Text(checkWhy(c.id), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onFix(c.id) }) { Text("Düzelt") }
                }
            }
            if (state.testMode) Text("⚠️ Test modu açık: rehberdeki numaralarda da popup çıkar.")
            if (!state.popupEnabled) Text("⚠️ Popup kapalı.")
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NavRow(label: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f))
            Spacer(Modifier.padding(4.dp))
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

package io.github.alikose35.cekiciasistan.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.MessageTemplate
import io.github.alikose35.cekiciasistan.core.moveTemplate
import io.github.alikose35.cekiciasistan.core.removeTemplate
import io.github.alikose35.cekiciasistan.core.upsertTemplate
import java.util.UUID

@Composable
fun TemplatesScreen(state: AppState, onEdit: ((AppState) -> AppState) -> Unit, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<MessageTemplate?>(null) }
    var deleting by remember { mutableStateOf<MessageTemplate?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Geri") }
            Text("Mesaj şablonları", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Popup'ta her şablon için bir tuş çıkar. Bildirimde ilk iki şablon görünür.",
            style = MaterialTheme.typography.bodySmall,
        )
        state.templates.forEachIndexed { i, t ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                    Text(t.body, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(enabled = i > 0, onClick = { onEdit { it.moveTemplate(t.id, -1) } }) { Text("↑") }
                        TextButton(enabled = i < state.templates.lastIndex, onClick = { onEdit { it.moveTemplate(t.id, 1) } }) { Text("↓") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { editing = t }) { Text("Düzenle") }
                        TextButton(enabled = state.templates.size > 1, onClick = { deleting = t }) { Text("Sil") }
                    }
                }
            }
        }
        Button(onClick = { editing = MessageTemplate(UUID.randomUUID().toString(), "", "") }) { Text("Yeni şablon ekle") }
    }

    editing?.let { t ->
        TemplateDialog(
            initial = t,
            onSave = { saved -> onEdit { it.upsertTemplate(saved) }; editing = null },
            onDismiss = { editing = null },
        )
    }
    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { Text("\"${t.title}\" şablonu silinsin mi?") },
            confirmButton = { TextButton(onClick = { onEdit { it.removeTemplate(t.id) }; deleting = null }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun TemplateDialog(initial: MessageTemplate, onSave: (MessageTemplate) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var body by remember { mutableStateOf(initial.body) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.title.isEmpty()) "Yeni şablon" else "Şablonu düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tuş adı") }, singleLine = true)
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Mesaj metni") }, minLines = 4)
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && body.isNotBlank(),
                onClick = { onSave(initial.copy(title = title.trim(), body = body.trim())) },
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}

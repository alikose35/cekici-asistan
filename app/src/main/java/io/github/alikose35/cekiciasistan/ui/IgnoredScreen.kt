package io.github.alikose35.cekiciasistan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.PhoneNumbers
import io.github.alikose35.cekiciasistan.core.unignore

@Composable
fun IgnoredScreen(state: AppState, onEdit: ((AppState) -> AppState) -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Geri") }
            Text("Bir daha sorma listesi", style = MaterialTheme.typography.titleLarge)
        }
        if (state.ignored.isEmpty()) {
            Text("Liste boş. Popup'ta \"Bu numarayı bir daha sorma\" dediğiniz numaralar burada görünür.")
        } else {
            state.ignored.sorted().forEach { number ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(PhoneNumbers.display(number), Modifier.weight(1f))
                        TextButton(onClick = { onEdit { it.unignore(number) } }) { Text("Kaldır") }
                    }
                }
            }
            OutlinedButton(onClick = { onEdit { it.copy(ignored = emptySet()) } }) { Text("Tümünü kaldır") }
        }
    }
}

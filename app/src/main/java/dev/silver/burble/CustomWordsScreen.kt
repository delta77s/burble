package dev.silver.burble

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun CustomWordsScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var rules by remember { mutableStateOf(CustomWordsManager.getRules(context)) }
    var heardInput by remember { mutableStateOf("") }
    var replacementInput by remember { mutableStateOf("") }

    fun refresh() {
        rules = CustomWordsManager.getRules(context)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Custom Dictation Words",
                style = MaterialTheme.typography.headlineSmall
            )
            TextButton(onClick = onBack) {
                Text("Back")
            }
        }

        OutlinedTextField(
            value = heardInput,
            onValueChange = { heardInput = it },
            label = { Text("Heard as (e.g. osmows)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = replacementInput,
            onValueChange = { replacementInput = it },
            label = { Text("Replace with (e.g. Osmow's)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                CustomWordsManager.addOrUpdateRule(context, heardInput, replacementInput)
                heardInput = ""
                replacementInput = ""
                refresh()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Word")
        }

        HorizontalDivider()

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(rules, key = { it.heard }) { rule ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.replacement, style = MaterialTheme.typography.titleMedium)
                            Text("Heard: ${rule.heard}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(
                            onClick = {
                                CustomWordsManager.removeRule(context, rule.heard)
                                refresh()
                            }
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

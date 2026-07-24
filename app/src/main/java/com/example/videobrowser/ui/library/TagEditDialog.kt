package com.example.videobrowser.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.videobrowser.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEditDialog(
    initialTags: List<String>,
    allKnownTags: List<String> = emptyList(),
    totalSelectedCount: Int = 1,
    initialPartialTags: Map<String, Int> = emptyMap(),
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var tags by remember { mutableStateOf(initialTags) }
    var partialTags by remember { mutableStateOf(initialPartialTags) }
    var inputText by remember { mutableStateOf("") }

    val suggestions = remember(inputText, allKnownTags, tags, partialTags) {
        val clean = inputText.trim().lowercase().removePrefix("#").trim()
        if (clean.length < 2) emptyList()
        else allKnownTags.filter { 
            it.lowercase().contains(clean) && !tags.contains(it) 
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Background,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        title = {
            Text(
                if (totalSelectedCount > 1) "Gérer les tags ($totalSelectedCount vidéos)" else "Gérer les tags",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column {
                if (totalSelectedCount > 1) {
                    Text(
                        "Tags communs à toutes les vidéos (${tags.size}) :",
                        style = MaterialTheme.typography.labelSmall.copy(color = Amber),
                    )
                    Spacer(Modifier.height(4.dp))
                    if (tags.isEmpty()) {
                        Text("Aucun tag commun pour l'instant.", style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            tags.forEach { tag ->
                                InputChip(
                                    selected = true,
                                    onClick = { tags = tags - tag },
                                    label = { Text("#$tag") },
                                    trailingIcon = { Icon(Icons.Rounded.Close, "Supprimer", Modifier.size(16.dp)) },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = AmberGlow,
                                        selectedLabelColor = Amber,
                                        selectedTrailingIconColor = Amber,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                            }
                        }
                    }

                    if (partialTags.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Tags partiels (sur certaines vidéos) :",
                            style = MaterialTheme.typography.labelSmall.copy(color = TealAccent),
                        )
                        Text(
                            "Cliquez sur un tag partiel pour l'appliquer à TOUTES les vidéos.",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 10.sp),
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            partialTags.forEach { (tag, count) ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        tags = (tags + tag).distinct()
                                        partialTags = partialTags - tag
                                    },
                                    label = { Text("◐ #$tag ($count/$totalSelectedCount) ⚡") },
                                    trailingIcon = {
                                        IconButton(onClick = { partialTags = partialTags - tag }, modifier = Modifier.size(16.dp)) {
                                            Icon(Icons.Rounded.Close, "Retirer", tint = TextSecondary, modifier = Modifier.size(14.dp))
                                        }
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = SurfaceDark,
                                        labelColor = TealAccent,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Tags actuellement attribués (${tags.size}) :",
                        style = MaterialTheme.typography.labelSmall.copy(color = Amber),
                    )
                    Spacer(Modifier.height(6.dp))
                    if (tags.isEmpty()) {
                        Text(
                            "Aucun tag attribué pour l'instant.",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 10.dp)
                        ) {
                            tags.forEach { tag ->
                                InputChip(
                                    selected = true,
                                    onClick = { tags = tags - tag },
                                    label = { Text("#$tag") },
                                    trailingIcon = { Icon(Icons.Rounded.Close, "Supprimer", Modifier.size(16.dp)) },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = AmberGlow,
                                        selectedLabelColor = Amber,
                                        selectedTrailingIconColor = Amber,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text(if (totalSelectedCount > 1) "Ajouter à TOUTES les vidéos" else "Ajouter un tag") },
                    placeholder = { Text("Tapez un mot-clé...") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onDone = {
                            val newTag = inputText.trim().lowercase().removePrefix("#").trim()
                            if (newTag.isNotEmpty() && !tags.contains(newTag)) {
                                tags = tags + newTag
                                partialTags = partialTags - newTag
                                inputText = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Amber,
                        focusedLabelColor = Amber,
                    ),
                    trailingIcon = {
                        IconButton(onClick = {
                            val newTag = inputText.trim().lowercase().removePrefix("#").trim()
                            if (newTag.isNotEmpty() && !tags.contains(newTag)) {
                                tags = tags + newTag
                                partialTags = partialTags - newTag
                                inputText = ""
                            }
                        }) {
                            Icon(Icons.Rounded.Add, "Ajouter", tint = Amber)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                val cleanTyped = inputText.trim().lowercase().removePrefix("#").trim()
                if (cleanTyped.length >= 2) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Suggestions d'autocomplétion (≥ 2 lettres) :",
                        style = MaterialTheme.typography.labelSmall.copy(color = Amber),
                    )
                    Spacer(Modifier.height(4.dp))
                    if (suggestions.isEmpty()) {
                        Text(
                            "Aucun tag correspondant",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(suggestions) { sug ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        if (!tags.contains(sug)) tags = tags + sug
                                        partialTags = partialTags - sug
                                        inputText = ""
                                    },
                                    label = { Text("💡 #$sug") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = AmberGlow,
                                        labelColor = Amber,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val pending = inputText.trim().lowercase().removePrefix("#").trim()
                val finalTags = if (pending.isNotEmpty() && !tags.contains(pending)) tags + pending else tags
                onSave(finalTags)
            }) { Text("Enregistrer", color = Amber) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = TextSecondary) }
        }
    )
}

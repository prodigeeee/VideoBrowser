package com.example.videobrowser.ui.components

import android.os.Environment
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

import com.example.videobrowser.theme.*
import kotlin.math.sin

// ─── Glass Card ──────────────────────────────────────────────────────────────

/**
 * A glassmorphism-style card with a subtle amber border and background glow.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color = AmberGlow,
    cornerRadius: Dp = 20.dp,
    borderStroke: BorderStroke = BorderStroke(1.dp, GlassBorder),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                // Subtle ambient glow behind card
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        radius = size.maxDimension * 0.7f,
                    ),
                    radius = size.maxDimension * 0.7f,
                    center = Offset(size.width * 0.3f, 0f),
                )
            }
            .background(GlassWhite, shape)
            .border(borderStroke, shape)
            .padding(16.dp),
        content = content,
    )
}

// ─── Animated Amber Glow Button ────────────────────────────────────────────────

@Composable
fun AmberButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "btn_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_alpha"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .drawBehind {
                if (enabled) drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Amber.copy(alpha = glowAlpha * 0.3f), Color.Transparent),
                        radius = size.maxDimension,
                    ),
                    radius = size.maxDimension,
                )
            },
        colors = ButtonDefaults.buttonColors(
            containerColor = Amber,
            contentColor = Background,
            disabledContainerColor = AmberDim.copy(alpha = 0.4f),
            disabledContentColor = TextDisabled,
        ),
        shape = RoundedCornerShape(14.dp),
    ) {
        leadingIcon?.invoke()
        if (leadingIcon != null) Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium.copy(color = Background))
    }
}



// ─── Move File Bottom Sheet ──────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveFileSheet(
    favorites: List<com.example.videobrowser.data.FolderEntity>,
    onSelectFolder: (java.io.File) -> Unit,
    onDismiss: () -> Unit,
) {
    var showFolderPicker by remember { mutableStateOf(false) }
    var pickerStartDir by remember { mutableStateOf(Environment.getExternalStorageDirectory()) }

    if (showFolderPicker) {
        FolderPickerDialog(
            initialDir = pickerStartDir,
            onFolderPicked = {
                onSelectFolder(it)
                showFolderPicker = false
            },
            onDismiss = { showFolderPicker = false }
        )
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(24.dp),
        ) {
            Text("Déplacer vers...", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text("Choisissez un dossier favori pour déplacer ce fichier", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(20.dp))

            if (favorites.isEmpty()) {
                Text(
                    "Aucun dossier favori.\nAllez dans l'explorateur de fichiers pour en ajouter.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextDisabled),
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)
                ) {
                    items(favorites.size) { i ->
                        val fav = favorites[i]
                        Surface(
                            onClick = {
                                pickerStartDir = java.io.File(fav.path)
                                showFolderPicker = true
                            },
                            color = GlassWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = Amber, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(fav.displayName, style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary))
                                    Text(
                                        fav.path.split("/").takeLast(2).joinToString("/"),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                onClick = {
                    pickerStartDir = Environment.getExternalStorageDirectory()
                    showFolderPicker = true
                },
                color = GlassWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = TextPrimary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Autre dossier...", style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary))
                }
            }
        }
    }
}

@Composable
fun FolderPickerDialog(
    initialDir: java.io.File,
    onFolderPicked: (java.io.File) -> Unit,
    onDismiss: () -> Unit
) {
    var currentDir by remember { mutableStateOf(initialDir) }
    val folders = remember(currentDir) {
        currentDir.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name.lowercase() } ?: emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sélectionner un dossier", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                Text(currentDir.absolutePath, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2)
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.weight(1f)) {
                    if (currentDir.parentFile != null) {
                        item {
                            Surface(onClick = { currentDir = currentDir.parentFile!! }, color = Color.Transparent) {
                                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ArrowUpward, null, tint = Amber, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(".. (Dossier parent)", color = TextPrimary)
                                }
                            }
                        }
                    }
                    items(folders.size) { i ->
                        val folder = folders[i]
                        Surface(onClick = { currentDir = folder }, color = Color.Transparent) {
                            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Folder, null, tint = Amber, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(folder.name, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onFolderPicked(currentDir) }) {
                Text("Sélectionner ici", color = Amber)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark,
        textContentColor = TextPrimary,
        titleContentColor = TextPrimary
    )
}

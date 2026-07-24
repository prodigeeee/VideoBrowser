package com.example.videobrowser.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.videobrowser.R
import com.example.videobrowser.theme.*
import com.example.videobrowser.ui.components.GlassCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("VideoBrowser_prefs", android.content.Context.MODE_PRIVATE)
    }
    var showHiddenFiles by remember { mutableStateOf(prefs.getBoolean("show_hidden_files", false)) }
    var themePref by remember { mutableStateOf(prefs.getString("theme_pref", "system") ?: "system") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = "App Icon",
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Paramètres", style = MaterialTheme.typography.headlineLarge)
                Text("VideoBrowser v1.0", style = MaterialTheme.typography.bodyMedium)
            }
        }

        // ── Préférences d'affichage ─────────────────────────────────────────────
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Visibility, null, tint = Amber, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Fichiers cachés", style = MaterialTheme.typography.titleMedium)
                    Text("Afficher les dossiers et fichiers cachés (.nomedia, etc.)", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = showHiddenFiles,
                    onCheckedChange = { 
                        showHiddenFiles = it
                        prefs.edit().putBoolean("show_hidden_files", it).apply()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Amber,
                        checkedTrackColor = Amber.copy(alpha = 0.5f),
                    )
                )
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = GlassBorder)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, null, tint = Amber, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Thème de l'application", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = themePref == "light",
                            onClick = {
                                themePref = "light"
                                prefs.edit().putString("theme_pref", "light").apply()
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AmberGlow,
                                activeContentColor = Amber,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = TextSecondary,
                                activeBorderColor = AmberDim,
                                inactiveBorderColor = GlassBorder
                            )
                        ) {
                            Text("Clair")
                        }
                        SegmentedButton(
                            selected = themePref == "system",
                            onClick = {
                                themePref = "system"
                                prefs.edit().putString("theme_pref", "system").apply()
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AmberGlow,
                                activeContentColor = Amber,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = TextSecondary,
                                activeBorderColor = AmberDim,
                                inactiveBorderColor = GlassBorder
                            )
                        ) {
                            Text("Système")
                        }
                        SegmentedButton(
                            selected = themePref == "dark",
                            onClick = {
                                themePref = "dark"
                                prefs.edit().putString("theme_pref", "dark").apply()
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AmberGlow,
                                activeContentColor = Amber,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = TextSecondary,
                                activeBorderColor = AmberDim,
                                inactiveBorderColor = GlassBorder
                            )
                        ) {
                            Text("Sombre")
                        }
                    }
                }
            }
        }

        // ── Cache des vignettes ───────────────────────────────────────────────
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CleaningServices, null, tint = Amber, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Cache des vignettes", style = MaterialTheme.typography.titleMedium)
                    Text("Vider le cache d'images et de vignettes vidéo local", style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    try {
                        java.io.File(context.cacheDir, "coil_thumbnails").deleteRecursively()
                    } catch (_: Exception) {}
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.DeleteSweep, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Vider le cache")
            }
        }

        // ── À propos ───────────────────────────────────────────────────────────
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Info, null, tint = Amber, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("À propos", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "VideoBrowser est un explorateur et lecteur multimédia avancé, privé et sécurisé. " +
                        "Toutes les métadonnées et tags restent stockés localement sur votre appareil.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

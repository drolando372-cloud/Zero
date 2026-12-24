package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.GraphicsQuality
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun OptionsDialog(
    graphicsQuality: GraphicsQuality,
    musicEnabled: Boolean,
    musicVolume: Float,
    sfxVolume: Float,
    autoSaveEveryEras: Int,
    onGraphicsQualityChange: (GraphicsQuality) -> Unit,
    onMusicEnabledChange: (Boolean) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onAutoSaveIntervalChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC02060F))
            .clickable(onClick = onDismiss)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF60E1930), Color(0xF0060C18))))
                .border(1.5.dp, OrbitalCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(22.dp))
                    Text(
                        "Opciones de Astra Imperium",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("options_close_btn")) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar opciones", tint = TextMuted)
                }
            }

            // Calidad gráfica
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Calidad gráfica planetaria",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = SolarAmber
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf(
                        GraphicsQuality.LOW to "Baja",
                        GraphicsQuality.MEDIUM to "Media",
                        GraphicsQuality.HIGH to "Alta"
                    )
                    options.forEach { (q, label) ->
                        val selected = graphicsQuality == q
                        FilterChip(
                            selected = selected,
                            onClick = { onGraphicsQualityChange(q) },
                            label = {
                                Text(
                                    label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quality_chip_${q.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrbitalCyan.copy(alpha = 0.25f),
                                selectedLabelColor = OrbitalCyan,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CosmicGlassHairline,
                                selectedBorderColor = OrbitalCyan
                            )
                        )
                    }
                }
                Text(
                    text = when (graphicsQuality) {
                        GraphicsQuality.LOW -> "Máxima fluidez en dispositivos modestos."
                        GraphicsQuality.MEDIUM -> "Equilibrio entre nitidez orbital y velocidad."
                        GraphicsQuality.HIGH -> "Texturas planetarias, anillos y lunas en alta definición."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Banda sonora y volumen
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x5506101E))
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = BioEmerald, modifier = Modifier.size(18.dp))
                        Text(
                            "Banda sonora",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                    Switch(
                        checked = musicEnabled,
                        onCheckedChange = onMusicEnabledChange,
                        modifier = Modifier.testTag("options_music_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF041016),
                            checkedTrackColor = BioEmerald,
                            uncheckedTrackColor = CosmicOutline.copy(alpha = 0.35f)
                        )
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Volumen de música", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${(musicVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = BioEmerald)
                    }
                    Slider(
                        value = musicVolume,
                        onValueChange = onMusicVolumeChange,
                        enabled = musicEnabled,
                        modifier = Modifier.testTag("options_music_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = BioEmerald,
                            activeTrackColor = BioEmerald,
                            inactiveTrackColor = CosmicOutline.copy(alpha = 0.35f)
                        )
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(16.dp))
                            Text("Volumen de efectos", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Text("${(sfxVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = OrbitalCyan)
                    }
                    Slider(
                        value = sfxVolume,
                        onValueChange = onSfxVolumeChange,
                        modifier = Modifier.testTag("options_sfx_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = OrbitalCyan,
                            activeTrackColor = OrbitalCyan,
                            inactiveTrackColor = CosmicOutline.copy(alpha = 0.35f)
                        )
                    )
                }
            }

            // Autoguardado
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                    Text(
                        "Guardado automático",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SolarAmber
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Off", 25 to "25 eras", 50 to "50 eras", 100 to "100 eras").forEach { (eras, label) ->
                        val selected = autoSaveEveryEras == eras
                        FilterChip(
                            selected = selected,
                            onClick = { onAutoSaveIntervalChange(eras) },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("autosave_chip_$eras"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarAmber.copy(alpha = 0.25f),
                                selectedLabelColor = SolarAmber,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CosmicGlassHairline,
                                selectedBorderColor = SolarAmber
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("options_done_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrbitalCyan, contentColor = Color(0xFF040B16))
            ) {
                Text("Guardar y cerrar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

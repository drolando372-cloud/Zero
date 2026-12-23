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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.SaveSlotInfo
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicGlassBorder
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SaveLoadSlotsDialog(
    isSaveMode: Boolean,
    slots: List<SaveSlotInfo>,
    onSaveToSlot: (Int) -> Unit,
    onLoadFromSlot: (Int) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeMode by remember { mutableStateOf(isSaveMode) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030712).copy(alpha = 0.78f))
            .clickable(onClick = onDismiss)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF50E1830), Color(0xEE080F1E))))
                .border(1.2.dp, if (activeMode) OrbitalCyan.copy(alpha = 0.7f) else SolarAmber.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera con selector Guardar / Cargar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CosmicBackground.copy(alpha = 0.8f))
                        .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    GlassSegmentPill(
                        label = "Guardar",
                        selected = activeMode,
                        accent = OrbitalCyan,
                        onClick = { activeMode = true },
                        horizontalPadding = 12.dp,
                        modifier = Modifier.testTag("save_tab_button")
                    )
                    GlassSegmentPill(
                        label = "Cargar",
                        selected = !activeMode,
                        accent = SolarAmber,
                        onClick = { activeMode = false },
                        horizontalPadding = 12.dp,
                        modifier = Modifier.testTag("load_tab_button")
                    )
                }

                IconButton(onClick = onDismiss, modifier = Modifier.testTag("save_load_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = TextMuted)
                }
            }

            Text(
                text = if (activeMode) "Elige una ranura para registrar el universo actual" else "Elige una ranura para restaurar tu simulación",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            // Lista de 3 ranuras
            val displaySlots = (1..3).map { idx ->
                slots.firstOrNull { it.slot == idx } ?: SaveSlotInfo(slot = idx, exists = false, summary = "Ranura $idx vacía")
            }

            displaySlots.forEach { slotInfo ->
                val cardBorder = when {
                    slotInfo.exists -> if (activeMode) OrbitalCyan.copy(alpha = 0.5f) else BioEmerald.copy(alpha = 0.5f)
                    else -> CosmicGlassBorder
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF091224).copy(alpha = 0.85f))
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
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
                            Text(
                                text = "RANURA ${slotInfo.slot}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = if (slotInfo.exists) OrbitalCyan else TextMuted
                            )
                            if (slotInfo.exists) {
                                Text(
                                    text = slotInfo.timestamp,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }

                        if (slotInfo.exists) {
                            IconButton(
                                onClick = { onDeleteSlot(slotInfo.slot) },
                                modifier = Modifier.testTag("delete_slot_${slotInfo.slot}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Eliminar ranura", tint = SolarCrimson.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (slotInfo.exists) {
                        Text(
                            text = slotInfo.summary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    } else {
                        Text(
                            text = "Ranura vacía · Sin datos guardados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (activeMode) {
                            Button(
                                onClick = { onSaveToSlot(slotInfo.slot) },
                                modifier = Modifier.testTag("save_to_slot_${slotInfo.slot}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OrbitalCyan,
                                    contentColor = Color(0xFF020C17)
                                )
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (slotInfo.exists) "Sobrescribir" else "Guardar Aquí", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onLoadFromSlot(slotInfo.slot) },
                                enabled = slotInfo.exists,
                                modifier = Modifier.testTag("load_from_slot_${slotInfo.slot}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BioEmerald,
                                    contentColor = Color(0xFF020C17),
                                    disabledContainerColor = CosmicBackground,
                                    disabledContentColor = TextMuted
                                )
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Cargar Partida", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

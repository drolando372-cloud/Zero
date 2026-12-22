package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class MissionAdvisorStep(
    val badge: String,
    val title: String,
    val body: String,
    val actionHint: String,
    val icon: ImageVector,
    val accent: Color
)

/**
 * Guía interactiva no intrusiva ("Asesor de Misión") en 4 pasos claros sobre el objetivo,
 * instalaciones graduales, ritmo 0.5x–3x, árboles ramificados y vecinos IA.
 */
@Composable
fun IntroTutorialOverlay(
    stepIndex: Int,
    onSelectStep: (Int) -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        MissionAdvisorStep(
            badge = "PASO 1/4 · OBJETIVO Y DIAGNÓSTICO",
            title = "Haz habitable tu mundo desde cero",
            body = "Tu planeta empieza desolado. Arriba verás su estado vital y prioridad actual, y con el botón «Resumen» abres las barras Rojo → Verde → Rojo (Temperatura, Presión, Agua y Oxígeno) para ver hacia dónde evoluciona cada era.",
            actionHint = "Meta inicial: lleva Temp., Presión y Agua hacia la zona verde.",
            icon = Icons.Filled.TrackChanges,
            accent = OrbitalCyan
        ),
        MissionAdvisorStep(
            badge = "PASO 2/4 · INSTALACIONES GRADUALES",
            title = "Terraforma con infraestructura real",
            body = "Ya no hay botones mágicos instantáneos. En la pestaña «Instalaciones» del panel izquierdo enciendes o reduces instalaciones graduales (Calefactor, Radiadores, Presurizador, Condensador Hídrico, etc.) que transforman el planeta era tras era.",
            actionHint = "El Nivel 1 de cada instalación no cuesta Biomasa: úsalo en Era 0.",
            icon = Icons.Filled.Build,
            accent = SolarAmber
        ),
        MissionAdvisorStep(
            badge = "PASO 3/4 · RITMO Y ÁRBOL DE 67 NODOS",
            title = "Avanza eras y abre los árboles completos",
            body = "Abajo controlas la velocidad (Pausa II, 0.5x, 1x, 2x o 3x) mientras el globo rota al ritmo de las eras. Desde «Árbol Bio» y «Árbol Civ.» accedes a los mapas ramificados completos con lunas, anillos, biología, ciencia espacial y el Anillo de Dyson.",
            actionHint = "Cuando las condiciones sean estables, pulsa «Chispa Prebiótica».",
            icon = Icons.Filled.AccountTree,
            accent = BioEmerald
        ),
        MissionAdvisorStep(
            badge = "PASO 4/4 · CIVILIZACIÓN Y VECINOS IA",
            title = "Funda ciudades y relaciona tu imperio",
            body = "Al llegar a la Etapa 6 despertarás Cultura, doctrinas y ciudades vivas visibles sobre la superficie del globo. También puedes inspeccionar los planetas IA vecinos en modo lectura o negociar con ellos en «Imperio».",
            actionHint = "Reabre este asesor en cualquier momento con el botón «?» arriba.",
            icon = Icons.Filled.Public,
            accent = OrbitalCyan
        )
    )

    val safeIdx = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIdx]

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 470.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF50E1B33), Color(0xEE070E1C))))
                .border(1.3.dp, step.accent.copy(alpha = 0.80f), RoundedCornerShape(20.dp))
                .clickable(enabled = true) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Icon(step.icon, contentDescription = null, tint = step.accent, modifier = Modifier.size(18.dp))
                    StatusPill(text = step.badge, accent = step.accent)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tutorial_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar guía", tint = TextMuted)
                }
            }

            Text(
                text = step.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            Text(
                text = step.body,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CosmicGlass)
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = step.accent, modifier = Modifier.size(15.dp))
                Text(
                    text = step.actionHint,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tutorial_skip")
                ) {
                    Text("Omitir", color = TextMuted)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in steps.indices) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectStep(i) }
                                .padding(horizontal = 2.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = if (i == safeIdx) 20.dp else 8.dp, height = 7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (i == safeIdx) step.accent else TextMuted.copy(alpha = 0.4f))
                            )
                        }
                    }
                }

                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .testTag(if (safeIdx < steps.lastIndex) "tutorial_next" else "tutorial_done"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (safeIdx < steps.lastIndex) step.accent else BioEmerald,
                        contentColor = Color(0xFF06101D)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                ) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = if (safeIdx < steps.lastIndex) "Siguiente" else "Comenzar",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

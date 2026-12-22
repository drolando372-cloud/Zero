package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private data class SpotlightStep(
    val badge: String,
    val title: String,
    val actionHint: String,
    val icon: ImageVector,
    val pointerIcon: ImageVector,
    val accent: Color,
    val alignment: Alignment,
    val pointVertical: Boolean
)

/**
 * Guía interactiva ligera ("Spotlight"):
 * nunca tapa el control que explica, se ancla a un lado con flecha pulsante
 * y avanza automáticamente cuando el jugador activa la acción señalada.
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
        SpotlightStep(
            badge = "1/4 · RITMO",
            title = "Pon el tiempo en marcha",
            actionHint = "Pulsa «1x» o «2x» abajo para que tu núcleo acumule Energía Planetaria.",
            icon = Icons.Filled.PlayArrow,
            pointerIcon = Icons.Filled.ArrowDownward,
            accent = SolarAmber,
            alignment = Alignment.BottomEnd,
            pointVertical = true
        ),
        SpotlightStep(
            badge = "2/4 · FORMA DEL MUNDO",
            title = "Moldea tu núcleo estéril",
            actionHint = "Toca «Árbol» a la izquierda y elige si serás Rocoso, Océano, Helado, Volcánico o Gigante Gaseoso.",
            icon = Icons.Filled.AccountTree,
            pointerIcon = Icons.AutoMirrored.Filled.ArrowBack,
            accent = OrbitalCyan,
            alignment = Alignment.Center,
            pointVertical = false
        ),
        SpotlightStep(
            badge = "3/4 · INSTALACIONES",
            title = "Ajusta el clima poco a poco",
            actionHint = "Pulsa «+» en una instalación gradual. Todas tienen costo real en Ene.P o Biomasa.",
            icon = Icons.Filled.Build,
            pointerIcon = Icons.AutoMirrored.Filled.ArrowBack,
            accent = BioEmerald,
            alignment = Alignment.CenterEnd,
            pointVertical = false
        ),
        SpotlightStep(
            badge = "4/4 · TU SISTEMA ESTELAR",
            title = "Explora tus mundos vecinos",
            actionHint = "Toca «Sistema» arriba para ver tu estrella y las civilizaciones IA que crecen con tus mismas reglas.",
            icon = Icons.Filled.Public,
            pointerIcon = Icons.Filled.ArrowUpward,
            accent = OrbitalCyan,
            alignment = Alignment.TopEnd,
            pointVertical = true
        )
    )

    val safeIdx = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIdx]

    val bobTransition = rememberInfiniteTransition(label = "spotlight_bob")
    val bob by bobTransition.animateFloat(
        initialValue = -4f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(720),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_px"
    )

    // No bloqueamos los clics fuera de la tarjeta para que el jugador pueda activar el botón real
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(
                start = if (safeIdx == 1) 180.dp else 14.dp,
                end = 14.dp,
                top = if (safeIdx == 3) 62.dp else 14.dp,
                bottom = if (safeIdx == 0) 64.dp else 14.dp
            ),
        contentAlignment = step.alignment
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 240.dp, max = 300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF20D1B32), Color(0xEC070E1C))))
                .border(1.5.dp, step.accent.copy(alpha = 0.88f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = step.pointerIcon,
                        contentDescription = null,
                        tint = step.accent,
                        modifier = Modifier
                            .size(17.dp)
                            .offset {
                                if (step.pointVertical) IntOffset(0, bob.roundToInt())
                                else IntOffset(bob.roundToInt(), 0)
                            }
                    )
                    StatusPill(text = step.badge, accent = step.accent)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tutorial_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar guía", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }

            Text(
                text = step.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            Text(
                text = step.actionHint,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tutorial_skip"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("Omitir", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }

                Button(
                    onClick = {
                        if (safeIdx < steps.lastIndex) onSelectStep(safeIdx + 1)
                        else onNext()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .testTag(if (safeIdx < steps.lastIndex) "tutorial_next" else "tutorial_done"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (safeIdx < steps.lastIndex) step.accent else BioEmerald,
                        contentColor = Color(0xFF06101D)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (safeIdx < steps.lastIndex) "Siguiente" else "Listo",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

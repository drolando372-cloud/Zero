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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private data class TutorialPage(
    val stepTitle: String,
    val headline: String,
    val body: String,
    val tip: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun IntroTutorialOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = remember {
        listOf(
            TutorialPage(
                stepTitle = "1/3 · Tiempo, Pausa y Globo 3D",
                headline = "Controla el ritmo de las eras",
                body = "El planeta inicia en Pausa para que observes sus datos. Pulsa 1x–5x abajo para avanzar en el tiempo, y arrastra el globo con el dedo para inspeccionarlo en 3D incluso en pausa.",
                tip = "El reloj superior muestra el Eón geológico o año de tu civilización.",
                icon = Icons.Filled.PlayArrow,
                accent = SolarAmber
            ),
            TutorialPage(
                stepTitle = "2/3 · Proyectos y Decisiones",
                headline = "Moldea el mundo y decide su rumbo",
                body = "Usa los proyectos de «Acciones» según la etapa actual: al principio equilibras clima, fallas tectónicas, agua, atmósfera y escudo magnético; luego inicias «Chispa Prebiótica» y guías dilemas clave.",
                tip = "Cada falla tectónica, impacto o mejora deja marcas visibles sobre el planeta.",
                icon = Icons.Filled.Public,
                accent = OrbitalCyan
            ),
            TutorialPage(
                stepTitle = "3/3 · Árbol Evolutivo y Colonias",
                headline = "Expande vida, ciencia y nuevos soles",
                body = "En «Evolución» verás el árbol conectado: la Biomasa impulsa nichos y biología (Etapas 1–5) y la Ciencia despierta en la Etapa 6. Al llegar a la Era Espacial colonizas otros planetas y sistemas estelares.",
                tip = "Puedes reabrir esta guía cuando quieras desde el botón «?» arriba.",
                icon = Icons.Filled.AccountTree,
                accent = BioEmerald
            )
        )
    }

    var pageIndex by remember { mutableIntStateOf(0) }
    val page = pages[pageIndex]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF03060E).copy(alpha = 0.68f))
            .clickable(enabled = false) { }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xEC101B32), Color(0xE208101E))))
                .border(1.2.dp, page.accent.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(page.icon, contentDescription = null, tint = page.accent, modifier = Modifier.size(20.dp))
                    StatusPill(text = page.stepTitle, accent = page.accent)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tutorial_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar guía", tint = TextMuted)
                }
            }

            Text(
                text = page.headline,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            Text(
                text = page.body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicGlass)
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (pageIndex == 2) Icons.Filled.RocketLaunch else Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = page.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = page.tip,
                    style = MaterialTheme.typography.labelSmall,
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
                    for (i in pages.indices) {
                        Box(
                            modifier = Modifier
                                .size(width = if (i == pageIndex) 18.dp else 7.dp, height = 7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (i == pageIndex) page.accent else TextMuted.copy(alpha = 0.4f))
                        )
                    }
                }

                if (pageIndex < pages.lastIndex) {
                    Button(
                        onClick = { pageIndex += 1 },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("tutorial_next"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = page.accent,
                            contentColor = Color(0xFF06101D)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    ) {
                        Text("Siguiente", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("tutorial_done"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BioEmerald,
                            contentColor = Color(0xFF06101D)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    ) {
                        Spacer(Modifier.width(2.dp))
                        Text("¡Entendido!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

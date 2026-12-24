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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt

@Composable
fun WelcomeDialog(
    planetName: String,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD002060F))
            .clickable(enabled = false) {}
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF60E1930), Color(0xF2060C18))))
                .border(1.5.dp, SolarAmber.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(22.dp))
                Text(
                    "BIENVENIDO A ASTRA IMPERIUM",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = SolarAmber
                )
            }
            Text(
                text = "Tu mundo natal $planetName acaba de entrar en la historia. Tu objetivo es hacerlo evolucionar a través de las eras hasta liderar el sector estelar.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            WelcomeStepRow(
                icon = Icons.Filled.Science,
                tint = OrbitalCyan,
                title = "1. Investiga tu camino",
                body = "Abre el Árbol Tecnológico para estabilizar el planeta y elegir el linaje de vida que desbloqueará tu biología y civilización."
            )
            WelcomeStepRow(
                icon = Icons.Filled.Explore,
                tint = BioEmerald,
                title = "2. Descubre otros sistemas",
                body = "Usa la vista Sistema para observar órbitas fijas, carriles tácticos curvos y puertas de salto hacia mundos vecinos."
            )
            WelcomeStepRow(
                icon = Icons.Filled.Handshake,
                tint = SolarAmber,
                title = "3. Diplomacia y coaliciones",
                body = "Comercia, forma alianzas o vigila la amenaza: si atacas sin freno o destruyes lunas, las IA formarán coaliciones en tu contra."
            )
            WelcomeStepRow(
                icon = Icons.Filled.RocketLaunch,
                tint = VioletDebt,
                title = "4. Flotas y asedio de lunas",
                body = "Las lunas fortificadas protegen los planetas. Conquístalas con flotas y ejércitos o destrúyelas con bombardeo orbital."
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("welcome_start_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = Color(0xFF041016))
            ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Comenzar campaña", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WelcomeStepRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x55081224))
            .border(1.dp, CosmicGlassHairline, RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp).padding(top = 2.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
            Text(body, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ExoplanetPreset
import com.example.core.LifeBranch
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun LifeBranchDialog(
    planetName: String,
    planetTypeLabel: String,
    planetType: String = "",
    branches: List<LifeBranch>,
    onSelectBranch: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF03060E).copy(alpha = 0.68f))
            .clickable(enabled = false) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xEA101A30), Color(0xE009101E))))
                .border(1.dp, BioEmerald.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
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
                    Icon(
                        imageVector = lifeBranchIcon(branches.firstOrNull()?.id ?: "", planetType),
                        contentDescription = null,
                        tint = planetAccentColor(planetType),
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Elige el linaje de $planetName",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Adaptado a clima y tipo: $planetTypeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("life_branch_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar selector de vida", tint = TextMuted)
                }
            }

            branches.forEach { branch ->
                val swatch = Color(branch.floraRgb.first, branch.floraRgb.second, branch.floraRgb.third)
                val citySwatch = Color(branch.cityRgb.first, branch.cityRgb.second, branch.cityRgb.third)
                val bioBonus = String.format(Locale.US, "×%.2f Biomasa", branch.biomassMult)
                val culBonus = String.format(Locale.US, "×%.2f Cultura", branch.scienceMult)
                val bgDrawable = when {
                    branch.id.contains("violet") || branch.id.contains("silicon") || branch.id.contains("uv") ->
                        R.drawable.img_card_uv_pigment_1797992380005
                    branch.id.contains("pelagic") || branch.id.contains("coral") || branch.id.contains("cryo") || planetType == ExoplanetPreset.OCEAN.id || planetType == ExoplanetPreset.ICE.id ->
                        R.drawable.img_card_algae_reef_1797923437820
                    branch.id.contains("basalt") || branch.id.contains("thermal") || planetType == ExoplanetPreset.VOLCANIC.id ->
                        R.drawable.img_card_prehistoric_fauna_1797923437470
                    else -> R.drawable.img_card_biosphere_forest_1797923438825
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.2.dp, swatch.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                        .clickable { onSelectBranch(branch.id) }
                        .testTag("life_branch_${branch.id}")
                ) {
                    Image(
                        painter = painterResource(id = bgDrawable),
                        contentDescription = branch.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.24f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE80A1324), Color(0xCD0E192E), swatch.copy(alpha = 0.16f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                LifeEmblemCanvas(
                                    branchId = branch.id,
                                    planetType = planetType,
                                    primaryColor = swatch,
                                    secondaryColor = citySwatch,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = branch.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                            }
                            StatusPill(text = branch.shortTag, accent = swatch)
                        }
                        Text(
                            text = branch.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = bioBonus, accent = BioEmerald)
                            StatusPill(text = culBonus, accent = OrbitalCyan)
                            StatusPill(text = branch.traitLabel, accent = SolarAmber)
                        }
                    }
                }
            }
        }
    }
}

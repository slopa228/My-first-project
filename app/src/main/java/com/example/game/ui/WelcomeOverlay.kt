package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MistMuted
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.OceanSurfaceBorder
import com.example.ui.theme.SeafoamPrimary

/**
 * Landscape-optimized title screen floating over the LIVE animated ocean simulation.
 * Uses horizontal asymmetric split so ships riding waves remain clearly visible in the viewport.
 */
@Composable
fun WelcomeOverlay(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF03101A).copy(alpha = 0.72f),
                        Color(0xFF03101A).copy(alpha = 0.16f),
                        Color(0xFF03101A).copy(alpha = 0.42f),
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 28.dp, vertical = 20.dp),
    ) {
        // Left-aligned hero title block
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 390.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = OceanSurface.copy(alpha = 0.76f),
                border = BorderStroke(1.dp, SeafoamPrimary.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = "ГИДРОДИНАМИЧЕСКАЯ ПЕСОЧНИЦА",
                    style = MaterialTheme.typography.labelSmall,
                    color = SeafoamPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            Text(
                text = "МОРСКОЙ ПОЛИГОН",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 38.sp),
                color = Color.White,
            )
            Text(
                text = "Открытый океан, живые волны, 7 классов кораблей и физика затопления",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFD6E9F2),
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeatureChip(Icons.Rounded.Waves, "Физика волн")
                FeatureChip(Icons.Rounded.DirectionsBoat, "7 кораблей")
                FeatureChip(Icons.Rounded.Public, "Открытый мир")
            }
        }

        // Bottom-right bold CTA cluster keeping the center/upper ocean & ships unobstructed
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .widthIn(max = 260.dp)
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("start_game_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SeafoamPrimary,
                    contentColor = Color(0xFF032320),
                ),
                shape = RoundedCornerShape(18.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "В МОРЕ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Text(
                text = "Горизонтальный режим • 60 FPS",
                style = MaterialTheme.typography.labelSmall,
                color = MistMuted,
            )
        }
    }
}

@Composable
private fun FeatureChip(
    icon: ImageVector,
    label: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = OceanSurface.copy(alpha = 0.76f),
        border = BorderStroke(1.dp, OceanSurfaceBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SeafoamPrimary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

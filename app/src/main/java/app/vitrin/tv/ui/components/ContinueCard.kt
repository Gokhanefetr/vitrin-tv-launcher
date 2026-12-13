package app.vitrin.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vitrin.tv.R
import app.vitrin.tv.data.AppItem
import app.vitrin.tv.data.AppVisuals
import app.vitrin.tv.ui.theme.ProColors
import app.vitrin.tv.ui.theme.blendOpaque

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ContinueCard(
    app: AppItem,
    visuals: AppVisuals?,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
    canReceiveFocus: Boolean = true
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val artworkShape = remember { RoundedCornerShape(12.dp) }
    val cardGradient = remember(visuals?.accentColorArgb) {
        val tintColor = visuals?.accentColorArgb?.let { Color(it) } ?: Color(0xFF1A2A42)
        Brush.horizontalGradient(
            colors = listOf(
                blendOpaque(tintColor, ProColors.SurfaceCard, 0.34f),
                ProColors.SurfaceCard
            )
        )
    }
    val artworkGradient = remember(visuals?.accentColorArgb) {
        val tintColor = visuals?.accentColorArgb?.let { Color(it) } ?: Color(0xFF1A2A42)
        Brush.linearGradient(
            colors = listOf(
                blendOpaque(tintColor, Color(0xFF0E1420), 0.65f),
                Color(0xFF0E1420)
            )
        )
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .width(488.dp)
            .height(136.dp)
            .focusProperties { canFocus = canReceiveFocus }
            .onFocusChanged { state ->
                if (state.isFocused) {
                    onFocused()
                }
            },
        shape = ClickableSurfaceDefaults.shape(shape = cardShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.035f, pressedScale = 1.01f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, ProColors.BorderSubtle),
                shape = cardShape
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, ProColors.BorderFocused),
                shape = cardShape
            )
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = ProColors.SurfaceCard,
            focusedContainerColor = ProColors.SurfaceCardFocused
        ),
        glow = ClickableSurfaceDefaults.glow(
            glow = Glow.None,
            focusedGlow = Glow.None,
            pressedGlow = Glow.None
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardGradient)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 16:9 Artwork / Banner Container
                Box(
                    modifier = Modifier
                        .width(192.dp)
                        .fillMaxHeight()
                        .clip(artworkShape)
                        .background(artworkGradient),
                    contentAlignment = Alignment.Center
                ) {
                    val banner = visuals?.banner
                    val icon = visuals?.icon
                    when {
                        banner != null -> {
                            Image(
                                bitmap = banner,
                                contentDescription = app.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        icon != null -> {
                            Image(
                                bitmap = icon,
                                contentDescription = app.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                        else -> {
                            Text(
                                text = app.label.take(1).uppercase(),
                                color = ProColors.TextPrimary,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(20.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.continue_label),
                        color = ProColors.Accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        color = ProColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(ProColors.SurfacePillHighlight, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = ProColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.continue_press_ok),
                            color = ProColors.TextPrimarySoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

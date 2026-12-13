package app.vitrin.tv.ui.components

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
fun AppTile(
    app: AppItem,
    visuals: AppVisuals?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
    tileWidth: Dp = 156.dp,
    tileHeight: Dp = 88.dp,
    showFavoriteBadge: Boolean = false,
    canReceiveFocus: Boolean = true,
    surfaceFocusRequester: FocusRequester? = null
) {
    // Keep focus state unread in AppTile body so focus changes only recompose AppTileLabel
    val isFocusedState = remember { mutableStateOf(false) }
    val cardShape = remember { RoundedCornerShape(12.dp) }
    val fallbackBrush = remember(visuals?.accentColorArgb) {
        val tintColor = visuals?.accentColorArgb?.let { Color(it) } ?: Color(0xFF1A2434)
        Brush.linearGradient(
            colors = listOf(
                blendOpaque(tintColor, ProColors.SurfaceCard, 0.55f),
                ProColors.SurfaceCard
            )
        )
    }

    Column(
        modifier = modifier.width(tileWidth),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier
                .width(tileWidth)
                .height(tileHeight)
                .then(
                    if (surfaceFocusRequester != null) Modifier.focusRequester(surfaceFocusRequester)
                    else Modifier
                )
                .focusProperties { canFocus = canReceiveFocus }
                .onFocusChanged { state ->
                    val focused = state.isFocused
                    if (isFocusedState.value != focused) {
                        isFocusedState.value = focused
                    }
                    if (focused) {
                        onFocused()
                    }
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyUp &&
                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MENU
                    ) {
                        onLongClick()
                        true
                    } else {
                        false
                    }
                },
            shape = ClickableSurfaceDefaults.shape(shape = cardShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f, pressedScale = 1.02f),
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
            Box(modifier = Modifier.fillMaxSize()) {
                val banner = visuals?.banner
                val icon = visuals?.icon
                if (banner != null) {
                    Image(
                        bitmap = banner,
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(fallbackBrush)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = app.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(40.dp)
                                )
                            } else {
                                Text(
                                    text = app.label.take(1).uppercase(),
                                    color = ProColors.TextPrimary,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (showFavoriteBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(20.dp)
                            .background(Color(0xFF0D121B), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = ProColors.Accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        AppTileLabel(
            label = app.label,
            isFocusedState = isFocusedState
        )
    }
}

@Composable
private fun AppTileLabel(
    label: String,
    isFocusedState: State<Boolean>
) {
    val isFocused = isFocusedState.value
    Text(
        text = label,
        color = if (isFocused) ProColors.TextPrimary else ProColors.TextSecondary,
        fontSize = 12.sp,
        fontWeight = if (isFocused) FontWeight.Medium else FontWeight.Normal,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

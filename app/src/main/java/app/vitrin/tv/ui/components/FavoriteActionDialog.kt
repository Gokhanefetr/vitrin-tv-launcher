package app.vitrin.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import app.vitrin.tv.ui.theme.ProColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun FavoriteActionDialog(
    app: AppItem,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstFocus = remember { FocusRequester() }
    val dialogShape = remember { RoundedCornerShape(16.dp) }

    LaunchedEffect(app.packageName) {
        runCatching { firstFocus.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB8000000)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .background(ProColors.SurfaceDrawer, dialogShape)
                .border(1.dp, ProColors.BorderSubtle, dialogShape)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = app.label,
                color = ProColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.favorite_edit_subtitle),
                color = ProColors.TextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            var assignedInitialFocus = false

            if (canMoveLeft) {
                assignedInitialFocus = true
                DialogOptionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    label = stringResource(R.string.action_move_left),
                    onClick = onMoveLeft,
                    modifier = Modifier.focusRequester(firstFocus)
                )
            }

            if (canMoveRight) {
                val mod = if (!assignedInitialFocus) {
                    assignedInitialFocus = true
                    Modifier.focusRequester(firstFocus)
                } else {
                    Modifier
                }
                DialogOptionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    label = stringResource(R.string.action_move_right),
                    onClick = onMoveRight,
                    modifier = mod
                )
            }

            val removeMod = if (!assignedInitialFocus) {
                Modifier.focusRequester(firstFocus)
            } else {
                Modifier
            }
            DialogOptionButton(
                icon = Icons.Rounded.DeleteOutline,
                label = stringResource(R.string.action_remove_favorite),
                onClick = onRemove,
                tint = ProColors.Danger,
                modifier = removeMod
            )

            DialogOptionButton(
                icon = Icons.Rounded.Close,
                label = stringResource(R.string.action_cancel),
                onClick = onDismiss
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DialogOptionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ProColors.TextPrimary
) {
    val shape = remember { RoundedCornerShape(10.dp) }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f, pressedScale = 1.0f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, ProColors.BorderSubtle), shape = shape),
            focusedBorder = Border(BorderStroke(2.dp, ProColors.BorderFocused), shape = shape)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleTextPrimary

@Composable
fun ShelfDirectionControls(
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    isCompactHeight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonSize = if (isCompactHeight) 44.dp else 48.dp
    val iconSize = if (isCompactHeight) 26.dp else 28.dp
    val buttonSpacing = if (isCompactHeight) 16.dp else 20.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShelfDirectionButton(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.cd_select_previous_app),
            enabled = canMoveLeft,
            buttonSize = buttonSize,
            iconSize = iconSize,
            onClick = onMoveLeft,
            modifier = Modifier.testTag("shelf_nav_left_button")
        )

        ShelfDirectionButton(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.cd_select_next_app),
            enabled = canMoveRight,
            buttonSize = buttonSize,
            iconSize = iconSize,
            onClick = onMoveRight,
            modifier = Modifier.testTag("shelf_nav_right_button")
        )
    }
}

@Composable
private fun ShelfDirectionButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    buttonSize: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (interactionSource, isFocused) = rememberConsoleFocusInteraction()
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isFocused && enabled -> Color.White
            enabled -> Color.White.copy(alpha = 0.16f)
            else -> Color.White.copy(alpha = 0.06f)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "shelfNavBtnBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused && enabled -> Color.White
            enabled -> Color.White.copy(alpha = 0.28f)
            else -> Color.White.copy(alpha = 0.12f)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "shelfNavBtnBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isFocused && enabled -> ConsoleObsidian
            enabled -> ConsoleTextPrimary.copy(alpha = 0.96f)
            else -> ConsoleTextPrimary.copy(alpha = 0.30f)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "shelfNavBtnTint"
    )

    val disabledInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(buttonSize)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .consoleTouchSheen(interactionSource, enabled = enabled)
            .focusProperties { canFocus = false }
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = onClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = disabledInteractionSource,
                        indication = null,
                        onClick = {}
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

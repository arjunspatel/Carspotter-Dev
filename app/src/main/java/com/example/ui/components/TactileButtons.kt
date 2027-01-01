package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltAccentDark
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PorcelainSurface
import com.example.ui.theme.PureWhite

/**
 * Single primary 3D tactile action button used once per screen or modal.
 * Renders a crisp flat face resting on a darker bottom bevel lip without heavy shadows.
 */
@Composable
fun TactilePrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = CobaltAccent,
    lipColor: Color = CobaltAccentDark,
    contentColor: Color = PureWhite,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lipHeight by animateDpAsState(
        targetValue = if (!enabled || isPressed) 0.dp else 3.dp,
        label = "tactile_lip"
    )
    val topOffset by animateDpAsState(
        targetValue = if (enabled && isPressed) 3.dp else 0.dp,
        label = "tactile_press_offset"
    )

    val faceColor = if (enabled) containerColor else PorcelainSurface
    val activeLipColor = if (enabled) lipColor else HairlineBorder
    val fgColor = if (enabled) contentColor else InkMuted

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource)
            .padding(top = topOffset)
            .clip(RoundedCornerShape(6.dp))
            .background(activeLipColor)
            .padding(bottom = lipHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 45.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(faceColor)
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides fgColor) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

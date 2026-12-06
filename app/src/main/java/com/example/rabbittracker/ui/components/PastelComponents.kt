package com.example.rabbittracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rabbittracker.ui.theme.LocalRabbitColors

val PastelCardShape = RoundedCornerShape(24.dp)
val PastelChipShape = RoundedCornerShape(50)

/** The soft card used by every screen: 24dp corners, 16-20dp padding. */
@Composable
fun PastelCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp,
    containerColor: androidx.compose.ui.graphics.Color? = null,
    onClick: (() -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape = PastelCardShape,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalRabbitColors.current
    val surface = containerColor ?: tokens.cardSurface
    val base = modifier
        .then(
            if (!tokens.isDark) {
                Modifier.shadow(
                    elevation = 9.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = tokens.cardShadow,
                    spotColor = tokens.cardShadow
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(surface)
        .then(
            if (tokens.isDark) {
                Modifier.border(1.dp, tokens.cardBorder, shape)
            } else {
                Modifier
            }
        )
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)

    Column(
        modifier = base.padding(contentPadding),
        content = content
    )
}

/** Letterspaced uppercase section label. */
@Composable
fun PastelSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp
        ),
        color = LocalRabbitColors.current.sectionLabel,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Soft chip used by category / filter pickers. */
@Composable
fun PastelChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = LocalRabbitColors.current
    val background = if (selected) tokens.accent else tokens.cardSurface
    val contentColor = if (selected) tokens.onAccent else tokens.primaryText
    Row(
        modifier = modifier
            .clip(PastelChipShape)
            .background(background)
            .then(
                if (selected) {
                    Modifier
                } else {
                    Modifier.border(1.dp, tokens.subtleBorder, PastelChipShape)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailing()
        }
    }
}

/** Round habit checkbox: accent fill + white tick, or an empty bordered circle. */
@Composable
fun RoundCheckbox(
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp
) {
    val tokens = LocalRabbitColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (checked) tokens.accent else tokens.cardSurface)
            .then(
                if (checked) {
                    Modifier
                } else {
                    Modifier.border(1.5.dp, tokens.checkboxBorder, CircleShape)
                }
            )
            .semantics { role = Role.Checkbox }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = tokens.onAccent,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

/** Rounded-square pastel chip holding a habit's existing icon. */
@Composable
fun HabitIconChip(
    colorAccent: String,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    iconSize: Dp = 26.dp
) {
    val tint = habitChipColors(colorAccent)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.background),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint.content,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Large, friendly header used by the tab destinations. */
@Composable
fun PastelScreenHeader(
    title: String,
    userName: String,
    userPhotoPath: String,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalRabbitColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(12.dp))
        ProfileAvatar(
            userName = userName,
            userPhotoPath = userPhotoPath,
            size = 52.dp,
            onClick = onProfileClick
        )
    }
}

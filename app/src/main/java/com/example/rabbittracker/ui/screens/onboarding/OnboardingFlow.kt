package com.example.rabbittracker.ui.screens.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rabbittracker.ui.components.ProfileStore
import com.example.rabbittracker.ui.theme.Spacing

internal val OnboardingOrange = Color(0xFFE4572E)
private val OnboardingGreenLight = Color(0xFF16693D)
private val OnboardingGreenDark = Color(0xFF6EE7B7)

@Composable
fun OnboardingFlow(onFinished: () -> Unit) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(1) }
    var profileName by rememberSaveable { mutableStateOf(ProfileStore.getName(context)) }
    var profilePhotoPath by rememberSaveable { mutableStateOf(ProfileStore.getPhotoPath(context)) }

    val finishOnboarding: () -> Unit = {
        OnboardingGate.markDone(context)
        onFinished()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingBackground()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = Spacing.screenTop)
            ) {
                OnboardingTopBar(
                    step = step,
                    onBack = { if (step > 1) step-- },
                    onSkip = {
                        if (step < 4) step++ else finishOnboarding()
                    }
                )

                Spacer(modifier = Modifier.height(Spacing.medium))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (step) {
                        1 -> WelcomeStep(onGetStarted = { step = 2 })
                        2 -> ProfileStep(
                            initialName = profileName,
                            initialPhotoPath = profilePhotoPath,
                            onDraftChange = { name, photoPath ->
                                profileName = name
                                profilePhotoPath = photoPath
                            },
                            onContinue = { step = 3 }
                        )
                        3 -> NotificationsStep(onNext = { step = 4 })
                        4 -> ExactAlarmStep(onFinish = finishOnboarding)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingBackground() {
    val dark = isOnboardingDark()
    val peach = if (dark) {
        Color(0xFFFFDAB9).copy(alpha = 0.10f)
    } else {
        Color(0xFFFFD3BC).copy(alpha = 0.34f)
    }
    val mint = if (dark) {
        Color(0xFFB7F5D8).copy(alpha = 0.10f)
    } else {
        Color(0xFFCDEEDD).copy(alpha = 0.34f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .size(360.dp)
                .align(Alignment.TopEnd)
                .offset(x = 150.dp, y = (-160).dp)
                .background(
                    Brush.radialGradient(listOf(peach, Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(360.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-160).dp, y = 160.dp)
                .background(
                    Brush.radialGradient(listOf(mint, Color.Transparent)),
                    CircleShape
                )
        )
    }
}

@Composable
private fun OnboardingTopBar(
    step: Int,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal)
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .then(
                    if (step > 1) Modifier.clickable { onBack() } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (step > 1) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(Spacing.compact))

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val active = index < step
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (active) OnboardingOrange
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                )
            }
        }

        Spacer(modifier = Modifier.width(Spacing.micro))

        TextButton(
            onClick = onSkip,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 40.dp),
            contentPadding = PaddingValues(horizontal = Spacing.small)
        ) {
            Text(
                text = "Skip",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun isOnboardingDark(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
internal fun onboardingGreen(): Color =
    if (isOnboardingDark()) OnboardingGreenDark else OnboardingGreenLight

@Composable
internal fun OnboardingGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable () -> Unit
) {
    val dark = isOnboardingDark()
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.White.copy(alpha = if (dark) 0.08f else 0.55f),
        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = if (dark) 0.16f else 0.85f)
        ),
        shadowElevation = 2.dp
    ) {
        content()
    }
}

@Composable
internal fun OnboardingGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    OnboardingGlassSurface(modifier = modifier, shape = shape) {
        Column(content = content)
    }
}

@Composable
internal fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = OnboardingOrange,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = Spacing.large)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White
        )
    }
}

@Composable
internal fun OnboardingSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isOnboardingDark()
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = CircleShape,
        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = if (dark) 0.24f else 0.90f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White.copy(alpha = if (dark) 0.08f else 0.50f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = Spacing.large)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun OnboardingAllowedLine(text: String) {
    val green = onboardingGreen()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = green,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = green
        )
    }
}

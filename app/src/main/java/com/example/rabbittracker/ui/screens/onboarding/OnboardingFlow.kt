package com.example.rabbittracker.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.rabbittracker.ui.components.ProfileStore
import com.example.rabbittracker.ui.theme.Spacing
import com.example.rabbittracker.utils.tickVibrate

internal val OnboardingOrange = Color(0xFFE4572E)
private val OnboardingGreenLight = Color(0xFF16693D)
private val OnboardingGreenDark = Color(0xFF6EE7B7)

@Composable
fun OnboardingFlow(onFinished: () -> Unit) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(1) }
    var profileName by rememberSaveable { mutableStateOf(ProfileStore.getName(context)) }
    var profilePhotoPath by rememberSaveable { mutableStateOf(ProfileStore.getPhotoPath(context)) }

    val finishOnboarding: () -> Unit = {
        OnboardingGate.markDone(context)
        onFinished()
    }

    BackHandler(enabled = step > 1) {
        if (step > 1) step--
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingBackground(step = step)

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
                        when (step) {
                            2 -> step = 3
                            3, 4 -> finishOnboarding()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(Spacing.medium))

                AnimatedContent(
                    targetState = step,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    transitionSpec = {
                        val forward = targetState > initialState
                        val enter = slideInHorizontally(
                            animationSpec = tween(360, easing = FastOutSlowInEasing)
                        ) { fullWidth ->
                            if (forward) fullWidth / 4 else -fullWidth / 4
                        } + fadeIn(animationSpec = tween(300, delayMillis = 40))

                        val exit = slideOutHorizontally(
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) { fullWidth ->
                            if (forward) -fullWidth / 5 else fullWidth / 5
                        } + fadeOut(animationSpec = tween(200))

                        enter togetherWith exit
                    },
                    label = "onboardingStepTransition"
                ) { targetStep ->
                    when (targetStep) {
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
private fun OnboardingBackground(step: Int) {
    val dark = isOnboardingDark()
    val peach = if (dark) {
        Color(0xFFFFC5A1).copy(alpha = 0.11f)
    } else {
        Color(0xFFFFCEB3).copy(alpha = 0.42f)
    }
    val mint = if (dark) {
        Color(0xFFA7F3D0).copy(alpha = 0.09f)
    } else {
        Color(0xFFC6EEDB).copy(alpha = 0.40f)
    }
    val warmGlow = if (dark) {
        OnboardingOrange.copy(alpha = 0.06f)
    } else {
        Color(0xFFFFE5D6).copy(alpha = 0.35f)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "bgDrift")
    val drift by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgFloat"
    )
    val stepShift by animateFloatAsState(
        targetValue = (step - 1) * 14f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 120f),
        label = "bgStepShift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Top-right soft peach blob
        Box(
            modifier = Modifier
                .size(400.dp)
                .align(Alignment.TopEnd)
                .offset(x = 150.dp, y = (-160).dp)
                .graphicsLayer {
                    translationX = drift * 12f - stepShift
                    translationY = drift * 8f
                }
                .background(
                    Brush.radialGradient(listOf(peach, Color.Transparent)),
                    CircleShape
                )
        )
        // Bottom-left soft mint blob
        Box(
            modifier = Modifier
                .size(400.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-160).dp, y = 160.dp)
                .graphicsLayer {
                    translationX = -drift * 10f + stepShift
                    translationY = -drift * 12f
                }
                .background(
                    Brush.radialGradient(listOf(mint, Color.Transparent)),
                    CircleShape
                )
        )
        // Subtle ambient center-top warmth
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopCenter)
                .offset(y = 80.dp)
                .graphicsLayer {
                    scaleX = 1f + drift * 0.04f
                    scaleY = 1f + drift * 0.04f
                }
                .background(
                    Brush.radialGradient(listOf(warmGlow, Color.Transparent)),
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
    val showBackAndSkip = step > 1
    val controlsAlpha by animateFloatAsState(
        targetValue = if (showBackAndSkip) 1f else 0f,
        animationSpec = tween(220),
        label = "topControlsAlpha"
    )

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
                    if (showBackAndSkip) {
                        Modifier.clickable(role = Role.Button, onClick = onBack)
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer { alpha = controlsAlpha },
            contentAlignment = Alignment.Center
        ) {
            if (showBackAndSkip) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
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
                val fillFraction by animateFloatAsState(
                    targetValue = if (index < step) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
                    label = "segmentFill$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                                alpha = if (isOnboardingDark()) 0.7f else 0.85f
                            )
                        )
                ) {
                    if (fillFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fillFraction)
                                .clip(RoundedCornerShape(3.dp))
                                .background(OnboardingOrange)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(Spacing.micro))

        TextButton(
            onClick = onSkip,
            enabled = showBackAndSkip,
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                .graphicsLayer { alpha = controlsAlpha },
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
    shadowElevation: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = isOnboardingDark()
    val fillBrush = if (dark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.13f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.76f),
                Color.White.copy(alpha = 0.44f)
            )
        )
    }
    val borderBrush = if (dark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.52f)
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.35f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.35f else 0.08f)
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
internal fun OnboardingGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    shadowElevation: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    OnboardingGlassSurface(
        modifier = modifier,
        shape = shape,
        shadowElevation = shadowElevation
    ) {
        Column(content = content)
    }
}

@Composable
internal fun OnboardingHeroGlassCircle(
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = isOnboardingDark()
    Box(
        modifier = modifier.size(size + 32.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient peach halo behind the frosted circle
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            OnboardingOrange.copy(alpha = if (dark) 0.16f else 0.14f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )
        OnboardingGlassSurface(
            modifier = Modifier.size(size),
            shape = CircleShape,
            shadowElevation = 14.dp,
            content = content
        )
    }
}

@Composable
internal fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 450f),
        label = "primaryBtnScale"
    )

    Button(
        onClick = {
            context.tickVibrate()
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = OnboardingOrange,
            contentColor = Color.White,
            disabledContainerColor = OnboardingOrange.copy(alpha = 0.5f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp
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
    val context = LocalContext.current
    val dark = isOnboardingDark()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 450f),
        label = "secondaryBtnScale"
    )

    OnboardingGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    context.tickVibrate()
                    onClick()
                }
            ),
        shape = CircleShape,
        shadowElevation = if (dark) 2.dp else 4.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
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
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = green
        )
    }
}

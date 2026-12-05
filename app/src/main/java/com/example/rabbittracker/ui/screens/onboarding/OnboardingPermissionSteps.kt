package com.example.rabbittracker.ui.screens.onboarding

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.rabbittracker.R
import com.example.rabbittracker.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Permission state owned by the activity so it can be refreshed on resume. */
data class OnboardingPermissions(
    val notificationsGranted: Boolean = false,
    val exactAlarmsGranted: Boolean = false
)

val LocalOnboardingPermissions = staticCompositionLocalOf { OnboardingPermissions() }

fun readOnboardingPermissions(context: Context): OnboardingPermissions =
    OnboardingPermissions(
        notificationsGranted = notificationsGranted(context),
        exactAlarmsGranted = exactAlarmsGranted(context)
    )

private fun notificationsGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        // POST_NOTIFICATIONS is granted by default before Android 13.
        true
    }

private fun exactAlarmsGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        alarmManager?.canScheduleExactAlarms() == true
    } else {
        // Exact alarms are allowed by default before Android 12.
        true
    }

@Composable
fun NotificationsStep(
    onNext: () -> Unit
) {
    val context = LocalContext.current
    val providedGranted = LocalOnboardingPermissions.current.notificationsGranted
    var granted by remember(providedGranted) {
        mutableStateOf(providedGranted || notificationsGranted(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = notificationsGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Whatever the user chose, onboarding must continue.
        onNext()
    }

    PermissionStepLayout(
        icon = Icons.Rounded.Notifications,
        headline = "Reminders, right on time",
        description = "Rabbit sends a gentle reminder at the time you choose for each habit \u2014 with Done and Snooze right in the notification.",
        content = { MockNotificationCard() },
        footer = {
            AnimatedVisibility(
                visible = granted,
                enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(150))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OnboardingAllowedLine(text = "Notifications allowed")
                    Spacer(modifier = Modifier.height(Spacing.compact))
                }
            }

            OnboardingPrimaryButton(
                text = if (granted) "Continue" else "Allow notifications",
                onClick = {
                    if (granted) {
                        onNext()
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onNext()
                    }
                }
            )

            Spacer(modifier = Modifier.height(Spacing.micro))

            TextButton(onClick = onNext) {
                Text(
                    text = "Not now",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
fun ExactAlarmStep(
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val providedGranted = LocalOnboardingPermissions.current.exactAlarmsGranted
    var granted by remember(providedGranted) {
        mutableStateOf(providedGranted || exactAlarmsGranted(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = exactAlarmsGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    PermissionStepLayout(
        icon = Icons.Rounded.Alarm,
        headline = "Exact to the minute",
        description = "One Android permission lets your reminders ring at the exact minute you set \u2014 never late because the phone was idle.",
        content = { OfflinePill() },
        footer = {
            AnimatedVisibility(
                visible = granted,
                enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(150))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OnboardingAllowedLine(text = "Exact alarms allowed")
                    Spacer(modifier = Modifier.height(Spacing.compact))
                }
            }

            if (!granted) {
                OnboardingPrimaryButton(
                    text = "Allow exact alarms",
                    onClick = { openExactAlarmSettings(context) }
                )
                Spacer(modifier = Modifier.height(Spacing.small))
            }

            OnboardingSecondaryButton(
                text = "Start using Rabbit",
                onClick = onFinish
            )
        }
    )
}

@Composable
private fun PermissionStepLayout(
    icon: ImageVector,
    headline: String,
    description: String,
    content: @Composable () -> Unit,
    footer: @Composable () -> Unit
) {
    val iconProgress = remember { Animatable(0f) }
    val cardProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            iconProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 280f)
            )
        }
        launch {
            delay(100)
            cardProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.screenHorizontal)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(Spacing.medium))

                OnboardingHeroGlassCircle(
                    size = 120.dp,
                    modifier = Modifier.graphicsLayer {
                        val p = iconProgress.value
                        alpha = p
                        scaleX = 0.86f + 0.14f * p
                        scaleY = 0.86f + 0.14f * p
                    }
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = OnboardingOrange,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.large))

                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(Spacing.compact))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.small)
                )

                Spacer(modifier = Modifier.height(Spacing.large))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = cardProgress.value
                            alpha = p
                            translationY = (1f - p) * 18f
                        }
                ) {
                    content()
                }

                Spacer(modifier = Modifier.height(Spacing.large))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            footer()
            Spacer(modifier = Modifier.height(Spacing.medium))
        }
    }
}

@Composable
private fun MockNotificationCard() {
    OnboardingGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(Spacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_rabbit_logo),
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(Spacing.small))
                Text(
                    text = "Rabbit \u00b7 now",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(Spacing.small))

            Text(
                text = "Time for Morning Walk",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(Spacing.compact))

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                PreviewPill(
                    text = "Done",
                    container = OnboardingOrange.copy(alpha = 0.16f),
                    content = OnboardingOrange
                )
                PreviewPill(
                    text = "Snooze",
                    container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    content = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PreviewPill(
    text: String,
    container: Color,
    content: Color
) {
    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = content,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun OfflinePill() {
    val green = onboardingGreen()
    OnboardingGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = Spacing.medium,
                vertical = Spacing.compact
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = green,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(Spacing.small))
            Text(
                text = "Works fully offline. Your data never leaves your phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun openExactAlarmSettings(context: Context) {
    val packageUri = Uri.parse("package:${context.packageName}")
    try {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
        )
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            )
        } catch (_: Exception) {
            // Never block onboarding if the settings screen is unavailable.
        }
    }
}

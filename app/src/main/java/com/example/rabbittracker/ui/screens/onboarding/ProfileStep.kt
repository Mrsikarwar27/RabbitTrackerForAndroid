package com.example.rabbittracker.ui.screens.onboarding

import android.app.Activity
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rabbittracker.ui.components.ProfileStore
import com.example.rabbittracker.ui.theme.Spacing
import com.yalantis.ucrop.UCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ProfileStep(
    initialName: String,
    initialPhotoPath: String?,
    onDraftChange: (String, String?) -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var nameInput by remember { mutableStateOf(initialName) }
    var photoPath by remember { mutableStateOf(initialPhotoPath) }
    var photoVersion by remember { mutableIntStateOf(0) }
    var nameFocused by remember { mutableStateOf(false) }

    val photoBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = photoPath,
        key2 = photoVersion
    ) {
        value = withContext(Dispatchers.IO) {
            photoPath?.let { path ->
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
    }

    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val resultUri = result.data?.let { UCrop.getOutput(it) }
            if (resultUri != null) {
                ProfileStore.savePhoto(context, resultUri)?.let { savedPath ->
                    photoPath = savedPath
                    photoVersion++
                    onDraftChange(nameInput, savedPath)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val destinationUri = Uri.fromFile(File(context.cacheDir, "cropped_profile.jpg"))
            val options = UCrop.Options().apply {
                setCircleDimmedLayer(true)
                setShowCropGrid(false)
                setShowCropFrame(false)
                setFreeStyleCropEnabled(false)
                setToolbarColor(0xFFE4572E.toInt())
                setStatusBarColor(0xFFE4572E.toInt())
                setToolbarWidgetColor(android.graphics.Color.WHITE)
                setActiveControlsWidgetColor(0xFFE4572E.toInt())
                setDimmedLayerColor(0xBB000000.toInt())
                setToolbarTitle("Crop photo")
            }
            val launchedCrop = runCatching {
                val intent = UCrop.of(uri, destinationUri)
                    .withAspectRatio(1f, 1f)
                    .withMaxResultSize(512, 512)
                    .withOptions(options)
                    .getIntent(context)
                cropLauncher.launch(intent)
            }.isSuccess

            if (!launchedCrop) {
                ProfileStore.savePhoto(context, uri)?.let { savedPath ->
                    photoPath = savedPath
                    photoVersion++
                    onDraftChange(nameInput, savedPath)
                }
            }
        }
    }

    val openPhotoPicker: () -> Unit = {
        focusManager.clearFocus()
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = Spacing.screenHorizontal)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(Spacing.medium))

            Text(
                text = "Make it yours",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(Spacing.small))

            Text(
                text = "Your name and photo appear across the app. You can change them anytime in Settings.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Spacing.large))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clickable(role = Role.Button, onClick = openPhotoPicker),
                    contentAlignment = Alignment.Center
                ) {
                    val dark = isOnboardingDark()
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = if (dark) 0.35f else 0.12f)
                            )
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                width = 2.dp,
                                color = Color.White.copy(alpha = if (dark) 0.24f else 0.92f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Crossfade(
                            targetState = photoBitmap,
                            animationSpec = tween(250),
                            label = "profilePhotoFade"
                        ) { bitmap ->
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Profile photo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(50.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Orange camera badge on bottom-right edge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(36.dp)
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(OnboardingOrange)
                            .border(
                                width = 2.dp,
                                color = if (dark) MaterialTheme.colorScheme.background else Color.White,
                                shape = CircleShape
                            )
                            .clickable(role = Role.Button, onClick = openPhotoPicker),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Add photo",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.small))

                Text(
                    text = if (photoBitmap == null) "Tap to add a photo" else "Tap to change photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(Spacing.large))

            val dividerThickness by animateDpAsState(
                targetValue = if (nameFocused) 2.dp else 1.dp,
                animationSpec = tween(180),
                label = "nameDividerWidth"
            )
            val dividerColor by animateColorAsState(
                targetValue = if (nameFocused) {
                    OnboardingOrange
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                },
                animationSpec = tween(180),
                label = "nameDividerColor"
            )
            val labelColor by animateColorAsState(
                targetValue = if (nameFocused) {
                    OnboardingOrange
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(180),
                label = "nameLabelColor"
            )

            OnboardingGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = Spacing.large,
                        vertical = Spacing.medium
                    )
                ) {
                    Text(
                        text = "Your name",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = labelColor
                    )
                    Spacer(modifier = Modifier.height(Spacing.small))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (nameInput.isEmpty()) {
                            Text(
                                text = "Enter your name",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                        BasicTextField(
                            value = nameInput,
                            onValueChange = {
                                nameInput = it
                                onDraftChange(it, photoPath)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { nameFocused = it.isFocused },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(OnboardingOrange),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(Spacing.small))
                    HorizontalDivider(
                        thickness = dividerThickness,
                        color = dividerColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.medium))

            val previewName = nameInput.trim().ifBlank { "friend" }
            Text(
                text = buildAnnotatedString {
                    append("Your home screen will greet you: ")
                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append("Good morning, $previewName")
                    }
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = FontStyle.Italic
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.small)
            )

            Spacer(modifier = Modifier.height(Spacing.large))
        }

        Spacer(modifier = Modifier.height(Spacing.small))

        OnboardingPrimaryButton(
            text = "Continue",
            onClick = {
                focusManager.clearFocus()
                ProfileStore.saveProfileWithPath(context, nameInput, photoPath)
                onContinue()
            }
        )

        Spacer(modifier = Modifier.height(Spacing.medium))
    }
}

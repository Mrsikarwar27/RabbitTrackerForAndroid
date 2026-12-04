package com.example.rabbittracker.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.rabbittracker.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(
    title: String,
    userName: String = "",
    userPhotoPath: String = "",
    onProfileClick: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        // Draw edge-to-edge behind the transparent status bar. Only the status-bar
        // height is respected; the content row starts immediately below it with no
        // extra top gap.
        windowInsets = WindowInsets.statusBars,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_rabbit_logo),
                    contentDescription = "App Logo",
                    modifier = Modifier.size(32.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        },
        actions = {
            actions()
            TopAppBarActionBox {
                ProfileAvatar(
                    userName = userName,
                    userPhotoPath = userPhotoPath,
                    size = 36.dp,
                    onClick = onProfileClick
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
private fun TopAppBarActionBox(content: @Composable () -> Unit) {
    // TopAppBar adds 4 dp of its own action padding; 12 dp here keeps the
    // profile avatar's right edge on the same 16 dp gutter as screen content.
    androidx.compose.foundation.layout.Box(modifier = Modifier.padding(end = 12.dp)) {
        content()
    }
}

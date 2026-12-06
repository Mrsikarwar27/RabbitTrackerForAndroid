package com.example.rabbittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.rabbittracker.ui.AppNavigation
import com.example.rabbittracker.ui.HabitViewModel
import com.example.rabbittracker.ui.components.GlassBottomBar
import com.example.rabbittracker.ui.components.LocalAppBackdrop
import com.example.rabbittracker.ui.components.ProfileStore
import com.example.rabbittracker.ui.components.Screen
import com.example.rabbittracker.ui.screens.onboarding.LocalOnboardingPermissions
import com.example.rabbittracker.ui.screens.onboarding.OnboardingFlow
import com.example.rabbittracker.ui.screens.onboarding.OnboardingGate
import com.example.rabbittracker.ui.screens.onboarding.OnboardingPermissions
import com.example.rabbittracker.ui.screens.onboarding.readOnboardingPermissions
import com.example.rabbittracker.ui.theme.RabbitTrackerTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

class MainActivity : ComponentActivity() {
    private var viewModelRef: HabitViewModel? = null

    // Activity-level state so returning from system permission screens
    // recomposes the onboarding steps with fresh permission values.
    private var onboardingDone by mutableStateOf(false)
    private var permissions by mutableStateOf(OnboardingPermissions())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onboardingDone = OnboardingGate.isDone(this)
        permissions = readOnboardingPermissions(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val habitViewModel: HabitViewModel = viewModel()
            viewModelRef = habitViewModel

            val themeMode by habitViewModel.themeMode.collectAsStateWithLifecycle()
            val accentColor by habitViewModel.accentColor.collectAsStateWithLifecycle()
            val onboardingCompleted by habitViewModel.onboardingCompleted.collectAsStateWithLifecycle()

            // The existing navigation graph still has its own onboarding route.
            // Once the new gate is complete, mark that flag too so the normal
            // app is shown directly and the old flow never appears.
            LaunchedEffect(onboardingDone, onboardingCompleted) {
                if (onboardingDone && onboardingCompleted != true) {
                    habitViewModel.setOnboardingCompleted(true)
                }
            }

            RabbitTrackerTheme(
                themeMode = themeMode,
                accentColor = accentColor
            ) {
                val windowBackground = MaterialTheme.colorScheme.background
                val paintBackdrop: ContentDrawScope.() -> Unit =
                    remember(windowBackground) {
                        {
                            drawRect(windowBackground)
                            drawContent()
                        }
                    }
                val appBackdrop = rememberLayerBackdrop(onDraw = paintBackdrop)

                CompositionLocalProvider(
                    LocalOnboardingPermissions provides permissions,
                    LocalAppBackdrop provides appBackdrop
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when {
                            !onboardingDone -> {
                                OnboardingFlow(
                                    onFinished = {
                                        val savedName = ProfileStore.getName(this@MainActivity)
                                        val savedPhotoPath = ProfileStore.getPhotoPath(this@MainActivity)
                                        if (savedName.isNotBlank() || savedPhotoPath != null) {
                                            habitViewModel.setProfile(savedName, savedPhotoPath)
                                        }
                                        OnboardingGate.markDone(this@MainActivity)
                                        habitViewModel.setOnboardingCompleted(true)
                                        onboardingDone = true
                                    }
                                )
                            }

                            onboardingCompleted == true -> {
                                val navController = rememberNavController()

                                val navBackStackEntry by navController.currentBackStackEntryAsState()
                                val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Today.route

                                val navigateToTab: (String) -> Unit = { route ->
                                    if (route != currentRoute) {
                                        val popped = navController.popBackStack(route, inclusive = false)
                                        if (!popped) {
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.fillMaxSize()) {
                                    Scaffold(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .layerBackdrop(appBackdrop),
                                        containerColor = MaterialTheme.colorScheme.background,
                                        // The top bar is the first element on every screen and draws
                                        // edge-to-edge behind the transparent status bar, so the root
                                        // Scaffold must not add top inset padding. The bottom inset
                                        // belongs to the floating bar and to each screen's content
                                        // clearance, so it is intentionally not consumed here.
                                        contentWindowInsets = WindowInsets.safeDrawing.only(
                                            WindowInsetsSides.Horizontal
                                        )
                                    ) { innerPadding ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(innerPadding)
                                                .consumeWindowInsets(innerPadding)
                                        ) {
                                            AppNavigation(
                                                navController = navController,
                                                viewModel = habitViewModel
                                            )
                                        }
                                    }

                                    val showBottomBar = currentRoute == Screen.Today.route ||
                                            currentRoute == Screen.Habits.route ||
                                            currentRoute == Screen.Statistics.route ||
                                            currentRoute == Screen.Settings.route ||
                                            currentRoute.startsWith("create_habit")

                                    if (showBottomBar) {
                                        Box(
                                            modifier = Modifier.align(Alignment.BottomCenter)
                                        ) {
                                            GlassBottomBar(
                                                currentRoute = currentRoute,
                                                onNavigate = navigateToTab
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Brief neutral frame while the legacy onboarding flag
                                // is written, so the normal app opens directly.
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModelRef?.refresh()
        onboardingDone = OnboardingGate.isDone(this)
        permissions = readOnboardingPermissions(this)
    }
}

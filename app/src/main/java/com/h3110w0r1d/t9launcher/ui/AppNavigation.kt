package com.h3110w0r1d.t9launcher.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring.StiffnessMediumLow
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.h3110w0r1d.t9launcher.model.LocalGlobalViewModel
import com.h3110w0r1d.t9launcher.ui.screen.AppListStyleScreen
import com.h3110w0r1d.t9launcher.ui.screen.HideAppScreen
import com.h3110w0r1d.t9launcher.ui.screen.HomeScreen
import com.h3110w0r1d.t9launcher.ui.screen.KeyboardStyleScreen
import com.h3110w0r1d.t9launcher.ui.screen.OnboardingScreen
import com.h3110w0r1d.t9launcher.ui.screen.SelectShortcutScreen
import com.h3110w0r1d.t9launcher.ui.screen.SettingScreen
import com.h3110w0r1d.t9launcher.ui.screen.ShortcutScreen

@Composable
fun AppNavigation(openSettings: Boolean = false, onSettingsOpened: () -> Unit = {}) {
    val navController = rememberNavController()
    val viewModel = LocalGlobalViewModel.current

    LaunchedEffect(Unit) {
        viewModel.loadAppList()
    }

    LaunchedEffect(openSettings) {
        if (openSettings) {
            navController.navigate("setting") {
                popUpTo("home")
                launchSingleTop = true
            }
            onSettingsOpened()
        }
    }

    val animationSpec =
        tween<IntOffset>(
            durationMillis = StiffnessMediumLow.toInt(),
            easing = FastOutSlowInEasing,
        )
    // 预测返回默认使用淡入和缩放，显式复用按钮的滑动转场，让手势松开时保持连贯。
    val popEnter = slideInHorizontally(animationSpec) { fullWidth -> -fullWidth / 2 }
    val popExit = slideOutHorizontally(animationSpec) { fullWidth -> fullWidth }

    CompositionLocalProvider(LocalNavController provides navController) {
        NavHost(
            navController = navController,
            startDestination = "home",
            enterTransition = {
                slideInHorizontally(
                    animationSpec = animationSpec,
                    initialOffsetX = { fullWidth -> fullWidth },
                )
            },
            exitTransition = {
                slideOutHorizontally(
                    animationSpec = animationSpec,
                    targetOffsetX = { fullWidth -> -fullWidth / 2 },
                )
            },
            popEnterTransition = { popEnter },
            popExitTransition = { popExit },
            predictivePopEnterTransition = { popEnter },
            predictivePopExitTransition = { popExit },
        ) {
            composable("home") { HomeScreen() }
            composable("setting") { SettingScreen() }
            composable("hide_app") { HideAppScreen() }
            composable("app_list_style") { AppListStyleScreen() }
            composable("keyboard_style") { KeyboardStyleScreen() }
            composable("onboarding") { OnboardingScreen() }
            composable("shortcut") { ShortcutScreen() }
            composable("select_shortcut/{index}") { backStackEntry ->
                val index = backStackEntry.arguments?.getString("index")?.toIntOrNull() ?: 0
                SelectShortcutScreen(index)
            }
        }
    }
}

val LocalNavController = staticCompositionLocalOf<NavHostController?> { null }

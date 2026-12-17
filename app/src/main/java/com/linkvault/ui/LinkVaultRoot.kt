package com.linkvault.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.linkvault.ui.detail.DetailRoute
import com.linkvault.ui.detail.DetailViewModel
import com.linkvault.ui.edit.AddEditLinkRoute
import com.linkvault.ui.edit.AddEditLinkViewModel
import com.linkvault.ui.home.HomeRoute
import com.linkvault.ui.settings.SettingsRoute

object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{${DetailViewModel.ARG_LINK_ID}}"
    const val EDIT = "edit?linkId={linkId}&sharedText={sharedText}"
    const val SETTINGS = "settings"
    const val ARG_SHARED_TEXT = "sharedText"

    fun detail(linkId: Long): String = "detail/$linkId"

    fun edit(linkId: Long = 0L, sharedText: String? = null): String = if (sharedText == null) {
        "edit?linkId=$linkId"
    } else {
        "edit?linkId=$linkId&$ARG_SHARED_TEXT=${Uri.encode(sharedText)}"
    }
}

@Composable
fun LinkVaultRoot(
    sharedText: String? = null,
    onSharedTextConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            navController.navigate(Routes.edit(sharedText = sharedText))
            onSharedTextConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
    ) {
        composable(Routes.HOME) {
            HomeRoute(
                onAddClick = { navController.navigate(Routes.edit()) },
                onLinkClick = { linkId -> navController.navigate(Routes.detail(linkId)) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument(DetailViewModel.ARG_LINK_ID) { type = NavType.LongType },
            ),
        ) {
            DetailRoute(
                onBackClick = { navController.popBackStack() },
                onEditClick = { linkId -> navController.navigate(Routes.edit(linkId)) },
            )
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(
                navArgument(AddEditLinkViewModel.ARG_LINK_ID) {
                    type = NavType.LongType
                    defaultValue = 0L
                },
                navArgument(Routes.ARG_SHARED_TEXT) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            AddEditLinkRoute(onBackClick = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsRoute(onBackClick = { navController.popBackStack() })
        }
    }
}

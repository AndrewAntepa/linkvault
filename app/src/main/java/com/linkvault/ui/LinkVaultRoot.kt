package com.linkvault.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.linkvault.ui.edit.AddEditLinkRoute
import com.linkvault.ui.edit.AddEditLinkViewModel
import com.linkvault.ui.home.HomeRoute

object Routes {
    const val HOME = "home"
    const val EDIT = "edit?linkId={linkId}"

    fun edit(linkId: Long = 0L): String = "edit?linkId=$linkId"
}

@Composable
fun LinkVaultRoot() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
    ) {
        composable(Routes.HOME) {
            HomeRoute(
                onAddClick = { navController.navigate(Routes.edit()) },
                onLinkClick = { linkId -> navController.navigate(Routes.edit(linkId)) },
            )
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(
                navArgument(AddEditLinkViewModel.ARG_LINK_ID) {
                    type = NavType.LongType
                    defaultValue = 0L
                },
            ),
        ) {
            AddEditLinkRoute(onBackClick = { navController.popBackStack() })
        }
    }
}

package com.afkari.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.afkari.app.AfkariApplication
import com.afkari.app.ui.detail.IdeaDetailScreen
import com.afkari.app.ui.detail.IdeaDetailViewModel
import com.afkari.app.ui.home.HomeScreen
import com.afkari.app.ui.home.HomeViewModel

private object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{ideaId}?action={action}"

    fun detail(ideaId: Long, action: String? = null): String {
        return if (action.isNullOrBlank()) {
            "detail/$ideaId"
        } else {
            "detail/$ideaId?action=$action"
        }
    }
}

@Composable
fun AfkariNavHost(
    app: AfkariApplication,
    openOverdueInitially: Boolean,
    pendingWidgetAction: String?,
    onConsumeOverdue: () -> Unit,
    onConsumeWidgetAction: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 5 } },
        exitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 6 } },
        popEnterTransition = { fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 6 } },
        popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 5 } }
    ) {
        composable(Routes.HOME) {
            val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app))
            HomeScreen(
                viewModel = vm,
                openOverdueInitially = openOverdueInitially,
                pendingWidgetAction = pendingWidgetAction,
                onConsumeOverdue = onConsumeOverdue,
                onConsumeWidgetAction = onConsumeWidgetAction,
                onOpenIdea = { ideaId, action ->
                    navController.navigate(Routes.detail(ideaId, action))
                }
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument("ideaId") { type = NavType.LongType },
                navArgument("action") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val ideaId = backStackEntry.arguments?.getLong("ideaId") ?: return@composable
            val action = backStackEntry.arguments?.getString("action")
            val vm: IdeaDetailViewModel = viewModel(
                key = "idea_$ideaId",
                factory = IdeaDetailViewModel.Factory(ideaId, app)
            )
            IdeaDetailScreen(
                viewModel = vm,
                initialQuickAction = action,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

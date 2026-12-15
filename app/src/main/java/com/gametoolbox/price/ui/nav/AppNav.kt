package com.gametoolbox.price.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.gametoolbox.price.ui.price.CategoryManageScreen
import com.gametoolbox.price.ui.price.PriceDetailScreen
import com.gametoolbox.price.ui.price.PriceEditScreen
import com.gametoolbox.price.ui.price.PriceListScreen
import com.gametoolbox.price.ui.price.PriceViewModel
import com.gametoolbox.price.wiki.WikiScreen

object Routes {
    const val PRICE = "price"
    const val WIKI = "wiki"
    const val EDIT = "edit?itemId={itemId}"
    const val DETAIL = "detail/{itemId}"
    const val CATEGORIES = "categories"

    fun edit(itemId: Long) = "edit?itemId=$itemId"
    fun detail(itemId: Long) = "detail/$itemId"
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    viewModel: PriceViewModel = viewModel()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.PRICE,
        modifier = modifier
    ) {
        composable(Routes.PRICE) {
            PriceListScreen(
                viewModel = viewModel,
                onAddItem = { navController.navigate(Routes.edit(0L)) },
                onEditItem = { navController.navigate(Routes.edit(it)) },
                onDetail = { navController.navigate(Routes.detail(it)) },
                onManageCategories = { navController.navigate(Routes.CATEGORIES) }
            )
        }
        composable(Routes.WIKI) {
            WikiScreen()
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument("itemId") {
                type = NavType.LongType
                defaultValue = 0L
            })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getLong("itemId") ?: 0L
            PriceEditScreen(
                viewModel = viewModel,
                itemId = itemId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("itemId") { type = NavType.LongType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getLong("itemId") ?: 0L
            PriceDetailScreen(
                viewModel = viewModel,
                itemId = itemId,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.edit(it)) }
            )
        }
        composable(Routes.CATEGORIES) {
            CategoryManageScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

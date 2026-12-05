package com.example.practica15.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.practica15.ui.screens.DetalleScreen
import com.example.practica15.ui.screens.HomeScreen
import com.example.practica15.ui.screens.MensajesScreen
import com.example.practica15.ui.screens.OfertaScreen

@Composable
fun AppNavHost(navController: NavHostController) {
    val back: () -> Unit = {
        if (!navController.navigateUp()) {
            navController.navigate(DeepLinks.ROUTE_INICIO) { popUpTo(0) }
        }
    }

    NavHost(navController = navController, startDestination = DeepLinks.ROUTE_INICIO) {

        composable(DeepLinks.ROUTE_INICIO) {
            HomeScreen(onOpenMensajes = { navController.navigate(DeepLinks.ROUTE_MENSAJES) })
        }

        composable(
            route = DeepLinks.ROUTE_DETALLE,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = DeepLinks.URI_DETALLE })
        ) { entry ->
            DetalleScreen(id = entry.arguments?.getString("id").orEmpty(), onBack = back)
        }

        composable(
            route = DeepLinks.ROUTE_OFERTA,
            arguments = listOf(
                navArgument("codigo") { type = NavType.StringType },
                navArgument("descuento") {
                    type = NavType.StringType
                    defaultValue = "10"
                }
            ),
            deepLinks = listOf(navDeepLink { uriPattern = DeepLinks.URI_OFERTA })
        ) { entry ->
            OfertaScreen(
                codigo = entry.arguments?.getString("codigo").orEmpty(),
                descuento = entry.arguments?.getString("descuento") ?: "10",
                onBack = back
            )
        }

        composable(
            route = DeepLinks.ROUTE_MENSAJES,
            deepLinks = listOf(navDeepLink { uriPattern = DeepLinks.URI_MENSAJES })
        ) {
            MensajesScreen(onBack = back)
        }
    }
}

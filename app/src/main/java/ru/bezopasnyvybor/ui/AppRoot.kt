package ru.bezopasnyvybor.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.bezopasnyvybor.AppViewModel
import ru.bezopasnyvybor.domain.SessionMode

object Routes {
    const val WELCOME = "welcome"
    const val ONB1 = "onboarding1"
    const val ONB2 = "onboarding2"
    const val SCANNER = "scanner"
    const val HISTORY = "history"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val MANUAL = "manual"
    const val PRODUCT = "product/{id}?record={record}"
    const val COMPOSITION = "composition/{id}"
    const val NOT_FOUND = "notfound/{barcode}"

    fun product(id: Long, record: Boolean) = "product/$id?record=$record"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.SCANNER, "Сканер", Icons.Filled.QrCodeScanner),
    Tab(Routes.HISTORY, "История", Icons.Filled.History),
    Tab(Routes.FAVORITES, "Избранное", Icons.Filled.Bookmark),
    Tab(Routes.PROFILE, "Профиль", Icons.Filled.Person)
)

@Composable
fun AppRoot() {
    val vm: AppViewModel = viewModel()
    val nav = rememberNavController()
    val start = remember { if (vm.sessionMode == SessionMode.NONE) Routes.WELCOME else Routes.SCANNER }

    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = route in tabs.map { it.route }

    fun goHomeClearing() = nav.navigate(Routes.SCANNER) {
        popUpTo(nav.graph.id) { inclusive = true }
    }

    Scaffold(
        containerColor = ScreenBg,
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = { nav.navigateTab(t.route) },
                            icon = { Icon(t.icon, null) },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = start, modifier = Modifier.padding(if (showBar) pad else androidx.compose.foundation.layout.PaddingValues())) {

            composable(Routes.WELCOME) {
                WelcomeScreen(
                    onStart = { vm.resetDraft(); nav.navigate(Routes.ONB1) },
                    onGuest = { vm.startGuest(); goHomeClearing() }
                )
            }
            composable(Routes.ONB1) {
                OnboardingStep1(vm, onBack = { nav.popBackStack() }, onNext = { nav.navigate(Routes.ONB2) })
            }
            composable(Routes.ONB2) {
                OnboardingStep2(vm, onBack = { nav.popBackStack() }, onFinish = { vm.completeOnboarding { goHomeClearing() } })
            }

            composable(Routes.SCANNER) {
                ScannerScreen(
                    onProduct = { id -> nav.navigate(Routes.product(id, true)) },
                    onNotFound = { code -> nav.navigate("notfound/$code") },
                    onManual = { nav.navigate(Routes.MANUAL) },
                    vm = vm
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(vm, onOpen = { nav.navigate(Routes.product(it, false)) },
                    onScan = { nav.navigateTab(Routes.SCANNER) }, onSetup = { startSetup(nav, vm) })
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen(vm, onOpen = { nav.navigate(Routes.product(it, false)) },
                    onScan = { nav.navigateTab(Routes.SCANNER) }, onSetup = { startSetup(nav, vm) })
            }
            composable(Routes.PROFILE) { ProfileScreen(vm, onSetup = { startSetup(nav, vm) }) }

            composable(Routes.MANUAL) {
                ManualSearchScreen(
                    vm, onBack = { nav.popBackStack() },
                    onProduct = { nav.navigate(Routes.product(it, true)) },
                    onNotFound = { nav.navigate("notfound/$it") }
                )
            }
            composable(
                Routes.PRODUCT,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("record") { type = NavType.BoolType; defaultValue = false }
                )
            ) { e ->
                val id = e.arguments!!.getLong("id")
                ProductScreen(
                    vm, id, record = e.arguments!!.getBoolean("record"),
                    onBack = { nav.popBackStack() },
                    onComposition = { nav.navigate("composition/$id") }
                )
            }
            composable(Routes.COMPOSITION, arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                CompositionScreen(vm, e.arguments!!.getLong("id"), onBack = { nav.popBackStack() })
            }
            composable(Routes.NOT_FOUND) { e ->
                NotFoundScreen(
                    barcode = e.arguments?.getString("barcode").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onManual = { nav.navigate(Routes.MANUAL) },
                    onScan = { nav.popBackStack(Routes.SCANNER, inclusive = false) }
                )
            }
        }
    }
}

private fun startSetup(nav: NavHostController, vm: AppViewModel) {
    vm.resetDraft()
    nav.navigate(Routes.ONB1)
}

private fun NavHostController.navigateTab(route: String) = navigate(route) {
    popUpTo(Routes.SCANNER) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

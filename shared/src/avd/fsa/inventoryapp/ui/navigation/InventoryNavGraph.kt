package avd.fsa.inventoryapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import avd.fsa.inventoryapp.ui.AppViewModelProvider
import avd.fsa.inventoryapp.ui.home.HomeScreen
import avd.fsa.inventoryapp.ui.item.ItemDetailsScreen
import avd.fsa.inventoryapp.ui.item.ItemDetailsViewModel
import avd.fsa.inventoryapp.ui.item.ItemEditScreen
import avd.fsa.inventoryapp.ui.item.ItemEditViewModel
import avd.fsa.inventoryapp.ui.item.ItemEntryScreen
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable
sealed interface InventoryRoute : NavKey {
    @Serializable
    data object Home : InventoryRoute

    @Serializable
    data object ItemEntry : InventoryRoute

    @Serializable
    data class ItemDetails(val itemId: Int) : InventoryRoute

    @Serializable
    data class ItemEdit(val itemId: Int) : InventoryRoute
}

private val navigationStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(InventoryRoute.Home::class, InventoryRoute.Home.serializer())
            subclass(InventoryRoute.ItemEntry::class, InventoryRoute.ItemEntry.serializer())
            subclass(InventoryRoute.ItemDetails::class, InventoryRoute.ItemDetails.serializer())
            subclass(InventoryRoute.ItemEdit::class, InventoryRoute.ItemEdit.serializer())
        }
    }
}

internal fun MutableList<NavKey>.navigateBack() {
    if (size > 1) removeAt(lastIndex)
}

/**
 * Provides Navigation graph for the application.
 */
@Composable
fun InventoryNavHost(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(navigationStateConfiguration, InventoryRoute.Home)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.navigateBack() },
        modifier = modifier,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<InventoryRoute.Home> {
                HomeScreen(
                    navigateToItemEntry = { backStack.add(InventoryRoute.ItemEntry) },
                    navigateToItemUpdate = { backStack.add(InventoryRoute.ItemDetails(it)) },
                )
            }
            entry<InventoryRoute.ItemEntry> {
                ItemEntryScreen(
                    navigateBack = { backStack.navigateBack() },
                    onNavigateUp = { backStack.navigateBack() },
                )
            }
            entry<InventoryRoute.ItemDetails> { route ->
                ItemDetailsScreen(
                    navigateToEditItem = { backStack.add(InventoryRoute.ItemEdit(it)) },
                    navigateBack = { backStack.navigateBack() },
                    viewModel = viewModel { ItemDetailsViewModel(route.itemId, AppViewModelProvider.container.itemsRepository) },
                )
            }
            entry<InventoryRoute.ItemEdit> { route ->
                ItemEditScreen(
                    navigateBack = { backStack.navigateBack() },
                    onNavigateUp = { backStack.navigateBack() },
                    viewModel = viewModel { ItemEditViewModel(route.itemId, AppViewModelProvider.container.itemsRepository) },
                )
            }
        },
    )
}

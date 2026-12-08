package avd.fsa.inventoryapp.ui

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import avd.fsa.inventoryapp.data.AppContainer
import avd.fsa.inventoryapp.ui.home.HomeViewModel
import avd.fsa.inventoryapp.ui.item.ItemEntryViewModel

object AppViewModelProvider {
    val container: AppContainer get() = avd.fsa.inventoryapp.data.AppContainerProvider.container

    val Factory = viewModelFactory {
        // Initializer for ItemEntryViewModel
        initializer {
            ItemEntryViewModel(container.itemsRepository)
        }
        // Initializer for HomeViewModel
        initializer {
            HomeViewModel(container.itemsRepository)
        }
    }
}

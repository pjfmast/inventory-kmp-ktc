package avd.fsa.inventoryapp.ui.item

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import avd.fsa.inventoryapp.data.ItemsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * ViewModel to retrieve and update an item from the [ItemsRepository]'s data source.
 */
class ItemEditViewModel(
    itemId: Int,
    private val itemsRepository: ItemsRepository,
) : ViewModel() {

    /**
     * Holds current item ui state
     */
    val uiState: StateFlow<ItemUiState> field = MutableStateFlow(ItemUiState())

    val isUpdated: StateFlow<Boolean> field = MutableStateFlow(false)

    private var updateInProgress = false


    init {
        viewModelScope.launch {
            uiState.value = itemsRepository.getItemStream(itemId)
                .filterNotNull()
                .first()
                .toItemUiState(true)
        }
    }

    /**
     * Update the item in the [ItemsRepository]'s data source
     */
    fun updateItem() {
        if (!validateInput(uiState.value.itemDetails) || updateInProgress || isUpdated.value) return

        val item = uiState.value.itemDetails.toItem()
        updateInProgress = true
        viewModelScope.launch {
            try {
                itemsRepository.updateItem(item)
                isUpdated.value = true
            } finally {
                updateInProgress = false
            }
        }
    }

    /**
     * Updates the current UI state with the value provided in the argument. This method also triggers
     * a validation for input values.
     */
    fun updateUiState(itemDetails: ItemDetails) {
        uiState.value =
            ItemUiState(itemDetails = itemDetails, isEntryValid = validateInput(itemDetails))
    }

    private fun validateInput(uiState: ItemDetails = this.uiState.value.itemDetails): Boolean {
        return with(uiState) {
            name.isNotBlank() && price.isNotBlank() && quantity.isNotBlank()
        }
    }
}

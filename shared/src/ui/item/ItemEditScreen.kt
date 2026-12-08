package avd.fsa.inventoryapp.ui.item

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import avd.fsa.inventoryapp.InventoryTopAppBar
import avd.fsa.inventoryapp.resources.Res
import avd.fsa.inventoryapp.resources.edit_item_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditScreen(
    navigateBack: () -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: ItemEditViewModel,
    modifier: Modifier = Modifier,
) {
    val itemUiState = viewModel.uiState.collectAsStateWithLifecycle().value
    val isUpdated = viewModel.isUpdated.collectAsStateWithLifecycle().value

    LaunchedEffect(isUpdated) {
        if (isUpdated) navigateBack()
    }

    Scaffold(
        topBar = {
            InventoryTopAppBar(
                title = stringResource(Res.string.edit_item_title),
                canNavigateBack = true,
                navigateUp = onNavigateUp
            )
        },
        modifier = modifier
    ) { innerPadding ->
        ItemEntryBody(
            itemUiState = itemUiState,
            onItemValueChange = viewModel::updateUiState,
            onSaveClick = viewModel::updateItem,
            modifier = Modifier
                .padding(
                    start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                )
                .verticalScroll(rememberScrollState())
        )
    }
}

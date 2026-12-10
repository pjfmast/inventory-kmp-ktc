package avd.fsa.inventoryapp.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import avd.fsa.inventoryapp.data.Item
import avd.fsa.inventoryapp.data.ItemsRepository
import avd.fsa.inventoryapp.ui.home.HomeScreen
import avd.fsa.inventoryapp.ui.home.HomeViewModel
import avd.fsa.inventoryapp.ui.item.ItemDetailsScreen
import avd.fsa.inventoryapp.ui.item.ItemDetailsViewModel
import avd.fsa.inventoryapp.ui.item.ItemEditScreen
import avd.fsa.inventoryapp.ui.item.ItemEditViewModel
import avd.fsa.inventoryapp.ui.item.ItemEntryScreen
import avd.fsa.inventoryapp.ui.item.ItemEntryViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * In-memory repository implementation for UI tests.
 */
class FakeItemsRepository(initialItems: List<Item> = emptyList()) : ItemsRepository {
    private val _itemsFlow = MutableStateFlow(initialItems)

    val items: List<Item> get() = _itemsFlow.value

    fun getItemSync(id: Int): Item? = _itemsFlow.value.find { it.id == id }

    override fun getAllItemsStream(): Flow<List<Item>> = _itemsFlow

    override fun getItemStream(id: Int): Flow<Item?> = _itemsFlow.map { list ->
        list.find { it.id == id }
    }

    override suspend fun insertItem(item: Item) {
        val newId = if (item.id == 0) (_itemsFlow.value.maxOfOrNull { it.id } ?: 0) + 1 else item.id
        _itemsFlow.value = _itemsFlow.value + item.copy(id = newId)
    }

    override suspend fun deleteItem(item: Item) {
        _itemsFlow.value = _itemsFlow.value.filter { it.id != item.id }
    }

    override suspend fun updateItem(item: Item) {
        _itemsFlow.value = _itemsFlow.value.map { if (it.id == item.id) item else it }
    }
}

class ItemCrudUiTest {

    // ==========================================
    // READ Tests
    // ==========================================

    @Test
    fun testRead_homeScreenDisplaysEmptyMessageWhenNoItems() = runComposeUiTest {
        val repository = FakeItemsRepository(emptyList())
        val viewModel = HomeViewModel(repository)

        setContent {
            HomeScreen(
                navigateToItemEntry = {},
                navigateToItemUpdate = {},
                viewModel = viewModel
            )
        }

        onNodeWithText("Oops!\nNo items in the inventory.\nTap + to add.").assertIsDisplayed()
    }

    @Test
    fun testRead_homeScreenDisplaysItemList() = runComposeUiTest {
        val repository = FakeItemsRepository(
            listOf(
                Item(id = 1, name = "Hammer", price = 15.00, quantity = 5),
                Item(id = 2, name = "Screwdriver", price = 7.50, quantity = 12)
            )
        )
        val viewModel = HomeViewModel(repository)

        setContent {
            HomeScreen(
                navigateToItemEntry = {},
                navigateToItemUpdate = {},
                viewModel = viewModel
            )
        }

        onNodeWithText("Hammer").assertIsDisplayed()
        onNodeWithText("$15.00").assertIsDisplayed()
        onNodeWithText("5 in stock").assertIsDisplayed()

        onNodeWithText("Screwdriver").assertIsDisplayed()
        onNodeWithText("$7.50").assertIsDisplayed()
        onNodeWithText("12 in stock").assertIsDisplayed()
    }

    @Test
    fun testRead_itemDetailsScreenDisplaysItemDetails() = runComposeUiTest {
        val repository = FakeItemsRepository(
            listOf(Item(id = 1, name = "Drill", price = 89.99, quantity = 3))
        )
        val viewModel = ItemDetailsViewModel(itemId = 1, itemsRepository = repository)

        setContent {
            ItemDetailsScreen(
                navigateToEditItem = {},
                navigateBack = {},
                viewModel = viewModel
            )
        }

        onNodeWithText("Drill").assertIsDisplayed()
        onNodeWithText("$89.99").assertIsDisplayed()
        onNodeWithText("3").assertIsDisplayed()
    }

    // ==========================================
    // CREATE Tests
    // ==========================================

    @Test
    fun testCreate_saveButtonDisabledWhenInputIsInvalid() = runComposeUiTest {
        val repository = FakeItemsRepository()
        val viewModel = ItemEntryViewModel(repository)

        setContent {
            ItemEntryScreen(
                navigateBack = {},
                onNavigateUp = {},
                viewModel = viewModel
            )
        }

        // Save knop is initieel disabled
        onNodeWithText("Save").assertIsNotEnabled()

        // Vul alleen naam in
        onNodeWithText("Item Name*").performTextInput("Wrench")
        onNodeWithText("Save").assertIsNotEnabled()

        // Vul prijs in
        onNodeWithText("Item Price*").performTextInput("12.00")
        onNodeWithText("Save").assertIsNotEnabled()

        // Vul aantal in -> nu moet Save ingeschakeld zijn
        onNodeWithText("Quantity in Stock*").performTextInput("4")
        onNodeWithText("Save").assertIsEnabled()
    }

    @Test
    fun testCreate_saveItemInsertsIntoRepositoryAndNavigatesBack() = runComposeUiTest {
        val repository = FakeItemsRepository()
        val viewModel = ItemEntryViewModel(repository)
        var navigatedBack = false

        setContent {
            ItemEntryScreen(
                navigateBack = { navigatedBack = true },
                onNavigateUp = {},
                viewModel = viewModel
            )
        }

        onNodeWithText("Item Name*").performTextInput("Paint Brush")
        onNodeWithText("Item Price*").performTextInput("4.50")
        onNodeWithText("Quantity in Stock*").performTextInput("8")

        onNodeWithText("Save").performClick()

        waitUntil(timeoutMillis = 5_000) { navigatedBack }

        val items = repository.items
        assertEquals(1, items.size)
        val saved = items.first()
        assertEquals("Paint Brush", saved.name)
        assertEquals(4.50, saved.price)
        assertEquals(8, saved.quantity)
        assertTrue(navigatedBack)
    }

    // ==========================================
    // UPDATE Tests
    // ==========================================

    @Test
    fun testUpdate_editItemUpdatesValuesAndNavigatesBack() = runComposeUiTest {
        val repository = FakeItemsRepository(
            listOf(Item(id = 1, name = "Pliers", price = 9.99, quantity = 6))
        )
        val viewModel = ItemEditViewModel(itemId = 1, itemsRepository = repository)
        var navigatedBack = false

        setContent {
            ItemEditScreen(
                navigateBack = { navigatedBack = true },
                onNavigateUp = {},
                viewModel = viewModel
            )
        }

        // Controleer dat bestaande velden geladen zijn
        onNodeWithText("Pliers").assertIsDisplayed()

        // Bewerk de naam en prijs
        onNodeWithText("Item Name*").performTextClearance()
        onNodeWithText("Item Name*").performTextInput("Locking Pliers")

        onNodeWithText("Item Price*").performTextClearance()
        onNodeWithText("Item Price*").performTextInput("14.99")

        onNodeWithText("Save").performClick()

        waitUntil(timeoutMillis = 5_000) { navigatedBack }

        val updated = repository.getItemSync(1)
        assertEquals("Locking Pliers", updated?.name)
        assertEquals(14.99, updated?.price)
        assertEquals(6, updated?.quantity)
        assertTrue(navigatedBack)
    }

    // ==========================================
    // DELETE Tests
    // ==========================================

    @Test
    fun testDelete_cancelDialogDoesNotDeleteItem() = runComposeUiTest {
        val repository = FakeItemsRepository(
            listOf(Item(id = 1, name = "Tape Measure", price = 6.00, quantity = 2))
        )
        val viewModel = ItemDetailsViewModel(itemId = 1, itemsRepository = repository)
        var navigatedBack = false

        setContent {
            ItemDetailsScreen(
                navigateToEditItem = {},
                navigateBack = { navigatedBack = true },
                viewModel = viewModel
            )
        }

        // Klik op Delete knop
        onNodeWithText("Delete").performClick()

        // Verifieer dat bevestigingsdialoog verschijnt
        onNodeWithText("Are you sure you want to delete?").assertIsDisplayed()

        // Klik op "No" om te annuleren
        onNodeWithText("No").performClick()

        // Item mag niet verwijderd zijn en niet teruggenavigeerd
        val item = repository.getItemSync(1)
        assertEquals("Tape Measure", item?.name)
        assertFalse(navigatedBack)
    }

    @Test
    fun testDelete_confirmDialogDeletesItemAndNavigatesBack() = runComposeUiTest {
        val repository = FakeItemsRepository(
            listOf(Item(id = 1, name = "Tape Measure", price = 6.00, quantity = 2))
        )
        val viewModel = ItemDetailsViewModel(itemId = 1, itemsRepository = repository)
        var navigatedBack = false

        setContent {
            ItemDetailsScreen(
                navigateToEditItem = {},
                navigateBack = { navigatedBack = true },
                viewModel = viewModel
            )
        }

        // Klik op Delete knop
        onNodeWithText("Delete").performClick()

        // Klik op "Yes" om te bevestigen
        onNodeWithText("Yes").performClick()

        waitUntil(timeoutMillis = 5_000) { navigatedBack }

        // Item moet verwijderd zijn
        val item = repository.getItemSync(1)
        assertNull(item)
        assertTrue(navigatedBack)
    }

    // ==========================================
    // SELL Tests
    // ==========================================

    @Test
    fun testSell_decreasesQuantityByOne() = runComposeUiTest {
        val repository = FakeItemsRepository(
            listOf(Item(id = 1, name = "Ladder", price = 75.00, quantity = 2))
        )
        val viewModel = ItemDetailsViewModel(itemId = 1, itemsRepository = repository)

        setContent {
            ItemDetailsScreen(
                navigateToEditItem = {},
                navigateBack = {},
                viewModel = viewModel
            )
        }

        // Controleer initiële staat
        onNodeWithText("2").assertIsDisplayed()
        onNodeWithText("Sell").assertIsEnabled()

        // Klik op Sell knop
        onNodeWithText("Sell").performClick()

        // Aantal moet nu 1 zijn in UI en repository
        onNodeWithText("1").assertIsDisplayed()
        val item = repository.getItemSync(1)
        assertEquals(1, item?.quantity)
    }

    @Test
    fun testSell_disabledWhenItemIsOutOfStock() = runComposeUiTest {
        val repository = FakeItemsRepository(
            listOf(Item(id = 1, name = "Sold Out Item", price = 20.00, quantity = 1))
        )
        val viewModel = ItemDetailsViewModel(itemId = 1, itemsRepository = repository)

        setContent {
            ItemDetailsScreen(
                navigateToEditItem = {},
                navigateBack = {},
                viewModel = viewModel
            )
        }

        // Eerste keer verkopen (voorraad gaat van 1 naar 0)
        onNodeWithText("Sell").assertIsEnabled()
        onNodeWithText("Sell").performClick()

        // Nu is de voorraad 0 en moet de Sell knop uitgeschakeld zijn
        onNodeWithText("0").assertIsDisplayed()
        onNodeWithText("Sell").assertIsNotEnabled()
    }
}

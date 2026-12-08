package avd.fsa.inventoryapp.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals

class InventoryNavigationTest {
    @Test
    fun `back navigation preserves the home screen and item ids`() {
        val backStack = mutableListOf<NavKey>(InventoryRoute.Home)
        backStack.navigateBack()
        assertEquals(listOf<NavKey>(InventoryRoute.Home), backStack)

        backStack.add(InventoryRoute.ItemDetails(42))
        backStack.add(InventoryRoute.ItemEdit(42))
        backStack.navigateBack()
        assertEquals(InventoryRoute.ItemDetails(42), backStack.last())
        backStack.navigateBack()
        assertEquals(listOf<NavKey>(InventoryRoute.Home), backStack)
    }

    @Test
    fun `back navigation returns from item entry to home`() {
        val backStack = mutableListOf<NavKey>(InventoryRoute.Home, InventoryRoute.ItemEntry)
        backStack.navigateBack()
        assertEquals(listOf<NavKey>(InventoryRoute.Home), backStack)
    }
}

package avd.fsa.inventoryapp

import androidx.compose.runtime.Composable
import avd.fsa.inventoryapp.ui.navigation.InventoryNavHost
import avd.fsa.inventoryapp.ui.theme.InventoryAppTheme
import org.jetbrains.compose.reload.DevelopmentEntryPoint

/**
 * Top level composable that represents screens for the application.
 */
@DevelopmentEntryPoint
@Composable
fun InventoryApp() {
    InventoryAppTheme {
        InventoryNavHost()
    }
}

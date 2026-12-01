package avd.fsa.inventoryapp.data

expect fun getInventoryDatabase(): InventoryDatabase

object AppContainerProvider {
    val container: AppContainer by lazy {
        AppDataContainer()
    }
}

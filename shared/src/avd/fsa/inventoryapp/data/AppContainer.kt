package avd.fsa.inventoryapp.data

interface AppContainer {
    val itemsRepository: ItemsRepository
}

class AppDataContainer : AppContainer {
    private val database: InventoryDatabase by lazy {
        getInventoryDatabase()
    }

    override val itemsRepository: ItemsRepository by lazy {
        OfflineItemsRepository(database.itemDao())
    }
}

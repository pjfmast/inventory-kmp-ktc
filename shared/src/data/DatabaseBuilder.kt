package avd.fsa.inventoryapp.data

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher

expect fun getDatabaseBuilder(): RoomDatabase.Builder<InventoryDatabase>

expect fun getDatabaseDriver(): SQLiteDriver

expect val inventoryDatabaseDispatcher: CoroutineDispatcher

fun getInventoryDatabase(): InventoryDatabase = getDatabaseBuilder()
    .setDriver(getDatabaseDriver())
    .setQueryCoroutineContext(inventoryDatabaseDispatcher)
    .fallbackToDestructiveMigration(dropAllTables = true)
    .build()

object AppContainerProvider {
    val container: AppContainer by lazy {
        AppDataContainer()
    }
}

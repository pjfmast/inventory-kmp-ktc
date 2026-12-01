package avd.fsa.inventoryapp.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import java.io.File

actual fun getInventoryDatabase(): InventoryDatabase {
    val dbFile = File(System.getProperty("java.io.tmpdir"), "item_database.db")
    return Room.databaseBuilder<InventoryDatabase>(
        name = dbFile.absolutePath,
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

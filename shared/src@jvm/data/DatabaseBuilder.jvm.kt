package avd.fsa.inventoryapp.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.io.File

actual fun getDatabaseBuilder(): RoomDatabase.Builder<InventoryDatabase> {
    val appDataDirectory = System.getenv("APPDATA")
        ?.takeIf(String::isNotBlank)
        ?.let { File(it, "InventoryApp") }
        ?: File(System.getProperty("user.home"), ".inventoryapp")
    check(appDataDirectory.isDirectory || appDataDirectory.mkdirs()) {
        "Unable to create database directory: ${appDataDirectory.absolutePath}"
    }
    val dbFile = File(appDataDirectory, "item_database.db")
    return Room.databaseBuilder<InventoryDatabase>(
        name = dbFile.absolutePath,
    )
}

actual fun getDatabaseDriver(): SQLiteDriver = BundledSQLiteDriver()

actual val inventoryDatabaseDispatcher: CoroutineDispatcher = Dispatchers.IO

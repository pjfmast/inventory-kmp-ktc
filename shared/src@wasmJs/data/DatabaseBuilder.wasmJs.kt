package avd.fsa.inventoryapp.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.w3c.dom.Worker

actual fun getDatabaseBuilder(): RoomDatabase.Builder<InventoryDatabase> =
    Room.databaseBuilder<InventoryDatabase>(name = "item_database.db")

actual fun getDatabaseDriver(): SQLiteDriver = WebWorkerSQLiteDriver(createSqliteWorker())

actual val inventoryDatabaseDispatcher: CoroutineDispatcher = Dispatchers.Default

@OptIn(ExperimentalWasmJsInterop::class)
private fun createSqliteWorker(): Worker =
    js("""new Worker(new URL("sqlite-web-worker.js", import.meta.url), { type: "module" })""")

package avd.fsa.inventoryapp.data

import androidx.room3.Room
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import org.w3c.dom.Worker

actual fun getInventoryDatabase(): InventoryDatabase =
    Room.inMemoryDatabaseBuilder<InventoryDatabase>()
        .setDriver(WebWorkerSQLiteDriver(createSqliteWorker()))
        .build()

@OptIn(ExperimentalWasmJsInterop::class)
private fun createSqliteWorker(): Worker =
    js("""new Worker(new URL("sqlite-web-worker.js", import.meta.url), { type: "module" })""")

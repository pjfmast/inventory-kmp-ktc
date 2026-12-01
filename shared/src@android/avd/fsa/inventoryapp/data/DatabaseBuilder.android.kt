package avd.fsa.inventoryapp.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

private var appContext: Context? = null

fun setAppContext(context: Context) {
    appContext = context.applicationContext
}

actual fun getInventoryDatabase(): InventoryDatabase {
    val context = appContext ?: throw IllegalStateException("Context must be set before accessing database. Call setAppContext(context).")
    val dbFile = context.getDatabasePath("item_database.db")
    return Room.databaseBuilder<InventoryDatabase>(
        context = context,
        name = dbFile.absolutePath,
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

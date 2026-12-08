package avd.fsa.inventoryapp.data

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

private var appContext: Context? = null

fun setAppContext(context: Context) {
    appContext = context.applicationContext
}

actual fun getDatabaseBuilder(): RoomDatabase.Builder<InventoryDatabase> {
    val context = appContext ?: throw IllegalStateException("Context must be set before accessing database. Call setAppContext(context).")
    val dbFile = context.getDatabasePath("item_database.db")
    return Room.databaseBuilder<InventoryDatabase>(
        context = context,
        name = dbFile.absolutePath,
    )
}

actual fun getDatabaseDriver(): SQLiteDriver = BundledSQLiteDriver()

actual val inventoryDatabaseDispatcher: CoroutineDispatcher = Dispatchers.IO

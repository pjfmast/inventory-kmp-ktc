package avd.fsa.inventoryapp.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

@Database(entities = [Item::class], version = 1, exportSchema = false)
@ConstructedBy(InventoryDatabaseConstructor::class)
abstract class InventoryDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
}

// Room compiler generates actual implementation of RoomDatabaseConstructor
@Suppress("KotlinNoActualForExpect")
expect object InventoryDatabaseConstructor : RoomDatabaseConstructor<InventoryDatabase> {
    override fun initialize(): InventoryDatabase
}

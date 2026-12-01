package avd.fsa.inventoryapp.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ItemDaoTest {

    private lateinit var database: InventoryDatabase
    private lateinit var itemDao: ItemDao
    private lateinit var repository: ItemsRepository
    private lateinit var tempFile: File

    @BeforeTest
    fun setup() {
        tempFile = File.createTempFile("test_db_", ".db")
        database = Room.databaseBuilder<InventoryDatabase>(name = tempFile.absolutePath)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        itemDao = database.itemDao()
        repository = OfflineItemsRepository(itemDao)
    }

    @AfterTest
    fun tearDown() {
        database.close()
        tempFile.delete()
    }

    @Test
    fun testInsertAndGetItem() = runBlocking {
        val item = Item(id = 1, name = "Apples", price = 2.50, quantity = 10)
        repository.insertItem(item)

        val retrieved = repository.getItemStream(1).first()
        assertNotNull(retrieved)
        assertEquals("Apples", retrieved.name)
        assertEquals(2.50, retrieved.price)
        assertEquals(10, retrieved.quantity)
    }

    @Test
    fun testUpdateItem() = runBlocking {
        val item = Item(id = 2, name = "Bananas", price = 1.20, quantity = 5)
        repository.insertItem(item)

        repository.updateItem(item.copy(quantity = 4))
        val updated = repository.getItemStream(2).first()
        assertNotNull(updated)
        assertEquals(4, updated.quantity)
    }

    @Test
    fun testDeleteItem() = runBlocking {
        val item = Item(id = 3, name = "Oranges", price = 3.00, quantity = 8)
        repository.insertItem(item)

        val itemsBefore = repository.getAllItemsStream().first()
        assertEquals(1, itemsBefore.size)

        repository.deleteItem(item)
        val itemsAfter = repository.getAllItemsStream().first()
        assertEquals(0, itemsAfter.size)
    }
}

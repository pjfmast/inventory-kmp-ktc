package avd.fsa.inventoryapp.ui.item

import avd.fsa.inventoryapp.data.Item
import kotlin.math.roundToLong

fun formatPrice(price: Double): String {
    // Format to 2 decimal places in pure Kotlin
    val cents = (price * 100).roundToLong()
    val dollars = cents / 100
    val remainder = kotlin.math.abs(cents % 100)
    val remainderStr = if (remainder < 10) "0$remainder" else "$remainder"
    return "$$dollars.$remainderStr"
}

fun Item.formatedPrice(): String = formatPrice(price)

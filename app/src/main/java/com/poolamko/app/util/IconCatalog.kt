package com.poolamko.app.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

object IconCatalog {
    val map: Map<String, ImageVector> = linkedMapOf(
        "cart" to Icons.Rounded.ShoppingCart,
        "restaurant" to Icons.Rounded.Restaurant,
        "movie" to Icons.Rounded.SportsEsports,
        "shirt" to Icons.Rounded.Checkroom,
        "car" to Icons.Rounded.DirectionsCar,
        "bag" to Icons.Rounded.ShoppingBag,
        "receipt" to Icons.Rounded.ReceiptLong,
        "health" to Icons.Rounded.MedicalServices,
        "school" to Icons.Rounded.School,
        "flight" to Icons.Rounded.Flight,
        "more" to Icons.Rounded.Category,
        "wallet" to Icons.Rounded.AccountBalanceWallet,
        "gift" to Icons.Rounded.CardGiftcard,
        "coins" to Icons.Rounded.Paid,
        "home" to Icons.Rounded.Home,
        "phone" to Icons.Rounded.Smartphone,
        "wifi" to Icons.Rounded.Wifi,
        "bolt" to Icons.Rounded.Bolt,
        "water" to Icons.Rounded.WaterDrop,
        "gas" to Icons.Rounded.LocalGasStation,
        "pet" to Icons.Rounded.Pets,
        "baby" to Icons.Rounded.ChildCare,
        "sport" to Icons.Rounded.FitnessCenter,
        "book" to Icons.Rounded.MenuBook,
        "music" to Icons.Rounded.MusicNote,
        "game" to Icons.Rounded.VideogameAsset,
        "coffee" to Icons.Rounded.LocalCafe,
        "grocery" to Icons.Rounded.LocalGroceryStore,
        "tool" to Icons.Rounded.Build,
        "charity" to Icons.Rounded.VolunteerActivism,
        "tax" to Icons.Rounded.AccountBalance,
        "insurance" to Icons.Rounded.Shield,
        "savings" to Icons.Rounded.Savings,
        "trend" to Icons.Rounded.TrendingUp,
        "cash" to Icons.Rounded.Payments,
        "card" to Icons.Rounded.CreditCard,
    )

    fun icon(key: String): ImageVector = map[key] ?: Icons.Rounded.Category

    val pickerKeys: List<String> = map.keys.toList()
}
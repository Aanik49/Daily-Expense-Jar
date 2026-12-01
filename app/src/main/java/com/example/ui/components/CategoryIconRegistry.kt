package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIconRegistry {

    val allIconKeys: List<String> = listOf(
        "food",
        "transport",
        "tea",
        "groceries",
        "bills",
        "health",
        "shopping",
        "recharge",
        "education",
        "others",
        "rent",
        "fuel",
        "clothes",
        "entertainment",
        "gift",
        "fitness",
        "family",
        "travel",
        "books",
        "pets",
        "beauty",
        "electricity",
        "internet",
        "loan",
        "work",
        "wallet"
    )

    val paletteColors: List<Long> = listOf(
        0xFFE06A4B, // Terracotta
        0xFF2E7D6B, // Deep Teal
        0xFFD4921A, // Warm Amber
        0xFF3E8E5A, // Leaf Green
        0xFF4A78B8, // Slate Blue
        0xFFC85A6E, // Dusty Rose
        0xFF8C5BA6, // Soft Plum
        0xFF2C90A6, // Lagoon Cyan
        0xFF6A6FB8, // Periwinkle Indigo
        0xFF7B766B, // Warm Stone
        0xFFB56B3D, // Cinnamon
        0xFF4E8C7C  // Sage
    )

    fun iconFor(key: String): ImageVector = when (key) {
        "food" -> Icons.Rounded.Restaurant
        "transport" -> Icons.Rounded.DirectionsBus
        "tea" -> Icons.Rounded.LocalCafe
        "groceries" -> Icons.Rounded.LocalGroceryStore
        "bills" -> Icons.Rounded.ReceiptLong
        "health" -> Icons.Rounded.LocalHospital
        "shopping" -> Icons.Rounded.ShoppingBag
        "recharge" -> Icons.Rounded.PhoneAndroid
        "education" -> Icons.Rounded.School
        "rent" -> Icons.Rounded.Home
        "fuel" -> Icons.Rounded.LocalGasStation
        "clothes" -> Icons.Rounded.Checkroom
        "entertainment" -> Icons.Rounded.LocalMovies
        "gift" -> Icons.Rounded.CardGiftcard
        "fitness" -> Icons.Rounded.FitnessCenter
        "family" -> Icons.Rounded.ChildCare
        "travel" -> Icons.Rounded.Flight
        "books" -> Icons.Rounded.AutoStories
        "pets" -> Icons.Rounded.Pets
        "beauty" -> Icons.Rounded.Spa
        "electricity" -> Icons.Rounded.Bolt
        "internet" -> Icons.Rounded.Wifi
        "loan" -> Icons.Rounded.AccountBalance
        "work" -> Icons.Rounded.Work
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        else -> Icons.Rounded.MoreHoriz
    }
}

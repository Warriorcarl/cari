package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_history")
data class SearchHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val keyword: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "product_results")
data class ProductResult(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val searchHistoryId: Int,
    val platform: String, // "Tokopedia", "Shopee", "TikTok Shop"
    val name: String,
    val shopName: String,
    val finalPrice: Double,
    val originalPrice: Double,
    val discountPercent: Int,
    val soldCount: Int,
    val rating: Double,
    val productUrl: String,
    val isBaitFiltered: Boolean = false // Indicates if a bait price was successfully detected & filtered
)

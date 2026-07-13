package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<SearchHistory>>

    @Query("SELECT * FROM product_results WHERE searchHistoryId = :historyId")
    fun getResultsForSearch(historyId: Int): Flow<List<ProductResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(searchHistory: SearchHistory): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductResults(results: List<ProductResult>)

    @Query("DELETE FROM search_history WHERE id = :id")
    suspend fun deleteSearchHistoryById(id: Int)

    @Query("DELETE FROM product_results WHERE searchHistoryId = :historyId")
    suspend fun deleteProductResultsByHistoryId(historyId: Int)

    @Transaction
    suspend fun deleteSearch(id: Int) {
        deleteProductResultsByHistoryId(id)
        deleteSearchHistoryById(id)
    }
}

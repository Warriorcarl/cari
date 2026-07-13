package com.example.data

import kotlinx.coroutines.flow.Flow

class TrackerRepository(private val trackerDao: TrackerDao) {
    val allHistory: Flow<List<SearchHistory>> = trackerDao.getAllHistory()

    fun getResultsForSearch(historyId: Int): Flow<List<ProductResult>> {
        return trackerDao.getResultsForSearch(historyId)
    }

    suspend fun saveSearchAndResults(keyword: String, results: List<ProductResult>): Long {
        val historyId = trackerDao.insertSearchHistory(SearchHistory(keyword = keyword))
        val resultsWithHistoryId = results.map { it.copy(searchHistoryId = historyId.toInt()) }
        trackerDao.insertProductResults(resultsWithHistoryId)
        return historyId
    }

    suspend fun deleteSearch(id: Int) {
        trackerDao.deleteSearch(id)
    }
}

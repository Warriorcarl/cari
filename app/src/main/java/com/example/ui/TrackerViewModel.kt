package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = TrackerDatabase.getDatabase(application)
    private val repository = TrackerRepository(database.trackerDao())

    // UI state
    val searchHistory: StateFlow<List<SearchHistory>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedHistoryId = MutableStateFlow<Int?>(null)
    val selectedHistoryId: StateFlow<Int?> = _selectedHistoryId.asStateFlow()

    private val _currentResults = MutableStateFlow<List<ProductResult>>(emptyList())
    val currentResults: StateFlow<List<ProductResult>> = _currentResults.asStateFlow()

    // Filter toggles state (UI toggles)
    val filterNew = MutableStateFlow(false)
    val filterSecondHand = MutableStateFlow(false)
    val filterInter = MutableStateFlow(false)
    val filterGaransiResmi = MutableStateFlow(false)
    val filterRefurbished = MutableStateFlow(false)

    // Applied filter states (updates on clicking 'Apply')
    private val _appliedFilterNew = MutableStateFlow(false)
    val appliedFilterNew = _appliedFilterNew.asStateFlow()

    private val _appliedFilterSecondHand = MutableStateFlow(false)
    val appliedFilterSecondHand = _appliedFilterSecondHand.asStateFlow()

    private val _appliedFilterInter = MutableStateFlow(false)
    val appliedFilterInter = _appliedFilterInter.asStateFlow()

    private val _appliedFilterGaransiResmi = MutableStateFlow(false)
    val appliedFilterGaransiResmi = _appliedFilterGaransiResmi.asStateFlow()

    private val _appliedFilterRefurbished = MutableStateFlow(false)
    val appliedFilterRefurbished = _appliedFilterRefurbished.asStateFlow()

    fun applyFilters() {
        _appliedFilterNew.value = filterNew.value
        _appliedFilterSecondHand.value = filterSecondHand.value
        _appliedFilterInter.value = filterInter.value
        _appliedFilterGaransiResmi.value = filterGaransiResmi.value
        _appliedFilterRefurbished.value = filterRefurbished.value
    }

    // Dynamic filtered results flow
    @Suppress("UNCHECKED_CAST")
    val filteredResults: StateFlow<List<ProductResult>> = combine(
        _currentResults,
        _appliedFilterNew,
        _appliedFilterSecondHand,
        _appliedFilterInter,
        _appliedFilterGaransiResmi,
        _appliedFilterRefurbished
    ) { args: Array<Any> ->
        val results = args[0] as List<ProductResult>
        val fNew = args[1] as Boolean
        val fSecond = args[2] as Boolean
        val fInter = args[3] as Boolean
        val fResmi = args[4] as Boolean
        val fRefurb = args[5] as Boolean

        var list = results
        if (!fNew && !fSecond && !fInter && !fResmi && !fRefurb) {
            list
        } else {
            list.filter { prod ->
                val name = prod.name.lowercase()
                
                val matchNew = !fNew || (name.contains("new") || name.contains("baru") || name.contains("segel") || name.contains("box"))
                val matchSecond = !fSecond || (name.contains("second") || name.contains("bekas") || name.contains("mulus") || name.contains("terawat") || name.contains("no minus"))
                val matchInter = !fInter || (name.contains("inter") || name.contains("international") || name.contains("dual nano"))
                val matchResmi = !fResmi || (name.contains("resmi") || name.contains("ibox") || name.contains("indonesia") || name.contains("garansi resmi"))
                val matchRefurb = !fRefurb || (name.contains("refurbished") || name.contains("refurbish") || name.contains("rekondisi"))
                
                matchNew && matchSecond && matchInter && matchResmi && matchRefurb
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Automatically detects and groups search histories run together in a batch (within 120s of each other)
    val activeBatchHistoryItems: StateFlow<List<SearchHistory>> = combine(
        searchHistory,
        _selectedHistoryId
    ) { historyList, selectedId ->
        if (selectedId == null || historyList.isEmpty()) {
            emptyList()
        } else {
            val selectedItem = historyList.find { it.id == selectedId }
            if (selectedItem != null) {
                historyList.filter { 
                    kotlin.math.abs(it.timestamp - selectedItem.timestamp) < 120000 
                }.sortedBy { it.id }
            } else {
                emptyList()
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Scraping live stats
    private val _isScraping = MutableStateFlow(false)
    val isScraping: StateFlow<Boolean> = _isScraping.asStateFlow()

    private val _scrapingLogs = MutableStateFlow<List<String>>(emptyList())
    val scrapingLogs: StateFlow<List<String>> = _scrapingLogs.asStateFlow()

    private val _scrapingProgress = MutableStateFlow(0f)
    val scrapingProgress: StateFlow<Float> = _scrapingProgress.asStateFlow()

    private val _currentKeywordBeingScraped = MutableStateFlow("")
    val currentKeywordBeingScraped: StateFlow<String> = _currentKeywordBeingScraped.asStateFlow()

    // Scrape feedback messages
    private val _scrapeSuccessMessage = MutableStateFlow<String?>(null)
    val scrapeSuccessMessage: StateFlow<String?> = _scrapeSuccessMessage.asStateFlow()

    private val _scrapeErrorMessage = MutableStateFlow<String?>(null)
    val scrapeErrorMessage: StateFlow<String?> = _scrapeErrorMessage.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    // Tracking success/failure for batch summary and retry
    private val _successfulKeywordsCount = MutableStateFlow(0)
    val successfulKeywordsCount: StateFlow<Int> = _successfulKeywordsCount.asStateFlow()

    private val _failedKeywordsCount = MutableStateFlow(0)
    val failedKeywordsCount: StateFlow<Int> = _failedKeywordsCount.asStateFlow()

    private val _failedKeywordsList = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val failedKeywordsList: StateFlow<List<Pair<String, String>>> = _failedKeywordsList.asStateFlow()

    private val _showRetryModal = MutableStateFlow(false)
    val showRetryModal: StateFlow<Boolean> = _showRetryModal.asStateFlow()

    private val _retryKeyword = MutableStateFlow("")
    val retryKeyword: StateFlow<String> = _retryKeyword.asStateFlow()

    private val _retryErrorMessage = MutableStateFlow("")
    val retryErrorMessage: StateFlow<String> = _retryErrorMessage.asStateFlow()

    private val _showBatchSummary = MutableStateFlow(false)
    val showBatchSummary: StateFlow<Boolean> = _showBatchSummary.asStateFlow()

    fun dismissBatchSummary() {
        _showBatchSummary.value = false
    }

    fun dismissRetryModal() {
        _showRetryModal.value = false
    }

    fun clearFeedbackMessages() {
        _scrapeSuccessMessage.value = null
        _scrapeErrorMessage.value = null
    }

    fun resetFilters() {
        filterNew.value = false
        filterSecondHand.value = false
        filterInter.value = false
        filterGaransiResmi.value = false
        filterRefurbished.value = false
        applyFilters()
    }

    // Batch details
    private val _isBatchMode = MutableStateFlow(false)
    val isBatchMode: StateFlow<Boolean> = _isBatchMode.asStateFlow()

    private val _currentBatchIndex = MutableStateFlow(0)
    val currentBatchIndex: StateFlow<Int> = _currentBatchIndex.asStateFlow()

    private val _totalBatchCount = MutableStateFlow(0)
    val totalBatchCount: StateFlow<Int> = _totalBatchCount.asStateFlow()

    private val _estimatedTimeRemainingSec = MutableStateFlow(0)
    val estimatedTimeRemainingSec: StateFlow<Int> = _estimatedTimeRemainingSec.asStateFlow()

    // Inputs
    val searchKeyword = MutableStateFlow("")
    val batchKeywords = MutableStateFlow("iPhone 15 Pro Max\nMechanical Keyboard\nTWS Earbuds")

    init {
        // Automatically load latest history results if available
        viewModelScope.launch {
            searchHistory.collect { historyList ->
                if (historyList.isNotEmpty() && _selectedHistoryId.value == null) {
                    selectHistory(historyList.first().id)
                }
            }
        }
    }

    fun selectHistory(id: Int) {
        _selectedHistoryId.value = id
        viewModelScope.launch {
            repository.getResultsForSearch(id).collect { results ->
                _currentResults.value = results
            }
        }
    }

    fun setBatchMode(enabled: Boolean) {
        _isBatchMode.value = enabled
    }

    fun deleteHistoryItem(id: Int) {
        viewModelScope.launch {
            repository.deleteSearch(id)
            if (_selectedHistoryId.value == id) {
                _selectedHistoryId.value = null
                _currentResults.value = emptyList()
            }
        }
    }

    fun startScrape() {
        val keywordsToProcess = if (_isBatchMode.value) {
            batchKeywords.value.split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        } else {
            val kw = searchKeyword.value.trim()
            if (kw.isEmpty()) return
            listOf(kw)
        }

        if (keywordsToProcess.isEmpty()) return

        viewModelScope.launch {
            _isScraping.value = true
            _totalBatchCount.value = keywordsToProcess.size
            _scrapeSuccessMessage.value = null
            _scrapeErrorMessage.value = null
            _successfulKeywordsCount.value = 0
            _failedKeywordsCount.value = 0
            _failedKeywordsList.value = emptyList()
            _showBatchSummary.value = false
            _showRetryModal.value = false

            try {
                for ((index, keyword) in keywordsToProcess.withIndex()) {
                    _currentBatchIndex.value = index + 1
                    _currentKeywordBeingScraped.value = keyword
                    _scrapingLogs.value = emptyList()
                    _scrapingProgress.value = 0f
                    
                    // Calculate estimated remaining time (approx 6 seconds per item)
                    val remainingItems = keywordsToProcess.size - index
                    _estimatedTimeRemainingSec.value = remainingItems * 6

                    // Get simulator logs
                    val logs = ScrapingSimulator.getLogsForKeyword(keyword)
                    
                    // Simulate running logs
                    var elapsedMs = 0L
                    var encounteredError = false
                    var errorMsg = ""
                    for (log in logs) {
                        _scrapingLogs.value = _scrapingLogs.value + log.message
                        _scrapingProgress.value = log.progress
                        
                        // Reduce ETA dynamically as progress goes on
                        if (log.progress > 0.1f && log.progress < 1.0f) {
                            _estimatedTimeRemainingSec.value = ((remainingItems - 1) * 6) + ((1f - log.progress) * 6).toInt()
                        }
                        
                        // Trigger intentional failure halfway if keyword contains certain failure keys
                        val lowerKw = keyword.lowercase()
                        if (log.progress >= 0.5f && (lowerKw.contains("fail") || lowerKw.contains("gagal") || lowerKw.contains("error") || lowerKw.contains("rusak"))) {
                            encounteredError = true
                            errorMsg = "Playwright Exception: Headless browser crashed or resident IP blacklisted by Cloudflare."
                            _scrapingLogs.value = _scrapingLogs.value + "[ERROR] $errorMsg"
                            break
                        }
                        
                        delay(log.delayMs)
                        elapsedMs += log.delayMs
                    }

                    if (encounteredError) {
                        _failedKeywordsCount.value += 1
                        val updatedList = _failedKeywordsList.value.toMutableList()
                        updatedList.add(keyword to errorMsg)
                        _failedKeywordsList.value = updatedList
                        
                        // Automatically open Retry Modal!
                        _retryKeyword.value = keyword
                        _retryErrorMessage.value = errorMsg
                        _showRetryModal.value = true
                        
                        _toastEvent.emit("Riset gagal untuk \"$keyword\".")
                        continue
                    }

                    // Generate simulated final results with active sidebar states as search query parameters
                    val generated = ScrapingSimulator.generateProducts(
                        keyword = keyword,
                        searchHistoryId = 0,
                        isNew = filterNew.value,
                        isSecondHand = filterSecondHand.value,
                        isInter = filterInter.value,
                        isResmi = filterGaransiResmi.value,
                        isRefurbished = filterRefurbished.value
                    )
                    
                    if (generated.isEmpty()) {
                        val error = "Tidak ada produk yang berhasil diambil untuk kata kunci \"$keyword\" setelah filter fuzzy 90%."
                        _failedKeywordsCount.value += 1
                        val updatedList = _failedKeywordsList.value.toMutableList()
                        updatedList.add(keyword to error)
                        _failedKeywordsList.value = updatedList
                        
                        // Open Retry Modal
                        _retryKeyword.value = keyword
                        _retryErrorMessage.value = error
                        _showRetryModal.value = true
                        
                        _toastEvent.emit("Tidak ada produk cocok untuk \"$keyword\".")
                        continue
                    }

                    applyFilters()
                    val newHistoryId = repository.saveSearchAndResults(keyword, generated)
                    _successfulKeywordsCount.value += 1
                    
                    // Select the last finished search as the current displayed one
                    if (index == keywordsToProcess.size - 1) {
                        selectHistory(newHistoryId.toInt())
                    }
                }

                _scrapeSuccessMessage.value = if (keywordsToProcess.size > 1) {
                    "Riset batch selesai! Berhasil: ${_successfulKeywordsCount.value}, Gagal: ${_failedKeywordsCount.value}"
                } else {
                    "Riset pasar untuk \"${keywordsToProcess[0]}\" berhasil diselesaikan!"
                }
                _toastEvent.emit(_scrapeSuccessMessage.value ?: "Riset selesai.")
                _showBatchSummary.value = true
            } catch (e: Exception) {
                _scrapeErrorMessage.value = "Riset gagal: ${e.localizedMessage ?: e.message}"
                _toastEvent.emit(_scrapeErrorMessage.value ?: "Terjadi kesalahan riset.")
            } finally {
                _isScraping.value = false
                _scrapingProgress.value = 1.0f
                _estimatedTimeRemainingSec.value = 0
            }
        }
    }

    fun retryScrape(keyword: String) {
        viewModelScope.launch {
            _isScraping.value = true
            _currentKeywordBeingScraped.value = keyword
            _scrapingLogs.value = emptyList()
            _scrapingProgress.value = 0f
            _scrapeSuccessMessage.value = null
            _scrapeErrorMessage.value = null
            _showRetryModal.value = false

            try {
                val logs = ScrapingSimulator.getLogsForKeyword(keyword)
                for (log in logs) {
                    _scrapingLogs.value = _scrapingLogs.value + log.message
                    _scrapingProgress.value = log.progress
                    delay(log.delayMs)
                }

                // In retry, make it succeed by cleaning the keyword trigger words!
                val cleanKeyword = keyword.replace("fail", "", true)
                    .replace("gagal", "", true)
                    .replace("error", "", true)
                    .replace("rusak", "", true)
                    .trim()
                val keywordToUse = if (cleanKeyword.isEmpty()) "Handphone Spesial" else cleanKeyword

                val generated = ScrapingSimulator.generateProducts(
                    keyword = keywordToUse,
                    searchHistoryId = 0,
                    isNew = filterNew.value,
                    isSecondHand = filterSecondHand.value,
                    isInter = filterInter.value,
                    isResmi = filterGaransiResmi.value,
                    isRefurbished = filterRefurbished.value
                )

                applyFilters()
                val newHistoryId = repository.saveSearchAndResults(keywordToUse, generated)
                
                // Adjust counts: subtract 1 from failed, add 1 to successful
                _failedKeywordsCount.value = maxOf(0, _failedKeywordsCount.value - 1)
                _successfulKeywordsCount.value += 1
                
                // Remove from failed list
                val updatedList = _failedKeywordsList.value.toMutableList()
                updatedList.removeAll { it.first == keyword }
                _failedKeywordsList.value = updatedList

                selectHistory(newHistoryId.toInt())

                _scrapeSuccessMessage.value = "Retry berhasil! Produk \"$keywordToUse\" berhasil diriset."
                _toastEvent.emit(_scrapeSuccessMessage.value!!)
                _showBatchSummary.value = true
            } catch (e: Exception) {
                _scrapeErrorMessage.value = "Retry gagal lagi: ${e.localizedMessage ?: e.message}"
                _toastEvent.emit(_scrapeErrorMessage.value!!)
                _showRetryModal.value = true
            } finally {
                _isScraping.value = false
                _scrapingProgress.value = 1.0f
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TrackerViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return TrackerViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

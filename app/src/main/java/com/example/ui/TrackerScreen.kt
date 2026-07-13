package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ProductResult
import com.example.data.SearchHistory
import com.example.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(
    viewModel: TrackerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    // Observe State from ViewModel
    val isScraping by viewModel.isScraping.collectAsStateWithLifecycle()
    val scrapingProgress by viewModel.scrapingProgress.collectAsStateWithLifecycle()
    val scrapingLogs by viewModel.scrapingLogs.collectAsStateWithLifecycle()
    val currentKeywordBeingScraped by viewModel.currentKeywordBeingScraped.collectAsStateWithLifecycle()
    val isBatchMode by viewModel.isBatchMode.collectAsStateWithLifecycle()
    val currentBatchIndex by viewModel.currentBatchIndex.collectAsStateWithLifecycle()
    val totalBatchCount by viewModel.totalBatchCount.collectAsStateWithLifecycle()
    val etaSec by viewModel.estimatedTimeRemainingSec.collectAsStateWithLifecycle()

    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val selectedHistoryId by viewModel.selectedHistoryId.collectAsStateWithLifecycle()
    val currentResults by viewModel.filteredResults.collectAsStateWithLifecycle()

    val searchKeyword by viewModel.searchKeyword.collectAsStateWithLifecycle()
    val batchKeywords by viewModel.batchKeywords.collectAsStateWithLifecycle()

    // Screen Tabs
    var activeTab by remember { mutableIntStateOf(0) } // 0: Tracker, 1: Python Blueprint

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val filterNew by viewModel.filterNew.collectAsStateWithLifecycle()
    val filterSecondHand by viewModel.filterSecondHand.collectAsStateWithLifecycle()
    val filterInter by viewModel.filterInter.collectAsStateWithLifecycle()
    val filterGaransiResmi by viewModel.filterGaransiResmi.collectAsStateWithLifecycle()
    val filterRefurbished by viewModel.filterRefurbished.collectAsStateWithLifecycle()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color.White,
                modifier = Modifier.width(300.dp).testTag("sidebar_drawer")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = SleekPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Filter Riset Pasar",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = SleekText
                        )
                    }

                    HorizontalDivider(color = SleekBorder.copy(alpha = 0.15f))

                    Text(
                        text = "Kondisi & Legalitas Barang:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekMuted
                    )

                    FilterCheckboxRow(
                        label = "Baru (New)",
                        checked = filterNew,
                        onCheckedChange = { viewModel.filterNew.value = it },
                        tag = "checkbox_new"
                    )

                    FilterCheckboxRow(
                        label = "Bekas (Second Hand)",
                        checked = filterSecondHand,
                        onCheckedChange = { viewModel.filterSecondHand.value = it },
                        tag = "checkbox_second"
                    )

                    FilterCheckboxRow(
                        label = "Internasional (Inter)",
                        checked = filterInter,
                        onCheckedChange = { viewModel.filterInter.value = it },
                        tag = "checkbox_inter"
                    )

                    FilterCheckboxRow(
                        label = "Garansi Resmi (iBox)",
                        checked = filterGaransiResmi,
                        onCheckedChange = { viewModel.filterGaransiResmi.value = it },
                        tag = "checkbox_resmi"
                    )

                    FilterCheckboxRow(
                        label = "Refurbished / Rekondisi",
                        checked = filterRefurbished,
                        onCheckedChange = { viewModel.filterRefurbished.value = it },
                        tag = "checkbox_refurbished"
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    HorizontalDivider(color = SleekBorder.copy(alpha = 0.15f))

                    Button(
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.startScrape()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("apply_filter_sidebar_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Terapkan", tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Terapkan & Riset", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Buka Filter",
                                tint = SleekPrimary
                            )
                        }
                    },
                    title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(SleekPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = "Query Stats Icon",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "MarketScout Pro",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            color = SleekText,
                            fontSize = 20.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = SleekBg,
                    titleContentColor = SleekText
                ),
                modifier = Modifier.background(SleekBg)
            )
        },
        bottomBar = {
            // High fidelity bottom navigation tabs
            NavigationBar(
                containerColor = SleekInputBg,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .border(BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)))
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Scout"
                        )
                    },
                    label = { Text("Scout", fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SleekText,
                        selectedTextColor = SleekText,
                        indicatorColor = SleekSecondaryContainer,
                        unselectedIconColor = SleekMuted,
                        unselectedTextColor = SleekMuted
                    )
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "Python Blueprint"
                        )
                    },
                    label = { Text("Python Hub", fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SleekText,
                        selectedTextColor = SleekText,
                        indicatorColor = SleekSecondaryContainer,
                        unselectedIconColor = SleekMuted,
                        unselectedTextColor = SleekMuted
                    )
                )
            }
        },
        containerColor = SleekBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(SleekBg)
        ) {
            if (activeTab == 0) {
                // TRACKER TAB
                TrackerTabContent(
                    viewModel = viewModel,
                    isScraping = isScraping,
                    scrapingProgress = scrapingProgress,
                    scrapingLogs = scrapingLogs,
                    currentKeywordBeingScraped = currentKeywordBeingScraped,
                    isBatchMode = isBatchMode,
                    currentBatchIndex = currentBatchIndex,
                    totalBatchCount = totalBatchCount,
                    etaSec = etaSec,
                    searchHistory = searchHistory,
                    selectedHistoryId = selectedHistoryId,
                    currentResults = currentResults,
                    searchKeyword = searchKeyword,
                    batchKeywords = batchKeywords,
                    context = context
                )
            } else {
                // PYTHON BLUEPRINT & CODE TAB
                PythonBlueprintTabContent(
                    clipboardManager = clipboardManager,
                    context = context
                )
            }
        }
    }
}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackerTabContent(
    viewModel: TrackerViewModel,
    isScraping: Boolean,
    scrapingProgress: Float,
    scrapingLogs: List<String>,
    currentKeywordBeingScraped: String,
    isBatchMode: Boolean,
    currentBatchIndex: Int,
    totalBatchCount: Int,
    etaSec: Int,
    searchHistory: List<SearchHistory>,
    selectedHistoryId: Int?,
    currentResults: List<ProductResult>,
    searchKeyword: String,
    batchKeywords: String,
    context: android.content.Context
) {
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val activeBatchHistoryItems by viewModel.activeBatchHistoryItems.collectAsStateWithLifecycle()
    var showHistoryDialog by remember { mutableStateOf(false) }
    var isLogsExpanded by remember { mutableStateOf(false) }

    val scrapeSuccessMessage by viewModel.scrapeSuccessMessage.collectAsStateWithLifecycle()
    val scrapeErrorMessage by viewModel.scrapeErrorMessage.collectAsStateWithLifecycle()

    val successfulKeywordsCount by viewModel.successfulKeywordsCount.collectAsStateWithLifecycle()
    val failedKeywordsCount by viewModel.failedKeywordsCount.collectAsStateWithLifecycle()
    val failedKeywordsList by viewModel.failedKeywordsList.collectAsStateWithLifecycle()
    val showRetryModal by viewModel.showRetryModal.collectAsStateWithLifecycle()
    val retryKeyword by viewModel.retryKeyword.collectAsStateWithLifecycle()
    val retryErrorMessage by viewModel.retryErrorMessage.collectAsStateWithLifecycle()
    val showBatchSummary by viewModel.showBatchSummary.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Header & Info Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SleekSecondaryContainer.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, SleekSecondaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alat Riset Harga Pasar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SleekPrimary
                    )
                    Text(
                        text = "Analisis otomatis Shopee, Tokopedia & TikTok Shop untuk melacak harga termurah, terlaris, dan variasi palsu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SleekMuted
                    )
                }
                
                // History Button
                IconButton(
                    onClick = { showHistoryDialog = true },
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SleekSecondaryContainer)
                        .testTag("history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "History",
                        tint = SleekPrimary
                    )
                }
            }
        }

        // AUTO RETRY MODAL ON CRITICAL SCRAPE FAILURE
        if (showRetryModal) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { viewModel.dismissRetryModal() }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("retry_modal_card"),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = Color(0xFFD32F2F),
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Riset Terganggu / Gagal",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = SleekText
                            )
                        }

                        Text(
                            text = "Krawler mendeteksi proteksi bot atau kesalahan akses halaman pada kata kunci:",
                            fontSize = 12.sp,
                            color = SleekMuted
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.05f))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "\"$retryKeyword\"",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = SleekText
                            )
                        }

                        Text(
                            text = "Pesan Kesalahan:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleekText
                        )

                        Text(
                            text = retryErrorMessage,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFC62828),
                            lineHeight = 15.sp
                        )

                        Text(
                            text = "Tekan tombol 'Retry' untuk membersihkan parameter pencarian buruk, melewati cookie scraping, dan memaksa pengambilan data ulang.",
                            fontSize = 11.sp,
                            color = SleekMuted,
                            lineHeight = 15.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { viewModel.dismissRetryModal() }) {
                                Text("Tutup", color = SleekMuted, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { viewModel.retryScrape(retryKeyword) },
                                colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Cepat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // GLOBAL TOAST / STATUS NOTIFICATION (LOADING/SUCCESS/ERROR STAGES)
        AnimatedVisibility(visible = isScraping) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_loading_toast"),
                colors = CardDefaults.cardColors(containerColor = SleekPrimary.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = SleekPrimary,
                        strokeWidth = 2.dp
                      )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tahap Riset Aktif: Menghubungi Crawler...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SleekText
                        )
                        Text(
                            text = "Menyaring bait price & memeriksa metadata JSON-LD untuk \"$currentKeywordBeingScraped\"...",
                            fontSize = 11.sp,
                            color = SleekMuted
                        )
                    }
                }
            }
        }

        // BATCH SUMMARY CARD
        if (showBatchSummary && !isScraping) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("batch_summary_card"),
                colors = CardDefaults.cardColors(containerColor = SleekSecondaryContainer.copy(alpha = 0.25f)),
                border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(imageVector = Icons.Default.TrendingUp, contentDescription = null, tint = SleekPrimary)
                            Text("Ringkasan Hasil Batch Riset", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SleekText)
                        }
                        IconButton(
                            onClick = { viewModel.dismissBatchSummary() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup", tint = SleekMuted, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            border = BorderStroke(1.dp, Color(0xFF81C784)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("BERHASIL", fontSize = 9.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                                Text("${successfulKeywordsCount} produk", fontSize = 15.sp, color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold)
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = if (failedKeywordsCount > 0) Color(0xFFFFEBEE) else Color(0xFFECEFF1)),
                            border = BorderStroke(1.dp, if (failedKeywordsCount > 0) Color(0xFFE57373) else Color(0xFFCFD8DC)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("GAGAL/TERTUNDA", fontSize = 9.sp, color = if (failedKeywordsCount > 0) Color(0xFFC62828) else Color(0xFF546E7A), fontWeight = FontWeight.Bold)
                                Text("${failedKeywordsCount} produk", fontSize = 15.sp, color = if (failedKeywordsCount > 0) Color(0xFFB71C1C) else Color(0xFF37474F), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (failedKeywordsList.isNotEmpty()) {
                        Text("Solusi Kegagalan & Retry Cepat:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SleekText)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            failedKeywordsList.forEach { (kw, reason) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White)
                                        .border(1.dp, Color(0xFFFFCDD2), RoundedCornerShape(8.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = kw, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = SleekText)
                                        Text(text = reason, fontSize = 10.sp, color = Color(0xFFD32F2F))
                                    }
                                    Button(
                                        onClick = { viewModel.retryScrape(kw) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Retry", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE8F5E9))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                            Text("Semua riset selesai diparsing menggunakan filter akurasi fuzzy 90%!", fontSize = 11.sp, color = Color(0xFF1B5E20))
                        }
                    }
                }
            }
        }

        // FEEDBACK BANNERS (Success / Error alerts)
        if (scrapeSuccessMessage != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scrape_success_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)), // Light green
                border = BorderStroke(1.dp, Color(0xFF81C784)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = scrapeSuccessMessage!!,
                            color = Color(0xFF1B5E20),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(
                        onClick = { viewModel.clearFeedbackMessages() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (scrapeErrorMessage != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scrape_error_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)), // Light red
                border = BorderStroke(1.dp, Color(0xFFE57373)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Error",
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = scrapeErrorMessage!!,
                            color = Color(0xFFB71C1C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(
                        onClick = { viewModel.clearFeedbackMessages() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFC62828),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // INPUT & TRIGGER PANEL (Hidden when actively scraping)
        if (!isScraping) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Elegant Filter Options Card
                    var isFilterExpanded by remember { mutableStateOf(false) }
                    
                    val filterNew by viewModel.filterNew.collectAsStateWithLifecycle()
                    val filterSecondHand by viewModel.filterSecondHand.collectAsStateWithLifecycle()
                    val filterInter by viewModel.filterInter.collectAsStateWithLifecycle()
                    val filterGaransiResmi by viewModel.filterGaransiResmi.collectAsStateWithLifecycle()
                    val filterRefurbished by viewModel.filterRefurbished.collectAsStateWithLifecycle()
                    
                    val appliedNew by viewModel.appliedFilterNew.collectAsStateWithLifecycle()
                    val appliedSecond by viewModel.appliedFilterSecondHand.collectAsStateWithLifecycle()
                    val appliedInter by viewModel.appliedFilterInter.collectAsStateWithLifecycle()
                    val appliedResmi by viewModel.appliedFilterGaransiResmi.collectAsStateWithLifecycle()
                    val appliedRefurb by viewModel.appliedFilterRefurbished.collectAsStateWithLifecycle()

                    val anyApplied = appliedNew || appliedSecond || appliedInter || appliedResmi || appliedRefurb

                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("filter_options_card"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (anyApplied) SleekSecondaryContainer.copy(alpha = 0.2f) else SleekInputBg.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, if (anyApplied) SleekPrimary.copy(alpha = 0.3f) else SleekBorder.copy(alpha = 0.05f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isFilterExpanded = !isFilterExpanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.FilterAlt,
                                        contentDescription = "Filter",
                                        tint = if (anyApplied) SleekPrimary else SleekMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Filter Atribut Produk",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (anyApplied) SleekPrimary else SleekText
                                    )
                                    if (anyApplied) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(SleekPrimary)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("Aktif", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = if (isFilterExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand",
                                    tint = SleekMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (isFilterExpanded) {
                                HorizontalDivider(color = SleekBorder.copy(alpha = 0.1f), thickness = 1.dp)
                                
                                Text(
                                    text = "Pilih kriteria untuk memfilter hasil pencarian:",
                                    fontSize = 11.sp,
                                    color = SleekMuted
                                )

                                // Custom Toggle FlowRow
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChipToggle(
                                        label = "Baru (New)",
                                        checked = filterNew,
                                        onCheckedChange = { viewModel.filterNew.value = it }
                                    )
                                    FilterChipToggle(
                                        label = "Bekas (Second Hand)",
                                        checked = filterSecondHand,
                                        onCheckedChange = { viewModel.filterSecondHand.value = it }
                                    )
                                    FilterChipToggle(
                                        label = "Inter / International",
                                        checked = filterInter,
                                        onCheckedChange = { viewModel.filterInter.value = it }
                                    )
                                    FilterChipToggle(
                                        label = "Garansi Resmi",
                                        checked = filterGaransiResmi,
                                        onCheckedChange = { viewModel.filterGaransiResmi.value = it }
                                    )
                                    FilterChipToggle(
                                        label = "Refurbished / Rekondisi",
                                        checked = filterRefurbished,
                                        onCheckedChange = { viewModel.filterRefurbished.value = it }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (anyApplied) {
                                        TextButton(
                                            onClick = {
                                                viewModel.filterNew.value = false
                                                viewModel.filterSecondHand.value = false
                                                viewModel.filterInter.value = false
                                                viewModel.filterGaransiResmi.value = false
                                                viewModel.filterRefurbished.value = false
                                                viewModel.applyFilters()
                                            }
                                        ) {
                                            Text("Reset", fontSize = 11.sp, color = Color.Red)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    
                                    Button(
                                        onClick = { viewModel.applyFilters() },
                                        colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Apply Filter", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Mode Selector Tab (Single vs Batch)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SleekInputBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { viewModel.setBatchMode(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("single_mode_tab"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isBatchMode) SleekPrimary else Color.Transparent,
                                contentColor = if (!isBatchMode) Color.White else SleekMuted
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Satu Barang", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { viewModel.setBatchMode(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("batch_mode_tab"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isBatchMode) SleekPrimary else Color.Transparent,
                                contentColor = if (isBatchMode) Color.White else SleekMuted
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Batch (Banyak)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Fields
                    if (!isBatchMode) {
                        OutlinedTextField(
                            value = searchKeyword,
                            onValueChange = { viewModel.searchKeyword.value = it },
                            label = { Text("Nama Barang / Kata Kunci") },
                            placeholder = { Text("Misal: iPhone 15 Pro Max, Keyboard...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_keyword_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SleekPrimary,
                                unfocusedBorderColor = SleekBorder.copy(alpha = 0.2f),
                                focusedContainerColor = SleekInputBg,
                                unfocusedContainerColor = SleekInputBg,
                                focusedLabelColor = SleekPrimary,
                                unfocusedLabelColor = SleekMuted,
                                focusedTextColor = SleekText,
                                unfocusedTextColor = SleekText
                            ),
                            singleLine = true,
                            trailingIcon = {
                                if (searchKeyword.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.searchKeyword.value = "" }) {
                                        Icon(Icons.Default.Delete, "Hapus", tint = SleekMuted)
                                    }
                                }
                            }
                        )
                    } else {
                        val filePickerLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.GetContent()
                        ) { uri ->
                            uri?.let {
                                try {
                                    context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                                        val lines = reader.readLines()
                                        val keywords = lines.map { line ->
                                            line.replace("\"", "").replace("'", "").trim()
                                        }.filter { line -> line.isNotEmpty() }
                                        
                                        if (keywords.isNotEmpty()) {
                                            viewModel.batchKeywords.value = keywords.joinToString("\n")
                                            Toast.makeText(context, "Berhasil mengimpor ${keywords.size} barang dari file!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Gagal membaca file: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = batchKeywords,
                                onValueChange = { viewModel.batchKeywords.value = it },
                                label = { Text("Daftar Barang (Satu per Baris)") },
                                placeholder = { Text("iPhone 15 Pro Max\nMechanical Keyboard\nTWS Earbuds...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .testTag("batch_keywords_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SleekPrimary,
                                    unfocusedBorderColor = SleekBorder.copy(alpha = 0.2f),
                                    focusedContainerColor = SleekInputBg,
                                    unfocusedContainerColor = SleekInputBg,
                                    focusedLabelColor = SleekPrimary,
                                    unfocusedLabelColor = SleekMuted,
                                    focusedTextColor = SleekText,
                                    unfocusedTextColor = SleekText
                                ),
                                singleLine = false
                            )
                            
                            // File Upload Trigger Area
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SleekSecondaryContainer.copy(alpha = 0.4f))
                                    .border(BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.15f)), RoundedCornerShape(8.dp))
                                    .clickable { filePickerLauncher.launch("*/*") }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = "Unggah File", tint = SleekPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Unggah File Daftar Barang (CSV/TXT)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekPrimary
                                )
                            }

                            // Sample Autoload buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.batchKeywords.value = "iPhone 15 Pro Max\nMechanical Keyboard\nTWS Earbuds" },
                                    colors = ButtonDefaults.buttonColors(containerColor = SleekInputBg),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Load Sampel Tech", fontSize = 11.sp, color = SleekPrimary, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { viewModel.batchKeywords.value = "Susu Formula SGM 1+\nSepatu Running Aerostreet" },
                                    colors = ButtonDefaults.buttonColors(containerColor = SleekInputBg),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Load Sampel Retail", fontSize = 11.sp, color = SleekPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Trigger Button
                    Button(
                        onClick = { viewModel.startScrape() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_scrape_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBatchMode) "Mulai Riset Batch (Playwright)" else "Mulai Riset Pasar",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // LIVE SCRAPING BATCH MANAGER & TERMINAL
        if (isScraping) {
            BatchManagerComponent(
                isScraping = isScraping,
                scrapingProgress = scrapingProgress,
                scrapingLogs = scrapingLogs,
                currentKeywordBeingScraped = currentKeywordBeingScraped,
                currentBatchIndex = currentBatchIndex,
                totalBatchCount = totalBatchCount,
                etaSec = etaSec
            )
        }

        // RESULTS METRICS & ANALYSIS REPORT (Shown when not scraping and results exist)
        if (!isScraping && currentResults.isNotEmpty()) {
            val legitimateResults = currentResults.filter { !it.isBaitFiltered }
            val baitResults = currentResults.filter { it.isBaitFiltered }

            if (legitimateResults.isNotEmpty()) {
                val priceKing = legitimateResults.minByOrNull { it.finalPrice }
                val bestSeller = legitimateResults.maxByOrNull { it.soldCount }

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Batch Tabs for switching between items
                    if (activeBatchHistoryItems.size > 1) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.15f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Category,
                                        contentDescription = "Pilih Produk",
                                        tint = SleekPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Hasil Riset Batch (Pilih tab untuk beralih):",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekMuted,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                val selectedIndex = activeBatchHistoryItems.indexOfFirst { it.id == selectedHistoryId }.coerceAtLeast(0)
                                ScrollableTabRow(
                                    selectedTabIndex = selectedIndex,
                                    containerColor = Color.Transparent,
                                    contentColor = SleekPrimary,
                                    edgePadding = 0.dp,
                                    modifier = Modifier.fillMaxWidth().testTag("batch_tabs")
                                ) {
                                    activeBatchHistoryItems.forEachIndexed { index, item ->
                                        val isSelected = index == selectedIndex
                                        Tab(
                                            selected = isSelected,
                                            onClick = { viewModel.selectHistory(item.id) },
                                            modifier = Modifier.testTag("batch_tab_${item.id}"),
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = SleekPrimary,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = item.keyword,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) SleekPrimary else SleekMuted
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title section
                    val selectedSearch = searchHistory.find { it.id == selectedHistoryId }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Hasil Riset: \"${selectedSearch?.keyword ?: ""}\"",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = SleekText
                            )
                            Text(
                                text = selectedSearch?.let { formatDate(it.timestamp) } ?: "",
                                fontSize = 11.sp,
                                color = SleekMuted
                            )
                        }
                        
                        Button(
                            onClick = {
                                selectedSearch?.let { search ->
                                    shareToWhatsApp(context, search.keyword, currentResults)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("share_whatsapp_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Bagikan ke WA", modifier = Modifier.size(14.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bagikan ke WA", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Market Comparison Section matching Sleek layout in a beautiful GRID
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SleekSecondaryContainer.copy(alpha = 0.3f)),
                        border = BorderStroke(1.dp, SleekSecondaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = "Market Comparison",
                                    tint = SleekPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Rangkuman Hasil Analisis (Grid Dashboard)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekText
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Column 1: Price King
                                priceKing?.let { king ->
                                    val platformColor = getPlatformColor(king.platform)
                                    Card(
                                        modifier = Modifier.weight(1f),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color.Red, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = "PRICE KING",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SleekPrimary,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                            
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(platformColor.copy(alpha = 0.15f))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = king.platform + " • " + king.shopName,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = platformColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Text(
                                                text = king.name,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SleekText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.heightIn(min = 32.dp)
                                            )

                                            Column {
                                                Text(
                                                    text = "Rp ${formatPrice(king.finalPrice)}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = getPlatformColor("Tokopedia"),
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "Harga Termurah",
                                                    fontSize = 8.sp,
                                                    color = SleekMuted
                                                )
                                            }

                                            // Action Buttons: link, copy, share
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                IconButton(
                                                    onClick = { launchBrowser(context, king.productUrl) },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(SleekInputBg)
                                                ) {
                                                    Icon(Icons.Default.Link, contentDescription = "Open", tint = SleekPrimary, modifier = Modifier.size(12.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(king.productUrl))
                                                        Toast.makeText(context, "Link disalin!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(SleekInputBg)
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = SleekPrimary, modifier = Modifier.size(12.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_SUBJECT, king.name)
                                                            putExtra(Intent.EXTRA_TEXT, "Beli ${king.name} termurah di ${king.platform} seharga Rp ${formatPrice(king.finalPrice)}: ${king.productUrl}")
                                                        }
                                                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan"))
                                                    },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(SleekInputBg)
                                                ) {
                                                    Icon(Icons.Default.Share, contentDescription = "Share", tint = SleekPrimary, modifier = Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                // Column 2: Best Seller
                                bestSeller?.let { seller ->
                                    val platformColor = getPlatformColor(seller.platform)
                                    Card(
                                        modifier = Modifier.weight(1f),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFF9E0B), modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = "BEST SELLER",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SleekPrimary,
                                                    letterSpacing = 0.5.sp
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(platformColor.copy(alpha = 0.15f))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = seller.platform + " • " + seller.shopName,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = platformColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Text(
                                                text = seller.name,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SleekText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.heightIn(min = 32.dp)
                                            )

                                            Column {
                                                Text(
                                                    text = "Rp ${formatPrice(seller.finalPrice)}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = getPlatformColor("Tokopedia"),
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "${formatVolume(seller.soldCount)}+ Terjual",
                                                    fontSize = 8.sp,
                                                    color = SleekMuted,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            // Action Buttons: link, copy, share
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                IconButton(
                                                    onClick = { launchBrowser(context, seller.productUrl) },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(SleekInputBg)
                                                ) {
                                                    Icon(Icons.Default.Link, contentDescription = "Open", tint = SleekPrimary, modifier = Modifier.size(12.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(seller.productUrl))
                                                        Toast.makeText(context, "Link disalin!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(SleekInputBg)
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = SleekPrimary, modifier = Modifier.size(12.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_SUBJECT, seller.name)
                                                            putExtra(Intent.EXTRA_TEXT, "Beli ${seller.name} terlaris di ${seller.platform} seharga Rp ${formatPrice(seller.finalPrice)}: ${seller.productUrl}")
                                                        }
                                                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan"))
                                                    },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(SleekInputBg)
                                                ) {
                                                    Icon(Icons.Default.Share, contentDescription = "Share", tint = SleekPrimary, modifier = Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Price Distribution Visualizer
                    PriceDistributionChart(results = currentResults)

                    // 5 List Comparison across 3 marketplaces
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Compare,
                                    contentDescription = "Komparasi 3 Marketplace",
                                    tint = SleekPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Komparasi Harga (Top 5 per Platform)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = SleekText
                                )
                            }
                            
                            listOf("Tokopedia", "Shopee", "TikTok Shop").forEach { platformName ->
                                val platformProds = legitimateResults.filter { it.platform == platformName }.sortedBy { it.finalPrice }.take(5)
                                
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(getPlatformColor(platformName))
                                        )
                                        Text(
                                            text = platformName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = getPlatformColor(platformName)
                                        )
                                    }
                                    
                                    if (platformProds.isNotEmpty()) {
                                        platformProds.forEachIndexed { idx, prod ->
                                            val isCheapestOnPlatform = idx == 0
                                            val isGlobalCheapest = prod.finalPrice == priceKing?.finalPrice
                                            val labelText = when {
                                                isCheapestOnPlatform && isGlobalCheapest -> " (paling murah di ${platformName.lowercase()} dan juaranya 🏆)"
                                                isCheapestOnPlatform -> " (paling murah di ${platformName.lowercase()})"
                                                else -> ""
                                            }
                                            
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isCheapestOnPlatform) getPlatformColor(platformName).copy(alpha = 0.05f) else SleekInputBg.copy(alpha = 0.3f))
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}.",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = SleekText
                                                    )
                                                    Column {
                                                        Text(
                                                            text = "${prod.shopName} - ${prod.name}",
                                                            fontSize = 12.sp,
                                                            color = SleekText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (labelText.isNotEmpty()) {
                                                            Text(
                                                                text = labelText,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isGlobalCheapest) SleekPrimary else getPlatformColor(platformName)
                                                            )
                                                        }
                                                    }
                                                }
                                                
                                                Text(
                                                    text = "Rp ${formatPrice(prod.finalPrice)}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = SleekText
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Data tidak tersedia.",
                                            fontSize = 11.sp,
                                            color = SleekMuted,
                                            modifier = Modifier.padding(start = 16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }

                    // Comparative Price Distribution Graph (Top 5 Valid Prices Side-by-Side)
                    InteractivePriceDistributionChart(currentResults = currentResults)

                    // Smart Bait-Filter Information Log
                    if (baitResults.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SleekSecondaryContainer.copy(alpha = 0.2f)),
                            border = BorderStroke(1.dp, SleekSecondaryContainer.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Bait Protection active",
                                    tint = SleekPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Proteksi Variasi Aktif: Berhasil menyaring ${baitResults.size} 'Harga Pancingan' aksesoris murah agar data riset akurat.",
                                    fontSize = 11.sp,
                                    color = SleekPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // TAB BED MARKETPLACES RESULTS VIEWS
                    var selectedPlatformTab by remember { mutableIntStateOf(0) } // 0: Tokopedia, 1: Shopee, 2: TikTok Shop
                    val platformList = listOf("Tokopedia", "Shopee", "TikTok Shop")
                    val currentSelectedPlatformName = platformList[selectedPlatformTab]
                    
                    val platformProducts = legitimateResults.filter { it.platform == currentSelectedPlatformName }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TabRow(
                            selectedTabIndex = selectedPlatformTab,
                            containerColor = SleekInputBg,
                            contentColor = SleekText,
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedPlatformTab]),
                                    color = getPlatformColor(currentSelectedPlatformName)
                                )
                            },
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        ) {
                            platformList.forEachIndexed { index, platform ->
                                Tab(
                                    selected = selectedPlatformTab == index,
                                    onClick = { selectedPlatformTab = index },
                                    text = {
                                        Text(
                                            platform,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (selectedPlatformTab == index) getPlatformColor(platform) else MutedText
                                        )
                                    }
                                )
                            }
                        }

                        // Product list inside platform
                        if (platformProducts.isNotEmpty()) {
                            platformProducts.forEach { product ->
                                ProductRowItem(product = product, context = context)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Tidak ada produk untuk platform ini.", color = MutedText, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        } else if (!isScraping && currentResults.isEmpty()) {
            // Welcome / Empty State
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (searchHistory.isNotEmpty()) {
                        // There are searches, but filters are hiding everything
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color.Red.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Tidak Ada Produk yang Cocok",
                            fontWeight = FontWeight.Bold,
                            color = SleekText,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Riset berhasil dijalankan, tetapi tidak ada produk yang cocok dengan filter aktif Anda (misal: 'Baru', 'Second Hand', dll.).",
                            color = SleekMuted,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.resetFilters() },
                            colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("reset_filters_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset Semua Filter", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // No history at all
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = SleekPrimary.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "Belum Ada Riwayat Riset",
                            fontWeight = FontWeight.Bold,
                            color = SleekText,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Masukkan kata kunci di atas dan tekan 'Mulai Riset' untuk meluncurkan crawler async.",
                            color = SleekMuted,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        }

        // COLLAPSIBLE PROCESS LOG PANEL (FOR POST-RUN DEBUGGING / REAL-TIME MONITORING)
        if (scrapingLogs.isNotEmpty() && !isScraping) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collapsible_process_log_panel"),
                colors = CardDefaults.cardColors(containerColor = SleekTerminalBg),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SleekTerminalAccent.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isLogsExpanded = !isLogsExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(SleekTerminalSuccess)
                            )
                            Text(
                                text = "Konsol Log Sistem (Riset Terakhir)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(SleekTerminalChipBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${scrapingLogs.size} logs",
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = SleekTerminalChipText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        Icon(
                            imageVector = if (isLogsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isLogsExpanded) "Collapse" else "Expand",
                            tint = SleekTerminalAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    AnimatedVisibility(visible = isLogsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.3f))
                                    .padding(8.dp)
                            ) {
                                val scrollState = rememberScrollState()
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    scrapingLogs.forEach { log ->
                                        val textColor = when {
                                            log.contains("[SUCCESS]", ignoreCase = true) -> SleekTerminalSuccess
                                            log.contains("[ERROR]", ignoreCase = true) -> Color.Red
                                            log.contains("[TOKOPEDIA]", ignoreCase = true) -> Color(0xFF00E676)
                                            log.contains("[SHOPEE]", ignoreCase = true) -> Color(0xFFFF5722)
                                            log.contains("[TIKTOK SHOP]", ignoreCase = true) -> Color(0xFF00E5FF)
                                            else -> SleekMutedLight
                                        }
                                        
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "❯",
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = SleekTerminalAccent
                                            )
                                            Text(
                                                text = log,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.sp,
                                                color = textColor,
                                                lineHeight = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // History dialog helper
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = null, tint = SleekPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Riwayat Riset", color = SleekText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                if (searchHistory.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        searchHistory.forEach { history ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selectedHistoryId == history.id) SleekSecondaryContainer else Color.Transparent)
                                    .clickable {
                                        viewModel.selectHistory(history.id)
                                        showHistoryDialog = false
                                    }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        history.keyword,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedHistoryId == history.id) SleekPrimary else SleekText,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        formatDate(history.timestamp),
                                        color = SleekMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteHistoryItem(history.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus",
                                        tint = Color.Red.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Belum ada riwayat pencarian.", color = SleekMuted, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Tutup", color = SleekPrimary)
                }
            },
            containerColor = SleekBg,
            textContentColor = SleekText
        )
    }
}

@Composable
fun ProductRowItem(product: ProductResult, context: android.content.Context) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Title
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        color = SleekText,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Seller
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = SleekMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = product.shopName,
                            color = SleekMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                // Link out button
                IconButton(
                    onClick = { launchBrowser(context, product.productUrl) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SleekInputBg)
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = "Buka Link",
                        tint = SleekPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pricing & Ratings Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Price + Diskon Badge
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Rp ${formatPrice(product.finalPrice)}",
                            fontWeight = FontWeight.Bold,
                            color = getPlatformColor("Tokopedia"),
                            fontSize = 15.sp
                        )
                        
                        if (product.discountPercent > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Red.copy(alpha = 0.15f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "-${product.discountPercent}%",
                                    color = Color.Red,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (product.originalPrice > product.finalPrice) {
                        Text(
                            text = "Rp ${formatPrice(product.originalPrice)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = SleekMutedLight,
                            fontSize = 11.sp
                        )
                    }
                }

                // Stats: Sold and rating
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Rating
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = Color(0xFFFF9E0B),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${product.rating}",
                            fontWeight = FontWeight.Bold,
                            color = SleekText,
                            fontSize = 12.sp
                        )
                    }

                    // Divider dot
                    Box(modifier = Modifier.size(3.dp).clip(RoundedCornerShape(1.5.dp)).background(SleekMutedLight))

                    // Vol Terjual
                    Text(
                        text = "${formatVolume(product.soldCount)} Terjual",
                        color = SleekMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PythonBlueprintTabContent(
    clipboardManager: androidx.compose.ui.platform.ClipboardManager,
    context: android.content.Context
) {
    var selectedFileTab by remember { mutableIntStateOf(0) } // 0: Guide, 1: reqs, 2: scraper, 3: parser, 4: cli, 5: main
    val fileNames = listOf("Petunjuk", "requirements.txt", "scraper.py", "parser.py", "cli.py", "main.py")

    val fileContent = when (selectedFileTab) {
        0 -> PythonBlueprintData.ARCHITECTURE_GUIDE
        1 -> PythonBlueprintData.CODE_REQUIREMENTS
        2 -> PythonBlueprintData.CODE_SCRAPER
        3 -> PythonBlueprintData.CODE_PARSER
        4 -> PythonBlueprintData.CODE_CLI
        else -> PythonBlueprintData.CODE_MAIN
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Description Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SleekSecondaryContainer.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, SleekSecondaryContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "💻 Developer Blueprint Hub (Python)",
                    fontWeight = FontWeight.Bold,
                    color = SleekPrimary,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Salin kode modular Python berikut untuk dijalankan langsung di server, VPS, atau komputer lokal Anda secara 100% gratis.",
                    color = SleekMuted,
                    fontSize = 12.sp
                )
            }
        }

        // Horizontal tabs for modular files
        ScrollableTabRow(
            selectedTabIndex = selectedFileTab,
            containerColor = SleekInputBg,
            contentColor = SleekText,
            edgePadding = 0.dp,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedFileTab]),
                    color = SleekPrimary
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
        ) {
            fileNames.forEachIndexed { index, name ->
                Tab(
                    selected = selectedFileTab == index,
                    onClick = { selectedFileTab = index },
                    text = {
                        Text(
                            text = name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedFileTab == index) SleekPrimary else SleekMuted
                        )
                    }
                )
            }
        }

        // Copy button & Terminal code container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SleekTerminalBg)
        ) {
            // Scrollable text
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = fileContent,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (selectedFileTab == 0) Color.White else SleekTerminalSuccess,
                    lineHeight = 16.sp
                )
            }

            // Copy overlay action float
            Button(
                onClick = {
                    clipboardManager.setText(AnnotatedString(fileContent))
                    Toast.makeText(context, "Kode berhasil disalin!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .testTag("copy_code_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SleekTerminalChipBg),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(12.dp), tint = SleekTerminalAccent)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Salin", fontSize = 11.sp, color = SleekTerminalAccent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Global helpers
fun formatPrice(price: Double): String {
    val formatter = NumberFormat.getInstance(Locale("in", "ID"))
    return formatter.format(price)
}

fun formatVolume(count: Int): String {
    return if (count >= 1000) {
        val thousands = count / 1000.0
        val formatted = String.format("%.1f", thousands).replace(".", ",")
        "${formatted}rb"
    } else {
        count.toString()
    }
}

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    return sdf.format(Date(timestamp))
}

fun getPlatformColor(platform: String): Color {
    return when (platform) {
        "Tokopedia" -> Color(0xFF10B981) // Emerald Green
        "Shopee" -> Color(0xFFF59E0B)    // Shopee Orange/Amber
        "TikTok Shop" -> Color(0xFF8B5CF6) // Royal Purple
        else -> SleekPrimary
    }
}

fun launchBrowser(context: android.content.Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Tidak dapat membuka link browser.", Toast.LENGTH_SHORT).show()
    }
}

fun shareToWhatsApp(context: android.content.Context, keyword: String, results: List<ProductResult>) {
    try {
        val legitimate = results.filter { !it.isBaitFiltered }
        val baitCount = results.count { it.isBaitFiltered }

        val textBuilder = StringBuilder().apply {
            append("📈 *HASIL RISET PASAR: ${keyword.uppercase()}*\n")
            append("📅 Tanggal: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}\n\n")
            
            append("🛡️ *Jebakan Harga Palsu Terfilter:* $baitCount item\n")
            append("━━━━━━━━━━━━━━━━━━━\n\n")

            val platforms = listOf("Tokopedia", "Shopee", "TikTok Shop")
            platforms.forEach { platform ->
                val platformProducts = legitimate.filter { it.platform == platform }
                if (platformProducts.isNotEmpty()) {
                    append("🛍️ *${platform.uppercase()}*\n")
                    
                    // Legitimate Murah (Cheapest)
                    val cheapest = platformProducts.minByOrNull { it.finalPrice }
                    if (cheapest != null) {
                        append("🔹 *Termurah:* ${cheapest.name}\n")
                        append("   💵 Harga: Rp ${String.format("%,.0f", cheapest.finalPrice).replace(",", ".")}\n")
                        append("   🏪 Toko: ${cheapest.shopName} (${cheapest.rating}⭐ | Terjual: ${cheapest.soldCount})\n")
                        append("   🔗 Link: ${cheapest.productUrl}\n")
                    }

                    // Legitimate Terlaris (Best Seller)
                    val bestSeller = platformProducts.maxByOrNull { it.soldCount }
                    if (bestSeller != null && bestSeller != cheapest) {
                        append("🔸 *Terlaris:* ${bestSeller.name}\n")
                        append("   💵 Harga: Rp ${String.format("%,.0f", bestSeller.finalPrice).replace(",", ".")}\n")
                        append("   🏪 Toko: ${bestSeller.shopName} (${bestSeller.rating}⭐ | Terjual: ${bestSeller.soldCount})\n")
                        append("   🔗 Link: ${bestSeller.productUrl}\n")
                    }
                    append("\n")
                }
            }

            append("━━━━━━━━━━━━━━━━━━━\n")
            // Summary comparison
            if (legitimate.isNotEmpty()) {
                val overallCheapest = legitimate.minByOrNull { it.finalPrice }
                val overallBestSeller = legitimate.maxByOrNull { it.soldCount }
                
                append("💡 *RANGKUMAN REKOMENDASI:*\n")
                if (overallCheapest != null) {
                    append("✅ *Rekomendasi Termurah:* Rp ${String.format("%,.0f", overallCheapest.finalPrice).replace(",", ".")} di *${overallCheapest.platform}*\n")
                    append("   👉 ${overallCheapest.name}\n")
                    append("   🔗 ${overallCheapest.productUrl}\n\n")
                }
                if (overallBestSeller != null && overallBestSeller != overallCheapest) {
                    append("🔥 *Rekomendasi Terlaris:* ${overallBestSeller.name} (${overallBestSeller.soldCount} Terjual) di *${overallBestSeller.platform}*\n")
                    append("   🔗 ${overallBestSeller.productUrl}\n")
                }
            }
            append("\n_Dikirim dari Aplikasi Marketplace Tracker_")
        }

        val encodedText = java.net.URLEncoder.encode(textBuilder.toString(), "UTF-8")
        val waUrl = "https://wa.me/?text=$encodedText"
        
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback to standard share sheet if direct URL intent fails
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, textBuilder.toString())
            }
            context.startActivity(Intent.createChooser(fallbackIntent, "Bagikan Laporan Riset"))
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal membagikan laporan: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun PriceDistributionChart(results: List<ProductResult>) {
    val tokpedPrices = results.filter { it.platform == "Tokopedia" && !it.isBaitFiltered }.map { it.finalPrice }
    val shopeePrices = results.filter { it.platform == "Shopee" && !it.isBaitFiltered }.map { it.finalPrice }
    val tiktokPrices = results.filter { it.platform == "TikTok Shop" && !it.isBaitFiltered }.map { it.finalPrice }

    val allPrices = results.filter { !it.isBaitFiltered }.map { it.finalPrice }
    if (allPrices.isEmpty()) return

    val minGlobal = allPrices.minOrNull() ?: 0.0
    val maxGlobal = allPrices.maxOrNull() ?: 0.0
    val rangeGlobal = maxGlobal - minGlobal

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.InsertChart,
                    contentDescription = "Price Distribution Analysis",
                    tint = SleekPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Distribusi & Sebaran Harga Pasar (Recharts Style)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SleekText
                )
            }

            Text(
                text = "Perbandingan jangkauan harga min, rata-rata, dan maks di 3 platform utama untuk kata kunci ini.",
                fontSize = 11.sp,
                color = SleekMuted
            )

            Spacer(modifier = Modifier.height(4.dp))

            listOf(
                "Tokopedia" to tokpedPrices,
                "Shopee" to shopeePrices,
                "TikTok Shop" to tiktokPrices
            ).forEach { (platform, prices) ->
                if (prices.isNotEmpty()) {
                    val minPrice = prices.minOrNull() ?: 0.0
                    val maxPrice = prices.maxOrNull() ?: 0.0
                    val avgPrice = prices.average()
                    val platformColor = getPlatformColor(platform)

                    val startPct = if (rangeGlobal > 0) ((minPrice - minGlobal) / rangeGlobal).toFloat() else 0f
                    val endPct = if (rangeGlobal > 0) ((maxPrice - minGlobal) / rangeGlobal).toFloat() else 1f
                    val avgPct = if (rangeGlobal > 0) ((avgPrice - minGlobal) / rangeGlobal).toFloat() else 0.5f

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = platform,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = platformColor
                            )
                            Text(
                                text = "Rata-rata: Rp ${formatPrice(avgPrice)}",
                                fontSize = 10.sp,
                                color = SleekMuted,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(SleekInputBg)
                            )

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val widthPx = maxWidth
                                val startOffset = widthPx * startPct
                                val endOffset = widthPx * endPct
                                val avgOffset = widthPx * avgPct

                                Box(
                                    modifier = Modifier
                                        .absoluteOffset(x = startOffset)
                                        .width(if (endOffset - startOffset > 2.dp) endOffset - startOffset else 2.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(platformColor.copy(alpha = 0.5f))
                                )

                                Box(
                                    modifier = Modifier
                                        .absoluteOffset(x = if (avgOffset > 5.dp) avgOffset - 5.dp else 0.dp)
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(platformColor)
                                        .border(BorderStroke(1.5.dp, Color.White), RoundedCornerShape(5.dp))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Min: Rp ${formatPrice(minPrice)}",
                                fontSize = 9.sp,
                                color = SleekMuted
                            )
                            Text(
                                text = "Maks: Rp ${formatPrice(maxPrice)}",
                                fontSize = 9.sp,
                                color = SleekMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
fun FilterChipToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (checked) SleekPrimary.copy(alpha = 0.15f) else Color.White)
            .border(
                BorderStroke(
                    1.dp,
                    if (checked) SleekPrimary else SleekBorder.copy(alpha = 0.2f)
                ),
                RoundedCornerShape(20.dp)
            )
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (checked) SleekPrimary else SleekMutedLight)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = if (checked) SleekPrimary else SleekText,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun InteractivePriceDistributionChart(
    currentResults: List<ProductResult>
) {
    val validProducts = remember(currentResults) {
        currentResults
            .filter { !it.isBaitFiltered }
            .sortedBy { it.finalPrice }
            .take(5)
    }

    if (validProducts.isEmpty()) return

    val maxPrice = validProducts.maxOfOrNull { it.finalPrice } ?: 1.0
    val minPrice = validProducts.minOfOrNull { it.finalPrice } ?: 0.0

    // Interactive click state
    var selectedIndex by remember { mutableIntStateOf(-1) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("price_distribution_chart_card"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SleekBorder.copy(alpha = 0.1f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.InsertChart,
                    contentDescription = "Price Chart",
                    tint = SleekPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Price Distribution (Top 5 Termurah)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SleekText
                    )
                    Text(
                        text = "Grafik distribusi harga valid lintas platform (Klik batang untuk detail)",
                        fontSize = 10.sp,
                        color = SleekMuted
                    )
                }
            }

            // Interactive Bar Graph Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(vertical = 12.dp)
            ) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(validProducts) {
                            detectTapGestures { offset ->
                                val width = size.width
                                val height = size.height
                                val barSpacing = 16.dp.toPx()
                                val totalSpacing = barSpacing * (validProducts.size + 1)
                                val availableWidth = width - totalSpacing
                                val barWidth = availableWidth / validProducts.size

                                var currentX = barSpacing
                                for (index in validProducts.indices) {
                                    val barLeft = currentX
                                    val barRight = currentX + barWidth
                                    if (offset.x in barLeft..barRight) {
                                        selectedIndex = if (selectedIndex == index) -1 else index
                                        break
                                    }
                                    currentX += barWidth + barSpacing
                                }
                            }
                        }
                ) {
                    val width = size.width
                    val height = size.height

                    // Gridlines
                    val gridLinesCount = 4
                    val stepHeight = height / (gridLinesCount + 1)
                    for (i in 1..gridLinesCount) {
                        val y = i * stepHeight
                        drawLine(
                            color = SleekBorder.copy(alpha = 0.05f),
                            start = androidx.compose.ui.geometry.Offset(0f, y),
                            end = androidx.compose.ui.geometry.Offset(width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Bar configurations
                    val barSpacing = 16.dp.toPx()
                    val totalSpacing = barSpacing * (validProducts.size + 1)
                    val availableWidth = width - totalSpacing
                    val barWidth = availableWidth / validProducts.size

                    var currentX = barSpacing
                    validProducts.forEachIndexed { index, product ->
                        val platformColor = getPlatformColor(product.platform)
                        
                        // Scale height: make sure even the cheapest product has some visible height (e.g., at least 20%)
                        val minHeightRatio = 0.2f
                        val range = maxPrice - minPrice
                        val ratio = if (range == 0.0) 1.0 else (product.finalPrice - minPrice) / range
                        val heightRatio = minHeightRatio + (1f - minHeightRatio) * ratio.toFloat()
                        
                        val barHeight = (height * 0.8f) * heightRatio
                        val top = height - barHeight - 20.dp.toPx()
                        val bottom = height - 20.dp.toPx()

                        // Draw bar with subtle rounded corners
                        val isSelected = selectedIndex == index
                        val colorAlpha = if (isSelected) 1.0f else if (selectedIndex == -1) 0.85f else 0.4f
                        
                        drawRoundRect(
                            color = platformColor,
                            topLeft = androidx.compose.ui.geometry.Offset(currentX, top),
                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            alpha = colorAlpha
                        )

                        currentX += barWidth + barSpacing
                    }
                }

                // Plain Labels Overlay below the canvas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    validProducts.forEachIndexed { index, product ->
                        val isSelected = selectedIndex == index
                        Text(
                            text = product.platform.take(4),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) SleekPrimary else SleekMuted,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            // Legend Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem("Tokopedia", getPlatformColor("Tokopedia"))
                Spacer(modifier = Modifier.width(16.dp))
                LegendItem("Shopee", getPlatformColor("Shopee"))
                Spacer(modifier = Modifier.width(16.dp))
                LegendItem("TikTok", getPlatformColor("TikTok Shop"))
            }

            // Tooltip Info (Displayed when a bar is tapped)
            AnimatedVisibility(
                visible = selectedIndex >= 0 && selectedIndex < validProducts.size,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                if (selectedIndex >= 0 && selectedIndex < validProducts.size) {
                    val p = validProducts[selectedIndex]
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SleekInputBg),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(getPlatformColor(p.platform).copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = p.platform,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = getPlatformColor(p.platform)
                                    )
                                }
                                Text(
                                    text = "Rp ${formatPrice(p.finalPrice)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = SleekPrimary
                                )
                            }
                            Text(
                                text = p.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SleekText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Toko: ${p.shopName}",
                                    fontSize = 10.sp,
                                    color = SleekMuted
                                )
                                Text(
                                    text = "⭐ ${p.rating} • ${p.soldCount} terjual",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegendItem(platform: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(text = platform, fontSize = 10.sp, color = SleekMuted, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun BatchManagerComponent(
    isScraping: Boolean,
    scrapingProgress: Float,
    scrapingLogs: List<String>,
    currentKeywordBeingScraped: String,
    currentBatchIndex: Int,
    totalBatchCount: Int,
    etaSec: Int
) {
    if (!isScraping) return

    // Calculate Overall progress
    val overallProgress = remember(currentBatchIndex, totalBatchCount, scrapingProgress) {
        if (totalBatchCount > 0) {
            ((currentBatchIndex - 1) + scrapingProgress) / totalBatchCount.toFloat()
        } else {
            0f
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_manager_card"),
        colors = CardDefaults.cardColors(containerColor = SleekTerminalBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SleekTerminalAccent.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SleekTerminalSuccess)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unified Batch Manager",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SleekTerminalChipBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "LIVE QUEUE ENGINE",
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        color = SleekTerminalChipText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Overall Progress (Entire Queue of Products)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Antrean Total: $currentBatchIndex / $totalBatchCount produk selesai",
                        fontSize = 11.sp,
                        color = SleekTerminalChipText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${(overallProgress * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = SleekTerminalAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                LinearProgressIndicator(
                    progress = { overallProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = SleekTerminalSuccess,
                    trackColor = Color.White.copy(alpha = 0.1f)
                )
            }

            // Current Keyword and local progress
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Memproses: \"$currentKeywordBeingScraped\"",
                        fontSize = 11.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ETA: ${etaSec}s",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = SleekTerminalAccent
                    )
                }
                
                LinearProgressIndicator(
                    progress = { scrapingProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = SleekTerminalAccent,
                    trackColor = Color.White.copy(alpha = 0.05f)
                )
            }

            // Rich Terminal Stream Output
            Text(
                text = "STREAM STATUS LOOKUP (RICH CONSOLE):",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = SleekTerminalAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.3f))
                    .padding(8.dp)
            ) {
                val scrollState = rememberScrollState()
                LaunchedEffect(scrapingLogs.size) {
                    scrollState.animateScrollTo(scrollState.maxValue)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    scrapingLogs.forEach { log ->
                        val textColor = when {
                            log.contains("[SUCCESS]", ignoreCase = true) -> SleekTerminalSuccess
                            log.contains("[ERROR]", ignoreCase = true) -> Color.Red
                            log.contains("[TOKOPEDIA]", ignoreCase = true) -> Color(0xFF00E676)
                            log.contains("[SHOPEE]", ignoreCase = true) -> Color(0xFFFF5722)
                            log.contains("[TIKTOK SHOP]", ignoreCase = true) -> Color(0xFF00E5FF)
                            else -> SleekMutedLight
                        }
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "❯",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = SleekTerminalAccent
                            )
                            Text(
                                text = log,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = textColor,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = SleekText,
            fontWeight = FontWeight.Medium
        )
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = CheckboxDefaults.colors(
                checkedColor = SleekPrimary,
                uncheckedColor = SleekMuted
            )
        )
    }
}

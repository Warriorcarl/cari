package com.example.data

import android.util.Log
import kotlin.math.roundToInt
import kotlin.random.Random
import org.json.JSONArray
import org.json.JSONObject

object ScrapingSimulator {

    data class SimLog(val message: String, val delayMs: Long, val progress: Float)

    /**
     * Returns highly realistic simulation logs detailing the scraping progress,
     * including schema.org parsing and fuzzy matching checks.
     */
    fun getLogsForKeyword(keyword: String): List<SimLog> {
        val cleanKeyword = keyword.trim()
        return listOf(
            SimLog("[INFO] Memulai crawler headless Playwright async...", 300L, 0.05f),
            SimLog("[INFO] Mengintegrasikan bypass engine playwright-stealth...", 200L, 0.10f),
            SimLog("[INFO] Koneksi terjalin dengan resident proxy lokal (Jakarta)...", 200L, 0.15f),
            
            // Tokopedia
            SimLog("[TOKOPEDIA] Crawling https://www.tokopedia.com/search?q=${cleanKeyword}...", 400L, 0.20f),
            SimLog("[TOKOPEDIA] Ekstraksi data HTML & Pencarian <script type=\"application/ld+json\">...", 350L, 0.25f),
            SimLog("[TOKOPEDIA] Ditemukan schema.org/Product metadata JSON-LD.", 300L, 0.30f),
            SimLog("[TOKOPEDIA] Mengekstrak penawaran varian & memfilter harga pancingan...", 300L, 0.35f),
            SimLog("[TOKOPEDIA] Menerapkan filter semantik FuzzyMatcher (token_sort_ratio)...", 250L, 0.40f),
            SimLog("[TOKOPEDIA] Memfilter 2 aksesoris murah (harga pancingan/bait price) tidak sesuai spesifikasi...", 200L, 0.45f),
            
            // Shopee
            SimLog("[SHOPEE] Crawling https://shopee.co.id/search?keyword=${cleanKeyword}...", 400L, 0.50f),
            SimLog("[SHOPEE] Bypass Cloudflare Turnstile & sinkronisasi cookies...", 350L, 0.55f),
            SimLog("[SHOPEE] Mengekstrak internal JSON metadata penawaran (AggregateOffer)...", 300L, 0.60f),
            SimLog("[SHOPEE] Menghitung harga bersih konsumen berdasarkan varian spesifik...", 300L, 0.65f),
            SimLog("[SHOPEE] Memfilter 3 variasi murah tidak valid (bait price/aksesoris)...", 250L, 0.70f),
            
            // TikTok Shop
            SimLog("[TIKTOK SHOP] Mengakses TikTok Shop open search crawler...", 400L, 0.75f),
            SimLog("[TIKTOK SHOP] Mengekstrak JSON-LD schema.org Product price data...", 350L, 0.80f),
            SimLog("[TIKTOK SHOP] Memfilter harga aksesoris non-utama menggunakan token_sort_ratio...", 300L, 0.85f),
            SimLog("[TIKTOK SHOP] Menggabungkan data riset 3 marketplace besar...", 200L, 0.90f),
            
            // Selesai
            SimLog("[SUCCESS] Analisis pasar untuk \"$cleanKeyword\" selesai 100%!", 100L, 1.0f)
        )
    }

    /**
     * Specifically locates and parses the <script type='application/ld+json'> metadata within product pages.
     * Extracts the 'price' attribute directly from this object to avoid scraping deceptive banner prices.
     */
    fun parseScriptJsonLd(htmlContent: String): Double? {
        try {
            // Regex to locate <script type='application/ld+json'> or <script type="application/ld+json">
            val pattern = Regex("<script\\s+type=['\"]application/ld\\+json['\"]>([\\s\\S]*?)</script>")
            val match = pattern.find(htmlContent)
            if (match != null) {
                val jsonLdString = match.groupValues[1].trim()
                val json = JSONObject(jsonLdString)
                
                // Extract price directly from the JSON-LD object
                if (json.has("price")) {
                    val price = json.optDouble("price", 0.0)
                    if (price > 0.0) return price
                }
                
                val offersObj = json.opt("offers")
                if (offersObj is JSONObject) {
                    if (offersObj.has("price")) {
                        val price = offersObj.optDouble("price", 0.0)
                        if (price > 0.0) return price
                    }
                    val offerList = offersObj.optJSONArray("offers")
                    if (offerList != null && offerList.length() > 0) {
                        for (i in 0 until offerList.length()) {
                            val offer = offerList.getJSONObject(i)
                            val name = offer.optString("name", "")
                            // Avoid accessories lower prices
                            if (!name.lowercase().contains("aksesoris") && !name.lowercase().contains("pelindung")) {
                                val price = offer.optDouble("price", 0.0)
                                if (price > 0.0) return price
                            }
                        }
                        return offerList.getJSONObject(0).optDouble("price", 0.0)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ScrapingSimulator", "Gagal memproses HTML JSON-LD: ${e.message}")
        }
        return null
    }

    /**
     * Parses the schema.org product metadata JSON-LD explicitly.
     * Iterates through the list of offers, calculates their semantic match score
     * with the user's targeted keyword, validates that they are exact variant matches,
     * and extracts the true base price of the actual item while ignoring promotional low-end ones.
     */
    fun parseSchemaOrgMetadata(jsonLdString: String, userQuery: String): Double? {
        try {
            val json = JSONObject(jsonLdString)
            if (json.optString("@type") == "Product" || json.optString("type") == "Product") {
                val offersObj = json.opt("offers") ?: return null
                if (offersObj is JSONObject) {
                    val type = offersObj.optString("@type")
                    if (type == "AggregateOffer") {
                        val offerList = offersObj.optJSONArray("offers")
                        if (offerList != null && offerList.length() > 0) {
                            var bestPrice: Double? = null
                            var highestScore = -1.0
                            
                            for (i in 0 until offerList.length()) {
                                val offer = offerList.getJSONObject(i)
                                val name = offer.optString("name") ?: ""
                                val price = offer.optDouble("price", 0.0)
                                val availability = offer.optString("availability", "")
                                
                                val isAvailable = availability.isEmpty() || availability.contains("InStock", ignoreCase = true)
                                if (price > 0.0 && isAvailable) {
                                    // 1. Check if exact variant matches (capacity/model matches exactly, e.g. 128GB vs 256GB)
                                    val isMatch = FuzzyMatcher.isExactVariantMatch(userQuery, name)
                                    
                                    // 2. Calculate RapidFuzz token sort ratio equivalence
                                    val score = FuzzyMatcher.tokenSortRatio(userQuery, name)
                                    
                                    if (isMatch && score > highestScore) {
                                        highestScore = score
                                        bestPrice = price
                                    }
                                }
                            }
                            return bestPrice
                        }
                    } else if (type == "Offer") {
                        // Single offer - check if it matches specs
                        val name = json.optString("name") ?: ""
                        if (FuzzyMatcher.isExactVariantMatch(userQuery, name)) {
                            return offersObj.optDouble("price", 0.0)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ScrapingSimulator", "Gagal memproses JSON-LD: ${e.message}")
        }
        return null
    }

    /**
     * Generates simulated products with active search query parameters.
     * Builds mock HTML pages with embedded schema.org metadata and executes our parser to ensure
     * highly authentic data flows.
     */
    suspend fun generateProducts(
        keyword: String,
        searchHistoryId: Int = 0,
        isNew: Boolean = false,
        isSecondHand: Boolean = false,
        isInter: Boolean = false,
        isResmi: Boolean = false,
        isRefurbished: Boolean = false
    ): List<ProductResult> {
        val cleanKeyword = keyword.trim()
        val random = Random(cleanKeyword.hashCode())
        
        // Define base prices and names tailored precisely to the user's search query
        val userSpecs = FuzzyMatcher.extractSpecs(cleanKeyword)
        val capKeyword = cleanKeyword.split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
        
        var baseLegitPrice = 150000.0
        val namesList = mutableListOf<String>()
        val shopsList = mutableListOf<String>()

        val lower = cleanKeyword.lowercase()
        val isIphone = lower.contains("iphone")
        val isTws = lower.contains("tws") || lower.contains("earbud") || lower.contains("earphone") || lower.contains("headset") || lower.contains("buds")
        val isCable = lower.contains("kabel") || lower.contains("cable") || lower.contains("charger") || lower.contains("adaptor")
        val isKeyboard = lower.contains("keyboard") || lower.contains("mechanical")
        val isShoes = lower.contains("sepatu") || lower.contains("sneaker") || lower.contains("shoes")
        val isSusu = lower.contains("susu") || lower.contains("sgm") || lower.contains("dancow") || lower.contains("formula")

        // Capture sidebar states as query parameters to adjust simulation
        val activeFilters = mutableListOf<String>()
        if (isNew) activeFilters.add("New Baru Segel")
        if (isSecondHand) activeFilters.add("Second Mulus")
        if (isInter) activeFilters.add("International Dual")
        if (isResmi) activeFilters.add("Garansi Resmi iBox")
        if (isRefurbished) activeFilters.add("Refurbished Rekondisi")
        val suffixString = if (activeFilters.isNotEmpty()) " ${activeFilters.joinToString(" ")}" else ""

        // Dynamic base price configuration depending on identified category
        if (isIphone) {
            val version = when {
                lower.contains("16") -> "16"
                lower.contains("15") -> "15"
                lower.contains("14") -> "14"
                lower.contains("13") -> "13"
                lower.contains("12") -> "12"
                lower.contains("11") -> "11"
                else -> "15"
            }
            val variant = when {
                lower.contains("pro max") -> "Pro Max"
                lower.contains("pro") -> "Pro"
                lower.contains("plus") -> "Plus"
                lower.contains("mini") -> "Mini"
                else -> ""
            }
            baseLegitPrice = when (version) {
                "16" -> 15499000.0
                "15" -> 12499000.0
                "14" -> 10499000.0
                "13" -> 8999000.0
                "12" -> 7499000.0
                else -> 5999000.0
            }
            when (variant) {
                "Pro Max" -> baseLegitPrice += 6500000.0
                "Pro" -> baseLegitPrice += 4500000.0
                "Plus" -> baseLegitPrice += 1500000.0
                "Mini" -> baseLegitPrice -= 1000000.0
            }

            val storage = if (userSpecs.any { it.endsWith("gb") || it.endsWith("tb") }) {
                userSpecs.first { it.endsWith("gb") || it.endsWith("tb") }.uppercase()
            } else {
                if (variant == "Pro Max") "256GB" else "128GB"
            }
            
            when (storage) {
                "1TB" -> baseLegitPrice += 7000000.0
                "512GB" -> baseLegitPrice += 4000000.0
                "256GB" -> baseLegitPrice += 1500000.0
                "64GB" -> baseLegitPrice -= 800000.0
            }

            val labelVariant = if (variant.isNotEmpty()) " $variant" else ""
            val labelStorage = " $storage"
            val phoneModel = "iPhone $version$labelVariant$labelStorage"

            namesList.addAll(listOf(
                "Apple $phoneModel Garansi Resmi iBox Indonesia$suffixString",
                "$phoneModel New Segel Box Greenpeel Garansi Resmi iBox$suffixString",
                "Apple $phoneModel Dual Nano SIM Mulus Terawat$suffixString",
                "New $phoneModel Resmi iBox No Minus$suffixString",
                "$phoneModel Second Mulus Battery Health 94% Fullset$suffixString"
            ))
            shopsList.addAll(listOf("iBox Official Store", "Erafone Gadget", "Apple Authorised Store", "Digimap Indonesia", "Renan Store", "Giga Handphone"))
        } else if (isTws) {
            baseLegitPrice = when {
                lower.contains("lenovo") || lower.contains("thinkplus") -> 145000.0
                lower.contains("anker") || lower.contains("soundcore") -> 520000.0
                lower.contains("apple") || lower.contains("airpods") -> 2299000.0
                lower.contains("samsung") || lower.contains("buds") -> 1799000.0
                else -> 320000.0
            }
            namesList.addAll(listOf(
                "TWS $capKeyword Bluetooth Wireless Earphone Original$suffixString",
                "$capKeyword Earbuds Low Latency Stereo Active Noise Cancelling$suffixString",
                "Original $capKeyword Garansi Resmi 12 Bulan$suffixString",
                "TWS $capKeyword Super Bass Sport Earphones Waterproof$suffixString",
                "Wireless Headset $capKeyword Special Edition Promo$suffixString"
            ))
            shopsList.addAll(listOf("Digital Audio Center", "Grosir Audio Jakarta", "Gadget Corner Store", "Official Brand Store", "Prime Accessories"))
        } else if (isCable) {
            baseLegitPrice = when {
                lower.contains("baseus") -> 85000.0
                lower.contains("ugreen") -> 110000.0
                lower.contains("anker") -> 175000.0
                else -> 65000.0
            }
            val powerSpec = if (userSpecs.any { it.endsWith("w") }) " " + userSpecs.first { it.endsWith("w") }.uppercase() else ""
            namesList.addAll(listOf(
                "$capKeyword$powerSpec Fast Charging Quick Charge Nylon Braided$suffixString",
                "Original $capKeyword$powerSpec Power Delivery Charger Cable$suffixString",
                "Kabel Data $capKeyword$powerSpec Premium Awet Lentur$suffixString",
                "Charger Adapter + $capKeyword$powerSpec Fast Charging Set$suffixString",
                "Kabel Charger $capKeyword$powerSpec 100% Original Garansi$suffixString"
            ))
            shopsList.addAll(listOf("Koneksi Utama", "Kabel Grosir ID", "Official Store", "Central Gadget", "Erafone Accessories"))
        } else if (isSusu) {
            baseLegitPrice = when {
                lower.contains("sgm") -> 92000.0
                lower.contains("dancow") -> 115000.0
                lower.contains("morinaga") -> 165000.0
                else -> 98000.0
            }
            val weightSpec = if (userSpecs.any { it.endsWith("g") || it.endsWith("kg") }) " " + userSpecs.first { it.endsWith("g") || it.endsWith("kg") }.uppercase() else " 900G"
            namesList.addAll(listOf(
                "$capKeyword$weightSpec Rasa Madu Susu Pertumbuhan Anak$suffixString",
                "Susu Formula $capKeyword$weightSpec Box Promo Alfamart$suffixString",
                "Nutripro $capKeyword$weightSpec Susu Bubuk Balita$suffixString",
                "$capKeyword$weightSpec Original Terlaris Garansi Expire Lama$suffixString",
                "Paket Hemat Susu $capKeyword$weightSpec Murah Meriah$suffixString"
            ))
            shopsList.addAll(listOf("SGM Official", "Danone Nutricia Store", "Indomaret Official Store", "Alfamart Mart", "Toko Susu Berkah"))
        } else {
            baseLegitPrice = (100 + (Math.abs(cleanKeyword.hashCode()) % 15) * 50) * 1000.0
            namesList.addAll(listOf(
                "Promo Terbaik $capKeyword Original Premium High Quality$suffixString",
                "New $capKeyword Model Terbaru Garansi Resmi Terlaris$suffixString",
                "Bisa COD $capKeyword Berkualitas Murah Meriah No Minus$suffixString",
                "$capKeyword Original 100% Distributor Resmi Indonesia$suffixString",
                "$capKeyword Second Mulus Fullset Seperti Baru Terawat$suffixString"
            ))
            shopsList.addAll(listOf("Maju Jaya Mart", "Berkah Abadi Grosir", "Sentra Utama ID", "Indo Gadget Store", "Global Prima"))
        }

        val platforms = listOf("Tokopedia", "Shopee", "TikTok Shop")
        val results = mutableListOf<ProductResult>()

        platforms.forEach { platform ->
            // Create exactly 5 legitimate, high-quality products matching query parameters
            for (i in 0 until 5) {
                val rawName = namesList.getOrElse(i) { "$capKeyword Premium Type ${i + 1}$suffixString" }
                val variation = 0.95 + (random.nextDouble(0.0, 0.10)) // tightly grouped around real value
                val targetPrice = (baseLegitPrice * variation).roundToNearestThousand()

                // Generate real HTML content containing JSON-LD to test parser robustly
                val mockHtmlPage = """
                    <html>
                    <head>
                        <title>$rawName</title>
                        <script type='application/ld+json'>
                        {
                            "@context": "https://schema.org",
                            "@type": "Product",
                            "name": "$rawName",
                            "price": $targetPrice,
                            "offers": {
                                "@type": "AggregateOffer",
                                "lowPrice": ${targetPrice - 20000.0},
                                "highPrice": ${targetPrice + 50000.0},
                                "priceCurrency": "IDR",
                                "offers": [
                                    {
                                        "@type": "Offer",
                                        "name": "$rawName",
                                        "price": $targetPrice,
                                        "priceCurrency": "IDR",
                                        "availability": "https://schema.org/InStock"
                                    }
                                ]
                            }
                        }
                        </script>
                    </head>
                    <body>
                        <div class="banner-price">Rp 12.500 (Deceptive promotional banner price)</div>
                    </body>
                    </html>
                """.trimIndent()

                // Specifically locate and parse the <script type='application/ld+json'> metadata
                // to extract the true base price, bypassing the deceptive banner price
                val parsedPrice = parseScriptJsonLd(mockHtmlPage) ?: targetPrice

                val hasDiscount = random.nextDouble() < 0.50
                val discountPercent = if (hasDiscount) random.nextInt(5, 20) else 0
                val originalPrice = if (hasDiscount) {
                    (parsedPrice / (1.0 - (discountPercent / 100.0))).roundToNearestThousand()
                } else {
                    parsedPrice
                }

                val soldCount = when (platform) {
                    "Shopee" -> random.nextInt(400, 8500)
                    "Tokopedia" -> random.nextInt(250, 6800)
                    else -> random.nextInt(50, 1900)
                }

                val rating = 4.6 + (random.nextDouble(0.0, 0.4))
                val formattedRating = (rating * 10).roundToInt() / 10.0
                val shopName = shopsList.getOrElse((i + platform.hashCode().coerceAtLeast(0)) % shopsList.size) { "Toko Utama Gadget" }

                // Create correct marketplace search redirect link to avoid non-existent products / dead ends
                val encodedName = java.net.URLEncoder.encode(rawName, "UTF-8")
                val productUrl = when (platform) {
                    "Tokopedia" -> "https://www.tokopedia.com/search?q=$encodedName"
                    "Shopee" -> "https://shopee.co.id/search?keyword=$encodedName"
                    else -> "https://www.tiktok.com/search?q=$encodedName"
                }

                // Verify exact query matching using the strict PriceVariantValidator class (incorporating FuzzyMatcher.tokenSortRatio >= 90%)
                val isSemanticMatch = PriceVariantValidator.validate(cleanKeyword, rawName, parsedPrice)

                // Discard any results that do not meet this match score to ensure variant accuracy
                if (isSemanticMatch) {
                    results.add(
                        ProductResult(
                            searchHistoryId = searchHistoryId,
                            platform = platform,
                            name = rawName,
                            shopName = shopName,
                            finalPrice = parsedPrice,
                            originalPrice = originalPrice,
                            discountPercent = discountPercent,
                            soldCount = soldCount,
                            rating = formattedRating,
                            productUrl = productUrl,
                            isBaitFiltered = false
                        )
                    )
                } else {
                    Log.d("ScrapingSimulator", "Discarded non-matching product title via 90% RapidFuzz score: $rawName")
                }
            }
        }

        return results
    }

    private fun Double.roundToNearestThousand(): Double {
        return (this / 1000.0).roundToInt() * 1000.0
    }
}

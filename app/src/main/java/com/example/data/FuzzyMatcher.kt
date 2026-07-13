package com.example.data

import android.util.Log

object FuzzyMatcher {

    /**
     * Calculates the Token Sort Ratio between two strings, mimicking Python's rapidfuzz.
     * Splits strings into words, sorts them alphabetically to ignore word order,
     * and calculates the normalized Levenshtein similarity.
     */
    fun tokenSortRatio(s1: String, s2: String): Double {
        val clean1 = s1.lowercase().replace("[^a-zA-Z0-9\\s]".toRegex(), " ")
        val clean2 = s2.lowercase().replace("[^a-zA-Z0-9\\s]".toRegex(), " ")

        val tokens1 = clean1.split(Regex("\\s+")).filter { it.isNotEmpty() }.sorted()
        val tokens2 = clean2.split(Regex("\\s+")).filter { it.isNotEmpty() }.sorted()

        val sorted1 = tokens1.joinToString(" ")
        val sorted2 = tokens2.joinToString(" ")

        return levenshteinRatio(sorted1, sorted2)
    }

    /**
     * Calculates the standard Levenshtein similarity ratio between 0.0 and 1.0.
     */
    fun levenshteinRatio(s1: String, s2: String): Double {
        if (s1 == s2) return 1.0
        if (s1.isEmpty() || s2.isEmpty()) return 0.0

        val m = s1.length
        val n = s2.length
        var dp = IntArray(n + 1) { it }
        var nextDp = IntArray(n + 1)

        for (i in 1..m) {
            nextDp[0] = i
            for (j in 1..n) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                nextDp[j] = minOf(
                    dp[j] + 1,        // deletion
                    nextDp[j - 1] + 1,    // insertion
                    dp[j - 1] + cost      // substitution
                )
            }
            dp = nextDp.clone()
        }

        val maxLen = maxOf(m, n)
        return (maxLen - dp[n]).toDouble() / maxLen
    }

    /**
     * Extracts specifications (capacity, model variants, power, weight) from text.
     */
    fun extractSpecs(text: String): Set<String> {
        val lower = text.lowercase()
        val specs = mutableSetOf<String>()

        // 1. Extract storage/capacity (e.g., 64gb, 128gb, 256gb, 512gb, 1tb)
        val storageRegex = Regex("\\b\\d+\\s*(gb|tb|mb)\\b")
        storageRegex.findAll(lower).forEach {
            specs.add(it.value.replace(" ", ""))
        }

        // 2. Extract power (e.g., 20w, 33w, 45w, 65w, 100w)
        val powerRegex = Regex("\\b\\d+\\s*(w|watt)\\b")
        powerRegex.findAll(lower).forEach {
            // Normalize "watt" to "w"
            val norm = it.value.replace(" ", "").replace("watt", "w")
            specs.add(norm)
        }

        // 3. Extract weights (e.g., 900g, 1000g, 1kg)
        val weightRegex = Regex("\\b\\d+\\s*(g|gr|gram|kg)\\b")
        weightRegex.findAll(lower).forEach {
            val norm = it.value.replace(" ", "").replace("gram", "g").replace("gr", "g")
            specs.add(norm)
        }

        // 4. Extract model variants (e.g., pro max, pro, plus, mini)
        if (lower.contains("pro max")) {
            specs.add("promax")
        } else if (lower.contains("pro")) {
            specs.add("pro")
        }
        if (lower.contains("plus")) specs.add("plus")
        if (lower.contains("mini")) specs.add("mini")

        return specs
    }

    /**
     * Validates that all specification attributes declared in the search query
     * are matched exactly in the product title, preventing bait matches (e.g. 256GB matching 128GB query).
     */
    fun isExactVariantMatch(query: String, title: String): Boolean {
        val querySpecs = extractSpecs(query)
        val titleSpecs = extractSpecs(title)

        // Validate Storage Capacity match
        val queryStorage = querySpecs.filter { it.endsWith("gb") || it.endsWith("tb") || it.endsWith("mb") }.toSet()
        if (queryStorage.isNotEmpty()) {
            val titleStorage = titleSpecs.filter { it.endsWith("gb") || it.endsWith("tb") || it.endsWith("mb") }.toSet()
            if (titleStorage.isNotEmpty() && titleStorage.intersect(queryStorage).isEmpty()) {
                Log.d("FuzzyMatcher", "Storage mismatch: Query storage $queryStorage, Title storage $titleStorage")
                return false
            }
            if (titleStorage.isEmpty()) {
                // If the user specified a storage variant, but the title has none, it's highly likely a mismatch or accessory
                Log.d("FuzzyMatcher", "Storage missing in title: Query storage $queryStorage")
                return false
            }
        }

        // Validate Power (W / Watt) match
        val queryPower = querySpecs.filter { it.endsWith("w") }.toSet()
        if (queryPower.isNotEmpty()) {
            val titlePower = titleSpecs.filter { it.endsWith("w") }.toSet()
            if (titlePower.isNotEmpty() && titlePower.intersect(queryPower).isEmpty()) {
                Log.d("FuzzyMatcher", "Power mismatch: Query power $queryPower, Title power $titlePower")
                return false
            }
            if (titlePower.isEmpty()) {
                Log.d("FuzzyMatcher", "Power missing in title: Query power $queryPower")
                return false
            }
        }

        // Validate Weight match
        val queryWeight = querySpecs.filter { it.endsWith("g") || it.endsWith("kg") }.toSet()
        if (queryWeight.isNotEmpty()) {
            val titleWeight = titleSpecs.filter { it.endsWith("g") || it.endsWith("kg") }.toSet()
            if (titleWeight.isNotEmpty() && titleWeight.intersect(queryWeight).isEmpty()) {
                Log.d("FuzzyMatcher", "Weight mismatch: Query weight $queryWeight, Title weight $titleWeight")
                return false
            }
            if (titleWeight.isEmpty()) {
                Log.d("FuzzyMatcher", "Weight missing in title: Query weight $queryWeight")
                return false
            }
        }

        // Validate Model Variants (Pro Max vs Pro vs Plus etc.)
        val queryVariants = querySpecs.filter { it in listOf("promax", "pro", "plus", "mini") }.toSet()
        if (queryVariants.isNotEmpty()) {
            val titleVariants = titleSpecs.filter { it in listOf("promax", "pro", "plus", "mini") }.toSet()
            
            // If title has model variants but doesn't intersect with query's
            if (titleVariants.isNotEmpty() && titleVariants.intersect(queryVariants).isEmpty()) {
                Log.d("FuzzyMatcher", "Variant mismatch: Query variants $queryVariants, Title variants $titleVariants")
                return false
            }

            // Special rules to prevent sub-variant bleed
            if ("promax" in queryVariants && "promax" !in titleVariants) {
                return false
            }
            if ("pro" in queryVariants && "promax" in titleVariants && "promax" !in queryVariants) {
                return false
            }
        }

        return true
    }
}

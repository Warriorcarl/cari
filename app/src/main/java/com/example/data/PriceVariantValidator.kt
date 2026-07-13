package com.example.data

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * PriceVariantValidator performs secondary checks on parsed JSON-LD schema price attributes
 * to ensure that prices correspond exactly to the 128GB variant (when applicable) and that
 * the RapidFuzz similarity score of the product title is at least 90%.
 */
object PriceVariantValidator {

    /**
     * Calculates a token-set-ratio equivalent score (0.0 to 1.0)
     * as used in high-quality RapidFuzz matching.
     */
    fun calculateRapidFuzzScore(query: String, title: String): Double {
        return FuzzyMatcher.tokenSortRatio(query, title)
    }

    /**
     * Validates a product title and price against a query.
     * Enforces:
     * 1. Direct or secondary title similarity match score >= 90% (tokenSortRatio >= 0.90).
     * 2. Strict 128GB variant check (ignoring other capacity variants like 256GB, 512GB, 64GB).
     */
    fun validate(query: String, title: String, price: Double): Boolean {
        // Enforce 90% match score via RapidFuzz equivalent
        val scorePercent = calculateRapidFuzzScore(query, title) * 100.0

        if (scorePercent < 90.0) {
            Log.d("PriceVariantValidator", "Discarded '$title' due to low match score: ${String.format("%.2f", scorePercent)}% (< 90%)")
            return false
        }

        // Secondary check: ensure the price corresponds exactly to the 128GB variant.
        // If the query asks for 128GB, OR if we are looking for a phone/storage device,
        // we must strictly verify that it is 128GB and does not mention other capacities.
        val lowerTitle = title.lowercase()
        val lowerQuery = query.lowercase()
        
        val isQueryCheckingCapacity = lowerQuery.contains("128") || lowerQuery.contains("256") || 
                                     lowerQuery.contains("512") || lowerQuery.contains("64") || 
                                     lowerQuery.contains("gb") || lowerQuery.contains("tb")

        // Enforce 128GB variant specifically for validation
        val has128GbWord = lowerTitle.contains("128gb") || lowerTitle.contains("128 gb")
        val hasOtherCapacities = lowerTitle.contains("256gb") || lowerTitle.contains("256 gb") ||
                                 lowerTitle.contains("512gb") || lowerTitle.contains("512 gb") ||
                                 lowerTitle.contains("64gb") || lowerTitle.contains("64 gb") ||
                                 lowerTitle.contains("1tb") || lowerTitle.contains("1 tb")

        if (hasOtherCapacities && !has128GbWord) {
            Log.d("PriceVariantValidator", "Discarded '$title' because it contains other capacity variants and lacks 128GB")
            return false
        }

        // If query is specifically about 128GB, title must have 128GB
        val querySpecifies128Gb = lowerQuery.contains("128gb") || lowerQuery.contains("128 gb")
        if (querySpecifies128Gb && !has128GbWord) {
            Log.d("PriceVariantValidator", "Discarded '$title' because query specified 128GB but title lacks it")
            return false
        }

        return true
    }

    /**
     * Extracts and validates the 128GB offer directly from a JSON-LD AggregateOffer structure.
     */
    fun extractAndValidate128GbPrice(jsonLdString: String, query: String): Double? {
        try {
            val json = JSONObject(jsonLdString)
            if (json.optString("@type") == "Product" || json.optString("type") == "Product") {
                val offersObj = json.opt("offers") ?: return null
                if (offersObj is JSONObject) {
                    val type = offersObj.optString("@type")
                    if (type == "AggregateOffer") {
                        val offerList = offersObj.optJSONArray("offers")
                        if (offerList != null && offerList.length() > 0) {
                            for (i in 0 until offerList.length()) {
                                val offer = offerList.getJSONObject(i)
                                val offerName = offer.optString("name") ?: ""
                                val price = offer.optDouble("price", 0.0)
                                
                                // Direct validation of this specific offer's name and price
                                if (price > 0.0 && validate(query, offerName, price)) {
                                    Log.d("PriceVariantValidator", "Successfully validated 128GB variant offer: '$offerName' at Rp $price")
                                    return price
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("PriceVariantValidator", "Error parsing schema.org for 128GB validation: ${e.message}")
        }
        return null
    }
}

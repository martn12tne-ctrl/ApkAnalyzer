package com.phantom.apkanalyzer.analyzer

object Rules {
    val priority: List<Pair<String, Int>> = listOf(
        "IInAppBillingService" to 5,
        "BillingClient" to 5,
        "SkuDetails" to 5,
        "ProductDetails" to 5,
        "BillingFlowParams" to 5,
        "AcknowledgePurchaseParams" to 5,
        "ConsumeParams" to 5,
        "QueryProductDetailsParams" to 5,
        "QueryPurchasesParams" to 5,
        "acknowledgePurchase" to 4,
        "consumeAsync" to 4,
        "launchBillingFlow" to 4,
        "queryPurchases" to 4,
        "querySkuDetails" to 4,
        "queryProductDetails" to 4,
        "onPurchasesUpdated" to 4,
        "PurchaseResult" to 4,
        "verifyPurchase" to 4,
        "validatePurchase" to 4,
        "validateReceipt" to 4,
        "isPurchaseValid" to 4
    )

    val keywords: List<String> = listOf(
        "billing", "purchase", "inapp", "iap", "subscription",
        "sku", "premium", "pro", "unlock", "vip",
        "trial", "renew", "plan", "checkout", "pay"
    )

    fun matchPriority(text: String): List<Pair<String, Int>> {
        val low = text.lowercase()
        return priority.filter { low.contains(it.first.lowercase()) }
    }

    fun matchKeywords(text: String): List<String> {
        val low = text.lowercase()
        return keywords.filter { low.contains(it) }
    }
}

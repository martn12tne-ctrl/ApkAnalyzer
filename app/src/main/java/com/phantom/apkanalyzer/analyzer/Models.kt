package com.phantom.apkanalyzer.analyzer

data class MethodHit(
    val className: String,
    val methodName: String,
    val signature: String,
    val score: Int,
    val matchedKeywords: List<String>,
    val matchedPriority: List<String>,
    val dex: String,
    val priority: Boolean,
    val classOnly: Boolean
)

data class TextHit(val text: String, val keywords: List<String>)
data class KeywordHit(val keyword: String, val count: Int)

data class ScanResult(
    val fileName: String = "",
    val dexCount: Int = 0,
    val totalMethods: Int = 0,
    val totalTexts: Int = 0,
    val priorities: List<MethodHit> = emptyList(),
    val methods: List<MethodHit> = emptyList(),
    val keywords: List<KeywordHit> = emptyList(),
    val texts: List<TextHit> = emptyList(),
    val error: String? = null
)

private fun esc(s: String): String = s
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")
    .replace("\n", "\\n")
    .replace("\r", "")

fun ScanResult.toJson(): String {
    val sb = StringBuilder()
    sb.append("{\n")
    sb.append("  \"file\": \"${esc(fileName)}\",\n")
    sb.append("  \"dex_files\": $dexCount,\n")
    sb.append("  \"total_methods\": $totalMethods,\n")
    sb.append("  \"total_texts\": $totalTexts,\n")
    sb.append("  \"priorities\": [\n")
    sb.append(priorities.joinToString(",\n") { m ->
        "    {\"class\": \"${esc(m.className)}\", \"method\": \"${esc(m.methodName)}\", " +
        "\"sig\": \"${esc(m.signature)}\", \"score\": ${m.score}, " +
        "\"keywords\": [${m.matchedKeywords.joinToString { "\"${esc(it)}\"" }}], " +
        "\"priority\": [${m.matchedPriority.joinToString { "\"${esc(it)}\"" }}], " +
        "\"dex\": \"${esc(m.dex)}\"}"
    })
    sb.append("\n  ],\n")
    sb.append("  \"keywords\": [\n")
    sb.append(keywords.joinToString(",\n") { k ->
        "    {\"keyword\": \"${esc(k.keyword)}\", \"count\": ${k.count}}"
    })
    sb.append("\n  ],\n")
    sb.append("  \"texts\": [\n")
    sb.append(texts.joinToString(",\n") { t ->
        "    {\"text\": \"${esc(t.text)}\", \"keywords\": [${t.keywords.joinToString { "\"${esc(it)}\"" }}]}"
    })
    sb.append("\n  ]\n}")
    return sb.toString()
}

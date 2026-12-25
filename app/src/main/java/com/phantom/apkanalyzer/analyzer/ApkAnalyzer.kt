package com.phantom.apkanalyzer.analyzer

import android.content.Context
import org.jf.dexlib2.DexFileFactory
import org.jf.dexlib2.Opcodes
import org.jf.dexlib2.iface.instruction.ReferenceInstruction
import org.jf.dexlib2.iface.reference.StringReference
import org.jf.dexlib2.util.ReferenceUtil
import java.io.File
import java.util.zip.ZipFile

class ApkAnalyzer(private val ctx: Context) {

    fun analyze(apk: File, fileName: String, progress: (String) -> Unit): ScanResult {
        val zip = ZipFile(apk)
        val dexEntries = zip.entries().asSequence()
            .filter { it.name.startsWith("classes") && it.name.endsWith(".dex") }
            .map { it.name }
            .sorted()
            .toList()

        progress("لقيت ${dexEntries.size} ملف DEX")

        val strings = LinkedHashSet<String>()
        var totalMethods = 0
        val methods = mutableListOf<MethodHit>()
        val priorities = mutableListOf<MethodHit>()

        dexEntries.forEachIndexed { idx, entry ->
            progress("جاري فحص $entry (${idx + 1}/${dexEntries.size})")
            try {
                val dex = DexFileFactory.loadDexEntry(zip, entry, false, Opcodes.forApi(24))
                for (cd in dex.classes) {
                    val cls = cd.type
                    var classHasPriority = false
                    for (m in cd.methods) {
                        totalMethods++
                        val sig = ReferenceUtil.getMethodDescriptor(m)
                        val hay = "$cls $sig"
                        val pri = Rules.matchPriority(hay)
                        val kws = Rules.matchKeywords(hay)

                        if (pri.isNotEmpty() || kws.isNotEmpty()) {
                            val hit = MethodHit(
                                className = cls,
                                methodName = m.name,
                                signature = sig,
                                score = pri.sumOf { it.second } + kws.size,
                                matchedKeywords = kws,
                                matchedPriority = pri.map { it.first },
                                dex = entry,
                                priority = pri.isNotEmpty(),
                                classOnly = false
                            )
                            methods += hit
                            if (hit.priority) {
                                priorities += hit
                                classHasPriority = true
                            }
                        }

                        m.implementation?.instructions?.forEach { insn ->
                            val ref = (insn as? ReferenceInstruction)?.reference
                            if (ref is StringReference) strings.add(ref.string)
                        }
                    }

                    if (!classHasPriority) {
                        val pri = Rules.matchPriority(cls)
                        if (pri.isNotEmpty()) {
                            val hit = MethodHit(
                                className = cls,
                                methodName = "(class)",
                                signature = cls,
                                score = pri.sumOf { it.second },
                                matchedKeywords = Rules.matchKeywords(cls),
                                matchedPriority = pri.map { it.first },
                                dex = entry,
                                priority = true,
                                classOnly = true
                            )
                            methods += hit
                            priorities += hit
                        }
                    }
                }
            } catch (e: Throwable) {
                progress("تخطي $entry: ${e.message}")
            }
        }
        zip.close()

        progress("ترتيب النتائج...")
        val sortedPriorities = priorities.sortedByDescending { it.score }
        val sortedMethods = methods.sortedByDescending { it.score }

        val texts = strings.map { s -> TextHit(s, Rules.matchKeywords(s)) }

        val keywordCounts = Rules.keywords.map { kw ->
            var c = 0
            for (s in strings) if (s.lowercase().contains(kw)) c++
            for (m in methods) {
                if (m.signature.lowercase().contains(kw)) c++
            }
            KeywordHit(kw, c)
        }.sortedByDescending { it.count }

        return ScanResult(
            fileName = fileName,
            dexCount = dexEntries.size,
            totalMethods = totalMethods,
            totalTexts = strings.size,
            priorities = sortedPriorities,
            methods = sortedMethods,
            keywords = keywordCounts,
            texts = texts
        )
    }
}

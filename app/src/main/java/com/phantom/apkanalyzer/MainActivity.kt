package com.phantom.apkanalyzer

import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import com.phantom.apkanalyzer.analyzer.ApkAnalyzer
import com.phantom.apkanalyzer.analyzer.MethodHit
import com.phantom.apkanalyzer.analyzer.ScanResult
import com.phantom.apkanalyzer.analyzer.toJson
import com.phantom.apkanalyzer.databinding.ActivityMainBinding
import com.phantom.apkanalyzer.databinding.ItemHeaderBinding
import com.phantom.apkanalyzer.ui.HeaderAdapter
import com.phantom.apkanalyzer.ui.RowAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var headerAdapter: HeaderAdapter
    private lateinit var rowAdapter: RowAdapter
    private var hb: ItemHeaderBinding? = null

    private var result: ScanResult? = null
    private var tab = Tab.PRIORITY
    private var query = ""

    private val PINK = Color.parseColor("#FF4FB2")
    private val CYAN = Color.parseColor("#6EE7FF")
    private val MUTED = Color.parseColor("#8C86A8")

    private enum class Tab { PRIORITY, METHODS, KEYWORDS, TEXTS }

    private val pickApk = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { startScan(it) } }

    private val exportDoc = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { writeExport(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        rowAdapter = RowAdapter()
        headerAdapter = HeaderAdapter { b -> bindHeader(b) }

        binding.recycler.layoutManager = LinearLayoutManager(this)
        binding.recycler.adapter = ConcatAdapter(headerAdapter, rowAdapter)
    }

    private fun bindHeader(b: ItemHeaderBinding) {
        hb = b

        b.boxDrop.setOnClickListener { pickApk.launch(arrayOf("*/*")) }

        b.btnExport.setOnClickListener {
            if (result == null) toast("لا توجد نتائج للتصدير")
            else exportDoc.launch("scan_result.json")
        }

        b.btnNew.setOnClickListener { reset() }

        b.tvTabPriority.setOnClickListener { setTab(Tab.PRIORITY) }
        b.tvTabMethods.setOnClickListener { setTab(Tab.METHODS) }
        b.tvTabKeywords.setOnClickListener { setTab(Tab.KEYWORDS) }
        b.tvTabTexts.setOnClickListener { setTab(Tab.TEXTS) }

        b.etSearch.doAfterTextChanged {
            query = it?.toString()?.trim()?.lowercase() ?: ""
            rebuild()
        }

        setTab(tab)
    }

    private fun setTab(t: Tab) {
        tab = t
        val b = hb ?: return

        val activeText = Color.parseColor("#0B0614")
        val inactiveText = Color.parseColor("#C9C3E6")

        fun style(view: TextView, selected: Boolean) {
            view.background = if (selected)
                ContextCompat.getDrawable(this, R.drawable.bg_tab_active)
            else
                ContextCompat.getDrawable(this, R.drawable.bg_tab_inactive)
            view.setTextColor(if (selected) activeText else inactiveText)
            view.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
        }

        style(b.tvTabPriority, t == Tab.PRIORITY)
        style(b.tvTabMethods, t == Tab.METHODS)
        style(b.tvTabKeywords, t == Tab.KEYWORDS)
        style(b.tvTabTexts, t == Tab.TEXTS)

        rebuild()
    }

    private fun startScan(uri: Uri) {
        val b = hb
        b?.progressBar?.progress = 0
        b?.tvStatus?.text = "جاري الفحص..."

        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                try {
                    val tmp = File(cacheDir, "target.apk")
                    contentResolver.openInputStream(uri)?.use { inp ->
                        tmp.outputStream().use { out -> inp.copyTo(out) }
                    }
                    val name = displayName(uri)
                    ApkAnalyzer(this@MainActivity).analyze(tmp, name) { msg ->
                        runOnUiThread { hb?.tvStatus?.text = msg }
                    }
                } catch (e: Throwable) {
                    ScanResult(error = e.message ?: "خطأ غير معروف")
                }
            }

            result = res
            if (res.error != null) {
                hb?.tvStatus?.text = "فشل: ${res.error}"
                return@launch
            }

            hb?.progressBar?.max = res.dexCount.coerceAtLeast(1)
            hb?.progressBar?.progress = res.dexCount

            hb?.tvDex?.text = res.dexCount.toString()
            hb?.tvMethods?.text = res.totalMethods.toString()
            hb?.tvTexts?.text = res.totalTexts.toString()
            hb?.tvMatches?.text = res.priorities.size.toString()
            hb?.tvFile?.text = res.fileName
            hb?.tvStatus?.text = "خلص الفحص • لقينا ${res.priorities.size} أولوية و ${res.keywords.size} كلمة"

            setTab(Tab.PRIORITY)
        }
    }

    private fun rebuild() {
        val r = result ?: run { rowAdapter.submit(emptyList()); return }
        val q = query

        val rows: List<RowAdapter.Row> = when (tab) {
            Tab.PRIORITY -> r.priorities
                .filter { matches(it, q) }
                .map { m ->
                    RowAdapter.Row(
                        title = m.className,
                        subtitle = if (m.classOnly) "(class match)" else m.signature,
                        meta = "score ${m.score} • ${m.matchedPriority.joinToString(", ")} • DEX ${m.dex}",
                        accent = PINK
                    )
                }

            Tab.METHODS -> r.methods
                .filter { matches(it, q) }
                .map { m ->
                    RowAdapter.Row(
                        title = m.className,
                        subtitle = if (m.classOnly) "(class match)" else m.signature,
                        meta = "score ${m.score} • ${m.matchedKeywords.joinToString(", ")}",
                        accent = CYAN
                    )
                }

            Tab.KEYWORDS -> r.keywords
                .filter { it.keyword.contains(q) }
                .map { k ->
                    RowAdapter.Row(
                        title = k.keyword,
                        subtitle = "${k.count} مرة",
                        meta = "كلمة مفتاحية",
                        accent = CYAN
                    )
                }

            Tab.TEXTS -> r.texts
                .filter { q.isEmpty() || it.text.lowercase().contains(q) }
                .map { t ->
                    RowAdapter.Row(
                        title = t.text,
                        subtitle = if (t.keywords.isEmpty()) "نص" else t.keywords.joinToString(", "),
                        meta = "",
                        accent = MUTED
                    )
                }
        }

        rowAdapter.submit(rows)
    }

    private fun matches(m: MethodHit, q: String): Boolean {
        if (q.isEmpty()) return true
        return m.className.lowercase().contains(q) ||
                m.signature.lowercase().contains(q) ||
                m.matchedPriority.any { it.lowercase().contains(q) } ||
                m.matchedKeywords.any { it.contains(q) }
    }

    private fun reset() {
        result = null
        query = ""
        hb?.etSearch?.setText("")
        hb?.tvDex?.text = "0"
        hb?.tvMethods?.text = "0"
        hb?.tvTexts?.text = "0"
        hb?.tvMatches?.text = "0"
        hb?.tvFile?.text = "لم يتم اختيار ملف"
        hb?.tvStatus?.text = "بانتظار اختيار ملف"
        hb?.progressBar?.progress = 0
        rowAdapter.submit(emptyList())
        setTab(Tab.PRIORITY)
    }

    private fun writeExport(uri: Uri) {
        val r = result ?: return
        contentResolver.openOutputStream(uri)?.use { out ->
            out.write(r.toJson().toByteArray())
        }
        toast("تم التصدير")
    }

    private fun displayName(uri: Uri): String {
        var name = uri.lastPathSegment ?: "target.apk"
        try {
            contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = c.getString(idx)
                }
            }
        } catch (_: Throwable) {}
        return name
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}

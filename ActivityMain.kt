package com.mobprog.chatconverterapp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    // Daftar riwayat konversi
    private val historyList = mutableListOf<Pair<String, String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Ambil referensi semua view
        val etInput        = findViewById<EditText>(R.id.etInput)
        val tvOutput       = findViewById<TextView>(R.id.tvOutput)
        val btnConvert     = findViewById<Button>(R.id.btnConvert)
        val btnCopy        = findViewById<Button>(R.id.btnCopy)
        val btnClearHistory= findViewById<Button>(R.id.btnClearHistory)
        val layoutHistory  = findViewById<LinearLayout>(R.id.layoutHistory)

        // Fix hint color (karena hintTextColor tidak support di XML)
        etInput.setHintTextColor(0xFF555555.toInt())
        // ========== TOMBOL CONVERT ==========
        btnConvert.setOnClickListener {
            val input = etInput.text.toString().trim()

            if (input.isEmpty()) {
                Toast.makeText(this, "Masukkan kalimat dulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val result = convertToIndirect(input)
            tvOutput.text = result
            tvOutput.setTextColor(0xFFFFFFFF.toInt())

            // Simpan ke riwayat
            historyList.add(0, Pair(input, result))
            refreshHistory(layoutHistory)
        }

        // ========== TOMBOL COPY ==========
        btnCopy.setOnClickListener {
            val outputText = tvOutput.text.toString()
            if (outputText == "Hasil akan muncul di sini...") {
                Toast.makeText(this, "Belum ada hasil untuk di-copy!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Indirect Speech", outputText)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "✅ Hasil berhasil di-copy!", Toast.LENGTH_SHORT).show()
        }

        // ========== TOMBOL HAPUS RIWAYAT ==========
        btnClearHistory.setOnClickListener {
            historyList.clear()
            refreshHistory(layoutHistory)
            Toast.makeText(this, "Riwayat dihapus!", Toast.LENGTH_SHORT).show()
        }
    }
    private fun convertToIndirect(input: String): String {
        // Cari kata kerja pengantar (said, told, asked, dll)
        val lowerInput = input.lowercase()

        return when {
            lowerInput.contains("said") -> {
                val quote = extractQuote(input)
                val subject = extractSubject(input)
                val converted = shiftTense(quote)
                val pronoun = getPronoun(subject, quote)
                "$subject said that $pronoun $converted"
            }

            lowerInput.contains("told") -> {
                val quote = extractQuote(input)
                val subject = extractSubject(input)
                val converted = shiftTense(quote)
                val pronoun = getPronoun(subject, quote)
                "$subject told them that $pronoun $converted"
            }

            lowerInput.contains("asked") -> {
                val quote = extractQuote(input)
                val subject = extractSubject(input)
                val converted = shiftTenseQuestion(quote)
                "$subject asked if $converted"
            }

            lowerInput.contains("whispered") || lowerInput.contains("shouted")
                    || lowerInput.contains("replied") || lowerInput.contains("answered") -> {
                val quote = extractQuote(input)
                val subject = extractSubject(input)
                val verb = extractReportingVerb(lowerInput)
                val converted = shiftTense(quote)
                val pronoun = getPronoun(subject, quote)
                "$subject $verb that $pronoun $converted"
            }

            else -> "⚠️ Format tidak dikenali.\n\nGunakan format:\n• She said, \"I am happy\"\n• He told me, \"I will go\"\n• She asked, \"Are you ready?\""
        }
    }

    private fun extractQuote(input: String): String {
        val regex1 = Regex("""[""](.+?)[""]""")
        val match1 = regex1.find(input)
        if (match1 != null) return match1.groupValues[1]

        val commaIdx = input.lastIndexOf(',')
        if (commaIdx != -1 && commaIdx < input.length - 1) {
            return input.substring(commaIdx + 1).trim().trim('"', '"', '"')
        }
        return input
    }
    private fun extractSubject(input: String): String {
        val reportingVerbs = listOf("said", "told", "asked", "whispered",
            "shouted", "replied", "answered")
        val words = input.split(" ")
        for (i in words.indices) {
            if (words[i].lowercase() in reportingVerbs && i > 0) {
                return words.subList(0, i).joinToString(" ")
            }
        }
        return "Someone"
    }

    private fun extractReportingVerb(lower: String): String {
        return when {
            lower.contains("whispered") -> "whispered"
            lower.contains("shouted")   -> "shouted"
            lower.contains("replied")   -> "replied"
            lower.contains("answered")  -> "answered"
            else -> "said"
        }
    }

    private fun getPronoun(subject: String, quote: String): String {
        val lowerSubject = subject.lowercase()
        val lowerQuote   = quote.lowercase()

        val hasI = lowerQuote.startsWith("i ") || lowerQuote == "i"

        return when {
            lowerSubject.contains("she") || lowerSubject.contains("her") -> "she"
            lowerSubject.contains("he")  || lowerSubject.contains("him") -> "he"
            lowerSubject.contains("they")                                 -> "they"
            lowerSubject.contains("we")                                   -> "they"
            hasI -> "she" // default jika tidak diketahui
            else -> "they"
        }
    }
    private fun shiftTense(quote: String): String {
        var result = quote.trimEnd('.', '!', '?').trim()

        // Hapus subjek awal (I, you, we, they) dari kutipan
        result = result.replace(Regex("^(I|You|We|They)\\s+", RegexOption.IGNORE_CASE), "")

        // Backshift tenses umum
        result = result
            .replace(Regex("\\bam\\b",         RegexOption.IGNORE_CASE), "was")
            .replace(Regex("\\bare\\b",         RegexOption.IGNORE_CASE), "were")
            .replace(Regex("\\bis\\b",          RegexOption.IGNORE_CASE), "was")
            .replace(Regex("\\bwill\\b",        RegexOption.IGNORE_CASE), "would")
            .replace(Regex("\\bcan\\b",         RegexOption.IGNORE_CASE), "could")
            .replace(Regex("\\bmay\\b",         RegexOption.IGNORE_CASE), "might")
            .replace(Regex("\\bshall\\b",       RegexOption.IGNORE_CASE), "should")
            .replace(Regex("\\bdo\\b",          RegexOption.IGNORE_CASE), "did")
            .replace(Regex("\\bdoes\\b",        RegexOption.IGNORE_CASE), "did")
            .replace(Regex("\\bhave\\b",        RegexOption.IGNORE_CASE), "had")
            .replace(Regex("\\bhas\\b",         RegexOption.IGNORE_CASE), "had")
            .replace(Regex("\\bgo\\b",          RegexOption.IGNORE_CASE), "went")
            .replace(Regex("\\bcome\\b",        RegexOption.IGNORE_CASE), "came")
            .replace(Regex("\\bknow\\b",        RegexOption.IGNORE_CASE), "knew")
            .replace(Regex("\\bwant\\b",        RegexOption.IGNORE_CASE), "wanted")
            .replace(Regex("\\blike\\b",        RegexOption.IGNORE_CASE), "liked")
            .replace(Regex("\\blove\\b",        RegexOption.IGNORE_CASE), "loved")
            .replace(Regex("\\bsee\\b",         RegexOption.IGNORE_CASE), "saw")
            .replace(Regex("\\bthink\\b",       RegexOption.IGNORE_CASE), "thought")
            .replace(Regex("\\bfeel\\b",        RegexOption.IGNORE_CASE), "felt")
            .replace(Regex("\\beat\\b",         RegexOption.IGNORE_CASE), "ate")
            .replace(Regex("\\bdrink\\b",       RegexOption.IGNORE_CASE), "drank")
            // Ganti kata keterangan waktu
            .replace(Regex("\\btoday\\b",       RegexOption.IGNORE_CASE), "that day")
            .replace(Regex("\\bnow\\b",         RegexOption.IGNORE_CASE), "then")
            .replace(Regex("\\btomorrow\\b",    RegexOption.IGNORE_CASE), "the next day")
            .replace(Regex("\\byesterday\\b",   RegexOption.IGNORE_CASE), "the day before")
            .replace(Regex("\\bhere\\b",        RegexOption.IGNORE_CASE), "there")
            .replace(Regex("\\bthis\\b",        RegexOption.IGNORE_CASE), "that")
            .replace(Regex("\\bthese\\b",       RegexOption.IGNORE_CASE), "those")

        return result.replaceFirstChar { it.lowercase() }
    }

    private fun shiftTenseQuestion(quote: String): String {
        var result = quote.trimEnd('?', '.', '!').trim()

        // Invert word order untuk yes/no questions: "Are you..." → "you were..."
        val yesNoVerbs = listOf("are", "is", "am", "were", "was",
            "do", "does", "did", "will", "can", "have", "has")
        val words = result.split(" ")
        if (words.isNotEmpty() && words[0].lowercase() in yesNoVerbs) {
            result = words.drop(1).joinToString(" ") + " " + words[0]
        }

        return shiftTense(result)
    }

    private fun refreshHistory(layout: LinearLayout) {
        layout.removeAllViews()

        if (historyList.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Belum ada riwayat konversi."
                setTextColor(0xFF555555.toInt())
                textSize = 13f
                setPadding(8, 8, 8, 8)
            }
            layout.addView(empty)
            return
        }

        historyList.forEachIndexed { index, (input, output) ->
            // Card container
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14, 12, 14, 12)
                setBackgroundColor(0xFF1E1E1E.toInt())
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, 0, 10)
                layoutParams = params
            }

            // Nomor & input
            val tvNum = TextView(this).apply {
                text = "#${index + 1}  📥 $input"
                setTextColor(0xFFBB86FC.toInt())
                textSize = 13f
            }

            // Output
            val tvOut = TextView(this).apply {
                text = "📤 $output"
                setTextColor(0xFF03DAC5.toInt())
                textSize = 13f
                setPadding(0, 4, 0, 0)
            }

            card.addView(tvNum)
            card.addView(tvOut)
            layout.addView(card)
        }
    }
}
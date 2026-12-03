package ua.kpi.iate.batterystorage.pw06.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream

data class StorageHistoryEntry(
    val timestamp: String,
    val powerKw: Double,
    val status: String
)

enum class MediaDocType(val label: String) {
    PHOTO("Фото"),
    PDF("PDF"),
    DOCX("DOCX")
}

data class MediaDocItem(
    val id: String,
    val title: String,
    val type: MediaDocType,
    val dateStr: String,
    val summary: String
)

object JsonHistorySerializer {
    private val gson = Gson()

    fun toJson(entries: List<StorageHistoryEntry>): String = gson.toJson(entries)

    fun fromJson(json: String): List<StorageHistoryEntry> {
        if (json.isBlank()) return emptyList()
        val type = object : TypeToken<List<StorageHistoryEntry>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }
}

class StorageFileRepository(private val context: Context) {
    private val jsonFile: File
        get() = File(context.filesDir, "storage_history.json")

    fun saveHistory(entries: List<StorageHistoryEntry>) {
        jsonFile.writeText(JsonHistorySerializer.toJson(entries), Charsets.UTF_8)
    }

    fun loadHistory(): List<StorageHistoryEntry> {
        if (!jsonFile.exists()) {
            val defaults = listOf(
                StorageHistoryEntry("2026-12-03 10:00", 48.5, "Заряд"),
                StorageHistoryEntry("2026-12-03 14:30", 62.0, "Розряд"),
                StorageHistoryEntry("2026-12-03 18:15", 55.2, "Розряд")
            )
            saveHistory(defaults)
            return defaults
        }
        return JsonHistorySerializer.fromJson(jsonFile.readText(Charsets.UTF_8))
    }

    fun generatePdfReport(entries: List<StorageHistoryEntry>): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(27, 94, 74)
            textSize = 18f
            isFakeBoldText = true
        }
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
        }
        val barPaint = Paint().apply {
            color = Color.rgb(27, 94, 74)
        }

        canvas.drawText("ЗВІТ ПОКАЗНИКІВ СНЕ (ВАРІАНТ 10)", 40f, 50f, titlePaint)
        canvas.drawText("Таблиця історії потужності:", 40f, 85f, textPaint)

        var y = 110f
        entries.take(8).forEachIndexed { idx, item ->
            canvas.drawText("${idx + 1}. ${item.timestamp}  |  ${item.powerKw} кВт  |  ${item.status}", 40f, y, textPaint)
            val barWidth = (item.powerKw.toFloat() * 3.5f).coerceIn(20f, 320f)
            canvas.drawRect(340f, y - 10f, 340f + barWidth * 0.6f, y + 2f, barPaint)
            y += 26f
        }

        doc.finishPage(page)
        val outFile = File(context.filesDir, "sne_report_pw06.pdf")
        FileOutputStream(outFile).use { stream ->
            doc.writeTo(stream)
        }
        doc.close()
        return outFile
    }
}

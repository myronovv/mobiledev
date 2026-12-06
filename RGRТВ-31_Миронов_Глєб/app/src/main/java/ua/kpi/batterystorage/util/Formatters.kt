package ua.kpi.batterystorage.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Форматування чисел і дат в українській локалі (десяткова кома). */
object Fmt {
    private val uk = Locale("uk", "UA")

    fun num(value: Double, digits: Int = 1): String = String.format(uk, "%.${digits}f", value)

    fun signed(value: Double, digits: Int = 1): String = String.format(uk, "%+.${digits}f", value)

    fun hours(h: Double): String = when {
        h.isInfinite() || h.isNaN() -> "—"
        h < 1.0 -> "${(h * 60).toInt()} хв"
        else -> "${h.toInt()} год ${((h - h.toInt()) * 60).toInt()} хв"
    }

    fun time(ms: Long): String = SimpleDateFormat("HH:mm", uk).format(Date(ms))

    fun dateTime(ms: Long): String = SimpleDateFormat("dd.MM HH:mm", uk).format(Date(ms))

    /** Розбір числа з поля вводу: приймає і крапку, і кому. */
    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()
}

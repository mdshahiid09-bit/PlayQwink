package com.playqwink.free.core.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateTimeUtils {
    private val fullFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun formatFull(timestamp: Long): String {
        if (timestamp <= 0L) return "-"
        return fullFormat.format(Date(timestamp))
    }

    fun formatDate(timestamp: Long): String {
        if (timestamp <= 0L) return "-"
        return dateFormat.format(Date(timestamp))
    }

    fun todayKey(): String = dayKeyFormat.format(Date())

    fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfWeekMillis(): Long = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
    fun startOfMonthMillis(): Long = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)

    fun formatCountdown(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "Expired"
        val days = TimeUnit.MILLISECONDS.toDays(remainingMillis)
        val hours = TimeUnit.MILLISECONDS.toHours(remainingMillis) % 24
        val mins = TimeUnit.MILLISECONDS.toMinutes(remainingMillis) % 60
        val secs = TimeUnit.MILLISECONDS.toSeconds(remainingMillis) % 60
        return when {
            days > 0 -> "${days}d ${hours}h left"
            hours > 0 -> "${hours}h ${mins}m left"
            else -> "${mins}m ${secs}s left"
        }
    }
}

package com.corecraft.fieldsales

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Midnight at the start of today in the phone's own time zone, as epoch millis. */
fun startOfTodayMillis(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** "3:07 PM" */
fun Long.formatTime(): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(this))

/**
 * "2026-12-18": the calendar day of this moment on the rep's phone.
 * Stored on every uploaded visit/order so the manager page can ask for "today"
 * with a simple equality query instead of a time-range query.
 */
fun Long.dayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(this))

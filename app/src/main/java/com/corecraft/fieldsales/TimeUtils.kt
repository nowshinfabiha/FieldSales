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

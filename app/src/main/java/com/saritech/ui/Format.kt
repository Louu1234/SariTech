package com.saritech.ui

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** ₱12.50 - always two decimals, for exact amounts like balances. */
fun Double.peso(): String = "₱" + DecimalFormat("#,##0.00").format(this)

/** ₱12 or ₱12.50 - skips ".00" for friendlier shelf labels. */
fun Double.pesoShort(): String =
    "₱" + if (this % 1.0 == 0.0) DecimalFormat("#,##0").format(this) else DecimalFormat("#,##0.00").format(this)

fun formatDate(millis: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))

fun formatTime(millis: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))

fun formatWeekday(millis: Long): String =
    SimpleDateFormat("EEE", Locale.getDefault()).format(Date(millis))

fun formatDayOfMonth(millis: Long): String =
    SimpleDateFormat("d", Locale.getDefault()).format(Date(millis))

/** Fills "{name}" style placeholders in templates. */
fun String.fill(vararg pairs: Pair<String, Any>): String =
    pairs.fold(this) { acc, (key, value) -> acc.replace("{$key}", value.toString()) }

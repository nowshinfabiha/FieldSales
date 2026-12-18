package com.corecraft.fieldsales

import java.util.Locale

/**
 * Money is stored as whole paisa (Long), never Double, so totals add up exactly.
 * 100 paisa = 1 BDT. Convert only for display.
 */
fun Long.formatBdt(): String = String.format(Locale.US, "৳%,.2f", this / 100.0)

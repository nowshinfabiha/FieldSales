package com.corecraft.fieldsales

import java.util.Locale

/**
 * Formats paisa (100 paisa = 1 BDT) to BDT currency string, e.g., 2000 paisa -> "৳20.00".
 */
fun Long.formatBdt(): String {
    val bdt = this / 100.0
    return String.format(Locale.US, "৳%.2f", bdt)
}

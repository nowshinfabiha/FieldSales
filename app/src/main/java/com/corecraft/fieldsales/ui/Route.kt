package com.corecraft.fieldsales.ui

import java.io.Serializable

/**
 * Where the rep currently is. Serializable so it survives screen rotation
 * (rememberSaveable can store it). A tiny hand-rolled navigation: with 4 screens
 * a library would be more machinery than the problem needs.
 */
sealed interface Route : Serializable {
    data object Home : Route
    data class Shop(val shopId: String) : Route
    data class CheckIn(val shopId: String) : Route
    data class Order(val shopId: String, val visitId: String) : Route
}

/** What the system Back button does on each screen. */
fun Route.parent(): Route = when (this) {
    Route.Home -> Route.Home
    is Route.Shop -> Route.Home
    is Route.CheckIn -> Route.Shop(shopId)
    is Route.Order -> Route.Shop(shopId)
}

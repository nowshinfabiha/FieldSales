package com.corecraft.fieldsales.data.seed

import com.corecraft.fieldsales.Territory
import com.corecraft.fieldsales.data.local.AppDatabase
import com.corecraft.fieldsales.data.local.entity.Product
import com.corecraft.fieldsales.data.local.entity.Shop

/**
 * Sample catalog. Used two ways:
 *  1. As a first-launch fallback in the local database, so the app is never empty offline.
 *  2. As the source for the debug-only "Upload sample catalog" button, which writes it to Firestore.
 *
 * Shop coordinates are approximate points around Dhaka, for demonstration only.
 */
object SeedData {

    private const val NOW = 1_766_000_000_000L // fixed value: seed data should be deterministic

    val shops = listOf(
        Shop("shop_001", "Gulshan Super Store", "Gulshan 1, Dhaka", 23.7806, 90.4167, Territory.SHARED),
        Shop("shop_002", "Banani Fresh Mart", "Road 11, Banani, Dhaka", 23.7937, 90.4066, Territory.SHARED),
        Shop("shop_003", "Dhanmondi Corner Shop", "Road 27, Dhanmondi, Dhaka", 23.7465, 90.3760, Territory.SHARED),
        Shop("shop_004", "Mirpur 10 Grocery", "Mirpur 10, Dhaka", 23.8069, 90.3687, Territory.SHARED),
        Shop("shop_005", "Uttara Family Bazar", "Sector 7, Uttara, Dhaka", 23.8759, 90.3795, Territory.SHARED),
        Shop("shop_006", "Motijheel Traders", "Motijheel C/A, Dhaka", 23.7330, 90.4172, Territory.SHARED),
        Shop("shop_007", "Farmgate Daily Needs", "Farmgate, Dhaka", 23.7561, 90.3872, Territory.SHARED),
        Shop("shop_008", "Mohammadpur Mini Mart", "Town Hall, Mohammadpur, Dhaka", 23.7586, 90.3590, Territory.SHARED),
    )

    // Prices are in paisa (100 paisa = 1 BDT).
    val products = listOf(
        Product("prod_001", "Cream Biscuit 100g", "pack", 2_000, 1, NOW),
        Product("prod_002", "Instant Noodles 70g", "pack", 2_500, 1, NOW),
        Product("prod_003", "Bath Soap 100g", "pc", 4_500, 1, NOW),
        Product("prod_004", "Black Tea 200g", "pack", 11_000, 1, NOW),
        Product("prod_005", "Soybean Oil 1L", "bottle", 18_500, 1, NOW),
        Product("prod_006", "Detergent Powder 500g", "pack", 9_000, 1, NOW),
        Product("prod_007", "Toothpaste 100g", "tube", 7_500, 1, NOW),
        Product("prod_008", "Salted Chips 40g", "pack", 2_000, 1, NOW),
        Product("prod_009", "Mango Juice 250ml", "bottle", 3_000, 1, NOW),
        Product("prod_010", "Shampoo Sachet (12 pcs)", "strip", 6_000, 1, NOW),
        // Discontinued on purpose, so the "inactive product" path can be tested later.
        Product("prod_011", "Orange Candy Jar", "jar", 15_000, 1, NOW, active = false),
    )

    /** Inserts the sample data only when the tables are empty, so restarts never duplicate it. */
    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.shopDao().count() == 0) db.shopDao().upsertAll(shops)
        if (db.productDao().count() == 0) db.productDao().upsertAll(products)
    }
}

package com.corecraft.fieldsales.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.corecraft.fieldsales.data.local.dao.OrderDao
import com.corecraft.fieldsales.data.local.dao.OutboxDao
import com.corecraft.fieldsales.data.local.dao.ProductDao
import com.corecraft.fieldsales.data.local.dao.ShopDao
import com.corecraft.fieldsales.data.local.dao.VisitDao
import com.corecraft.fieldsales.data.local.entity.Order
import com.corecraft.fieldsales.data.local.entity.OrderLine
import com.corecraft.fieldsales.data.local.entity.OutboxOp
import com.corecraft.fieldsales.data.local.entity.Product
import com.corecraft.fieldsales.data.local.entity.Shop
import com.corecraft.fieldsales.data.local.entity.Visit

@Database(
    entities = [
        Shop::class,
        Product::class,
        Visit::class,
        Order::class,
        OrderLine::class,
        OutboxOp::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shopDao(): ShopDao
    abstract fun productDao(): ProductDao
    abstract fun visitDao(): VisitDao
    abstract fun orderDao(): OrderDao
    abstract fun outboxDao(): OutboxDao

    companion object {
        private const val DB_NAME = "field_sales.db"

        fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME
            ).fallbackToDestructiveMigration().build()
        }
    }
}

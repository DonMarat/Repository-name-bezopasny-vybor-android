package ru.bezopasnyvybor.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Каталог
    @Query("SELECT COUNT(*) FROM products") suspend fun productCount(): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertProducts(list: List<Product>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAdditives(list: List<EAdditive>)
    @Query("SELECT * FROM products ORDER BY name") fun observeProducts(): Flow<List<Product>>
    @Query("SELECT * FROM e_additives") fun observeAdditives(): Flow<List<EAdditive>>
    @Query("SELECT * FROM products WHERE id = :id") suspend fun productById(id: Long): Product?
    @Query("SELECT * FROM products WHERE barcode_ean = :ean LIMIT 1") suspend fun productByBarcode(ean: String): Product?

    // Профиль
    @Query("SELECT * FROM user_profile WHERE id = 1") fun observeProfile(): Flow<UserProfile?>
    @Query("SELECT * FROM user_profile WHERE id = 1") suspend fun getProfile(): UserProfile?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveProfile(profile: UserProfile)
    @Query("SELECT allergen_code FROM profile_allergens") fun observeAllergens(): Flow<List<String>>
    @Query("DELETE FROM profile_allergens") suspend fun clearAllergens()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAllergens(list: List<ProfileAllergen>)
    @Query("DELETE FROM profile_allergens WHERE allergen_code = :code") suspend fun removeAllergen(code: String)

    // История
    @Insert suspend fun insertScan(scan: ScanHistory)
    @Query("SELECT * FROM scan_history ORDER BY scanned_at DESC") fun observeHistory(): Flow<List<ScanHistory>>
    @Query("DELETE FROM scan_history") suspend fun clearHistory()

    // Избранное
    @Query("SELECT * FROM favorites ORDER BY added_at DESC") fun observeFavorites(): Flow<List<Favorite>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun addFavorite(f: Favorite)
    @Query("DELETE FROM favorites WHERE product_id = :productId") suspend fun removeFavorite(productId: Long)
}

@Database(
    entities = [Product::class, EAdditive::class, UserProfile::class,
        ProfileAllergen::class, ScanHistory::class, Favorite::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "bezopasny_vybor.db"
            ).build().also { instance = it }
        }
    }
}

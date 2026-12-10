package ru.bezopasnyvybor.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Продукт (SKU). allergens/traces — коды аллергенов через запятую; traces = null → данных о следах нет. */
@Entity(tableName = "products", indices = [Index(value = ["barcode_ean"], unique = true)])
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "barcode_ean") val barcodeEan: String,
    val name: String,
    val brand: String,
    @ColumnInfo(name = "weight_g") val weightG: Int,
    @ColumnInfo(name = "ingredients_text") val ingredientsText: String,
    val allergens: String,
    val traces: String?,
    @ColumnInfo(name = "has_palm_oil") val hasPalmOil: Boolean,
    val kcal: Int,
    @ColumnInfo(name = "sugar_g") val sugarG: Double,
    @ColumnInfo(name = "fat_g") val fatG: Double,
    @ColumnInfo(name = "protein_g") val proteinG: Double,
    val emoji: String
)

@Entity(tableName = "e_additives")
data class EAdditive(
    @PrimaryKey @ColumnInfo(name = "e_code") val eCode: String,
    val title: String,
    /** LOW / MEDIUM / HIGH */
    @ColumnInfo(name = "risk_level") val riskLevel: String,
    val description: String,
    val origin: String
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "display_name") val displayName: String,
    /** SELF / FAMILY */
    @ColumnInfo(name = "shopping_mode") val shoppingMode: String,
    @ColumnInfo(name = "warn_high_sugar") val warnHighSugar: Boolean,
    @ColumnInfo(name = "exclude_palm_oil") val excludePalmOil: Boolean,
    @ColumnInfo(name = "consent_152fz_at") val consent152fzAt: Long
)

@Entity(tableName = "profile_allergens")
data class ProfileAllergen(
    @PrimaryKey @ColumnInfo(name = "allergen_code") val allergenCode: String
)

@Entity(tableName = "scan_history")
data class ScanHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "scanned_at") val scannedAt: Long,
    @ColumnInfo(name = "safety_status") val safetyStatus: String
)

@Entity(tableName = "favorites", primaryKeys = ["profile_id", "product_id"])
data class Favorite(
    @ColumnInfo(name = "profile_id") val profileId: Int = 1,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "added_at") val addedAt: Long
)

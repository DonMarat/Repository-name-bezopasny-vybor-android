package ru.bezopasnyvybor.data

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.crashlytics.FirebaseCrashlytics

/** Сервисный слой для взаимодействия с Firebase (Auth, Analytics, Crashlytics). */
class FirebaseService private constructor(context: Context) {

    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val analytics: FirebaseAnalytics? = runCatching { FirebaseAnalytics.getInstance(context) }.getOrNull()
    private val crashlytics: FirebaseCrashlytics? = runCatching { FirebaseCrashlytics.getInstance() }.getOrNull()

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    val currentUserId: String?
        get() = currentUser?.uid

    val isLoggedIn: Boolean
        get() = currentUser != null

    init {
        currentUserId?.let { uid ->
            crashlytics?.setUserId(uid)
        }
    }

    /** Анонимная авторизация пользователя в Firebase Auth. */
    fun signInAnonymously(onResult: (Boolean, String?) -> Unit) {
        val authInstance = auth ?: run {
            onResult(false, "Firebase Auth не инициализирован")
            return
        }
        if (isLoggedIn) {
            onResult(true, currentUserId)
            return
        }

        authInstance.signInAnonymously()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = task.result?.user?.uid
                    uid?.let { crashlytics?.setUserId(it) }
                    onResult(true, uid)
                } else {
                    val errorMsg = task.exception?.localizedMessage ?: "Ошибка авторизации"
                    crashlytics?.recordException(task.exception ?: Exception(errorMsg))
                    onResult(false, errorMsg)
                }
            }
    }

    /** Выход из аккаунта Firebase Auth. */
    fun signOut() {
        runCatching {
            auth?.signOut()
            crashlytics?.setUserId("")
        }
    }

    // --- События Firebase Analytics ---

    fun logScanBarcode(barcode: String, productName: String?) {
        val bundle = Bundle().apply {
            putString("barcode", barcode)
            putString("product_name", productName ?: "Не найден")
            putBoolean("found", productName != null)
        }
        analytics?.logEvent("scan_barcode", bundle)
    }

    fun logViewProduct(productId: Long, productName: String) {
        val bundle = Bundle().apply {
            putLong(FirebaseAnalytics.Param.ITEM_ID, productId)
            putString(FirebaseAnalytics.Param.ITEM_NAME, productName)
        }
        analytics?.logEvent(FirebaseAnalytics.Event.SELECT_ITEM, bundle)
    }

    fun logCompleteOnboarding(userMode: String, allergenCount: Int) {
        val bundle = Bundle().apply {
            putString("user_mode", userMode)
            putInt("allergen_count", allergenCount)
        }
        analytics?.logEvent("complete_onboarding", bundle)
    }

    fun logScreenView(screenName: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
        }
        analytics?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
    }

    // --- Логирование ошибок в Crashlytics ---

    fun recordException(throwable: Throwable) {
        crashlytics?.recordException(throwable)
    }

    fun log(message: String) {
        Log.d(TAG, message)
        crashlytics?.log(message)
    }

    companion object {
        private const val TAG = "FirebaseService"

        @Volatile
        private var INSTANCE: FirebaseService? = null

        fun getInstance(context: Context): FirebaseService {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FirebaseService(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}

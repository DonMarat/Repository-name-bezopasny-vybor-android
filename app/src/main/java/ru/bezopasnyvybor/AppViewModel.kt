package ru.bezopasnyvybor

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.bezopasnyvybor.data.AppDatabase
import ru.bezopasnyvybor.data.EAdditive
import ru.bezopasnyvybor.data.Favorite
import ru.bezopasnyvybor.data.Product
import ru.bezopasnyvybor.data.ProfileAllergen
import ru.bezopasnyvybor.data.ScanHistory
import ru.bezopasnyvybor.data.SeedData
import ru.bezopasnyvybor.data.UserProfile
import ru.bezopasnyvybor.domain.Allergen
import ru.bezopasnyvybor.domain.SafetyEvaluator
import ru.bezopasnyvybor.domain.SessionMode
import ru.bezopasnyvybor.domain.UserFilters

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val dao = db.dao()
    private val prefs = app.getSharedPreferences("session", Context.MODE_PRIVATE)

    /** NONE — первый запуск, GUEST — без сохранения истории, USER — локальный профиль. */
    var sessionMode by mutableStateOf(
        runCatching { SessionMode.valueOf(prefs.getString("mode", null) ?: "NONE") }
            .getOrDefault(SessionMode.NONE)
    )
        private set

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    val products: StateFlow<List<Product>> = dao.observeProducts().state(emptyList())
    val additives: StateFlow<Map<String, EAdditive>> =
        dao.observeAdditives().map { l -> l.associateBy { it.eCode } }.state(emptyMap())
    val profile: StateFlow<UserProfile?> = dao.observeProfile().state(null)
    val profileAllergens: StateFlow<Set<Allergen>> =
        dao.observeAllergens().map { l -> l.mapNotNull { Allergen.fromCode(it) }.toSet() }.state(emptySet())
    val history: StateFlow<List<ScanHistory>> = dao.observeHistory().state(emptyList())
    val favorites: StateFlow<Set<Long>> =
        dao.observeFavorites().map { l -> l.map { it.productId }.toSet() }.state(emptySet())

    val filters: StateFlow<UserFilters> =
        combine(snapshotFlow { sessionMode }, profile, profileAllergens) { m, p, a ->
            if (m == SessionMode.USER && p != null) UserFilters(a, p.warnHighSugar, p.excludePalmOil)
            else UserFilters.GUEST
        }.state(UserFilters.GUEST)

    // ---- Черновик мастера настройки профиля (экраны «Шаг 1» и «Шаг 2») ----
    var draftAllergens by mutableStateOf(emptySet<Allergen>())
    var draftSugar by mutableStateOf(false)
    var draftPalm by mutableStateOf(false)
    var draftName by mutableStateOf("")
    var draftMode by mutableStateOf("SELF")
    var draftConsent by mutableStateOf(false)

    val firebaseService = ru.bezopasnyvybor.data.FirebaseService.getInstance(app)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { SeedData.seedIfEmpty(dao) }
                .onFailure { firebaseService.recordException(it) }
        }
        firebaseService.signInAnonymously { success, uid ->
            if (success) {
                firebaseService.log("Firebase Auth initialized for user: $uid")
            }
        }
    }

    private fun setMode(m: SessionMode) {
        sessionMode = m
        prefs.edit().putString("mode", m.name).apply()
        firebaseService.logScreenView("Mode_$m")
    }

    fun startGuest() {
        setMode(SessionMode.GUEST)
        firebaseService.logCompleteOnboarding("GUEST", 0)
    }

    fun resetDraft() {
        draftAllergens = emptySet(); draftSugar = false; draftPalm = false
        draftName = ""; draftMode = "SELF"; draftConsent = false
    }

    fun completeOnboarding(onDone: () -> Unit) {
        if (draftName.isBlank() || !draftConsent) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    db.withTransaction {
                        dao.saveProfile(
                            UserProfile(1, draftName.trim(), draftMode, draftSugar, draftPalm, System.currentTimeMillis())
                        )
                        dao.clearAllergens()
                        dao.insertAllergens(draftAllergens.map { ProfileAllergen(it.code) })
                    }
                }.onFailure { firebaseService.recordException(it) }
            }
            setMode(SessionMode.USER)
            firebaseService.logCompleteOnboarding(draftMode, draftAllergens.size)
            onDone()
        }
    }

    // ---- Редактирование профиля на вкладке «Профиль» ----
    private fun editProfile(transform: (UserProfile) -> UserProfile) {
        val current = profile.value ?: return
        viewModelScope.launch(Dispatchers.IO) { dao.saveProfile(transform(current)) }
    }

    fun toggleAllergen(a: Allergen) {
        viewModelScope.launch(Dispatchers.IO) {
            if (a in profileAllergens.value) dao.removeAllergen(a.code)
            else dao.insertAllergens(listOf(ProfileAllergen(a.code)))
        }
    }
    fun setSugar(v: Boolean) = editProfile { it.copy(warnHighSugar = v) }
    fun setPalm(v: Boolean) = editProfile { it.copy(excludePalmOil = v) }
    fun setName(v: String) = editProfile { it.copy(displayName = v.take(40)) }
    fun setShoppingMode(v: String) = editProfile { it.copy(shoppingMode = v) }

    // ---- Каталог ----
    suspend fun findByBarcode(code: String): Product? = withContext(Dispatchers.IO) {
        val product = dao.productByBarcode(code)
        firebaseService.logScanBarcode(code, product?.name)
        product
    }
    suspend fun productById(id: Long): Product? = withContext(Dispatchers.IO) {
        val product = dao.productById(id)
        product?.let { firebaseService.logViewProduct(it.id, it.name) }
        product
    }

    // ---- История и избранное (только для режима USER) ----
    fun recordScan(p: Product) {
        if (sessionMode != SessionMode.USER) return
        val status = SafetyEvaluator.evaluate(p, filters.value, additives.value).status
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertScan(ScanHistory(productId = p.id, scannedAt = System.currentTimeMillis(), safetyStatus = status.name))
        }
    }

    fun toggleFavorite(productId: Long) {
        if (sessionMode != SessionMode.USER) return
        viewModelScope.launch(Dispatchers.IO) {
            if (productId in favorites.value) dao.removeFavorite(productId)
            else dao.addFavorite(Favorite(productId = productId, addedAt = System.currentTimeMillis()))
        }
    }

    /** Очищает журнал; избранное сохраняется. */
    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) { dao.clearHistory() }
    }
}


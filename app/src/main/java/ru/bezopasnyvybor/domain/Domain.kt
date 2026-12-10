package ru.bezopasnyvybor.domain

import ru.bezopasnyvybor.data.EAdditive
import ru.bezopasnyvybor.data.Product

enum class Allergen(val code: String, val title: String) {
    MILK("MILK", "Лактоза и молоко"),
    NUTS("NUTS", "Арахис и орехи"),
    GLUTEN("GLUTEN", "Глютен"),
    EGG("EGG", "Яйца"),
    FISH("FISH", "Рыба и морепродукты"),
    SOY("SOY", "Соя");

    companion object {
        fun fromCode(code: String): Allergen? = entries.firstOrNull { it.code == code }
    }
}

enum class SessionMode { NONE, GUEST, USER }

enum class SafetyStatus { GREEN, YELLOW, RED }

data class UserFilters(
    val allergens: Set<Allergen>,
    val warnHighSugar: Boolean,
    val excludePalmOil: Boolean
) {
    companion object {
        /** Стандартные фильтры гостя: персональных аллергенов нет. */
        val GUEST = UserFilters(emptySet(), warnHighSugar = true, excludePalmOil = false)
    }
}

data class Reason(val text: String, val level: SafetyStatus)

data class Evaluation(
    val status: SafetyStatus,
    val summary: String,
    val reasons: List<Reason>,
    val allergenMatches: List<Allergen>,
    val traceMatches: List<Allergen>,
    val otherAllergens: List<Allergen>,
    val additives: List<EAdditive>,
    val tracesUnknown: Boolean
)

fun String?.toCodes(): Set<String> =
    this?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

fun String?.toAllergens(): Set<Allergen> = toCodes().mapNotNull { Allergen.fromCode(it) }.toSet()

/** «Светофорная» оценка (US-3.1, US-3.2). Любой аллерген профиля (в составе или в следах) → строго красный. */
object SafetyEvaluator {
    private val E_REGEX = Regex("[EeЕе]\\s?(\\d{3,4})")

    const val SUGAR_LIMIT_G = 15.0
    const val FAT_LIMIT_G = 25.0

    fun extractECodes(text: String): List<String> =
        E_REGEX.findAll(text).map { "E" + it.groupValues[1] }.distinct().toList()

    fun evaluate(p: Product, f: UserFilters, additives: Map<String, EAdditive>): Evaluation {
        val productAllergens = p.allergens.toAllergens()
        val productTraces = p.traces.toAllergens()

        val direct = productAllergens.filter { it in f.allergens }
        val trace = productTraces.filter { it in f.allergens && it !in direct }
        val other = productAllergens.filter { it !in f.allergens }

        val foundAdditives = extractECodes(p.ingredientsText).mapNotNull { additives[it] }

        val reasons = mutableListOf<Reason>()
        direct.forEach { reasons += Reason("${it.title} (ваш аллерген)", SafetyStatus.RED) }
        trace.forEach { reasons += Reason("Возможны следы: ${it.title}", SafetyStatus.RED) }

        if (f.warnHighSugar && p.sugarG > SUGAR_LIMIT_G)
            reasons += Reason("Много сахара: ${fmt(p.sugarG)} г на 100 г", SafetyStatus.YELLOW)
        if (f.excludePalmOil && p.hasPalmOil)
            reasons += Reason("Пальмовое масло", SafetyStatus.YELLOW)
        if (p.fatG > FAT_LIMIT_G)
            reasons += Reason("Много жиров: ${fmt(p.fatG)} г на 100 г", SafetyStatus.YELLOW)
        foundAdditives.filter { it.riskLevel != "LOW" }
            .forEach { reasons += Reason("${it.eCode} ${it.title}", SafetyStatus.YELLOW) }

        val status = when {
            reasons.any { it.level == SafetyStatus.RED } -> SafetyStatus.RED
            reasons.isNotEmpty() -> SafetyStatus.YELLOW
            else -> SafetyStatus.GREEN
        }

        val summary = when (status) {
            SafetyStatus.RED -> buildList {
                if (direct.isNotEmpty()) add("Обнаружено: ${direct.joinToString { it.title.lowercase() }} — это отмечено в вашем профиле аллергий.")
                if (trace.isNotEmpty()) add("Возможны следы: ${trace.joinToString { it.title.lowercase() }}.")
                if (reasons.any { it.level == SafetyStatus.YELLOW }) add("Есть и другие замечания.")
            }.joinToString(" ")
            SafetyStatus.YELLOW -> "Аллергенов вашего профиля не найдено, но есть моменты, требующие внимания."
            SafetyStatus.GREEN -> "Не содержит аллергенов вашего профиля, сомнительных добавок и избытка сахара."
        }

        return Evaluation(
            status, summary, reasons, direct, trace, other, foundAdditives,
            tracesUnknown = p.traces == null
        )
    }

    fun fmt(d: Double): String = if (d % 1.0 == 0.0) d.toInt().toString() else String.format(java.util.Locale("ru", "RU"), "%.1f", d)
}

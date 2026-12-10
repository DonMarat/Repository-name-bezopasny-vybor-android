package ru.bezopasnyvybor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.bezopasnyvybor.AppViewModel
import ru.bezopasnyvybor.data.Product
import ru.bezopasnyvybor.domain.Evaluation
import ru.bezopasnyvybor.domain.SafetyEvaluator
import ru.bezopasnyvybor.domain.SafetyStatus
import ru.bezopasnyvybor.domain.SessionMode

/** Карточка товара: светофор, причины, дисклеймер (US-3.1–3.3). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductScreen(vm: AppViewModel, id: Long, record: Boolean, onBack: () -> Unit, onComposition: () -> Unit) {
    val product by produceState<Product?>(null, id) { value = vm.productById(id) }
    val filters by vm.filters.collectAsStateWithLifecycle()
    val additives by vm.additives.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()

    var recorded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(product) {
        val p = product
        if (p != null && record && !recorded) { recorded = true; vm.recordScan(p) }
    }

    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isFav = id in favorites
    val toggleFav = {
        if (vm.sessionMode != SessionMode.USER) {
            scope.launch { snack.showSnackbar("Настройте профиль, чтобы сохранять избранное") }
        } else vm.toggleFavorite(id)
    }

    Scaffold(
        containerColor = ScreenBg,
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = { Text("Карточка товара") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
                actions = {
                    IconButton(onClick = { toggleFav() }) {
                        Icon(if (isFav) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, "Избранное", tint = Teal)
                    }
                }
            )
        }
    ) { pad ->
        val p = product
        if (p == null) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val ev = remember(p, filters, additives) { SafetyEvaluator.evaluate(p, filters, additives) }

        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductHeader(p)
            // Три плитки-сводки
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val matches = (ev.allergenMatches + ev.traceMatches).distinct().size
                StatTile("Аллергены", if (matches == 0) "0 совп." else "$matches совп.", if (matches == 0) GreenFg else RedFg, Modifier.weight(1f))
                StatTile("Добавки E", if (ev.additives.isEmpty()) "нет" else ev.additives.joinToString(" ") { it.eCode }, Ink, Modifier.weight(1f))
                StatTile("Калории", "${p.kcal} ккал", Ink, Modifier.weight(1f))
            }
            StatusBanner(ev)
            if (ev.otherAllergens.isNotEmpty()) {
                Text(
                    "Также содержит (не из вашего профиля): ${ev.otherAllergens.joinToString { it.title.lowercase() }}",
                    style = MaterialTheme.typography.bodySmall, color = Muted
                )
            }
            WhiteCard {
                Column(Modifier.padding(14.dp)) {
                    Text("Ваш фильтр рисков", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    val text = if (vm.sessionMode == SessionMode.USER && profile != null) {
                        val names = filters.allergens.joinToString { it.title }
                        "Профиль «${profile!!.displayName}»: " + (if (names.isEmpty()) "аллергены не выбраны" else names)
                    } else "Гостевой режим: персональные аллергены не учитываются"
                    Text(text, style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
            BigButton("Подробный разбор состава и Е-кодов  →", onComposition)
            OutlinedButton(
                onClick = { toggleFav() },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(if (isFav) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null)
                Spacer(Modifier.width(8.dp))
                Text(if (isFav) "В избранном" else "Сохранить в избранное")
            }
            Disclaimer()
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun Disclaimer() {
    Text(
        DISCLAIMER,
        style = MaterialTheme.typography.bodySmall, color = Muted,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFE6EEEB)).padding(12.dp)
    )
}

@Composable
private fun ProductHeader(p: Product) {
    WhiteCard {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductThumb(p, 72.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("${p.brand} • ${p.weightG} г", style = MaterialTheme.typography.labelMedium, color = Teal, fontWeight = FontWeight.Bold)
                Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Штрихкод: ${p.barcodeEan}", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, valueColor: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
        Spacer(Modifier.height(2.dp))
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusBanner(ev: Evaluation) {
    val s = ev.status
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(s.bg()).padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(s.icon(), null, tint = s.fg(), modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Text(s.headline(), color = s.fg(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        Text(ev.summary, color = s.fg())
        if (ev.reasons.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ev.reasons.forEach { r ->
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.75f)).padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(r.level.icon(), null, tint = r.level.fg(), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(r.text, color = r.level.fg(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text("0 рисков для вашего профиля", color = s.fg(), fontWeight = FontWeight.SemiBold)
        }
        if (ev.tracesUnknown) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Данных о следах аллергенов для этого товара нет — сверьте состав с упаковкой.",
                color = s.fg(), style = MaterialTheme.typography.bodySmall
            )
        }
        if (s == SafetyStatus.RED) {
            Spacer(Modifier.height(10.dp))
            Text("Рекомендуем воздержаться от употребления", color = s.fg(), fontWeight = FontWeight.Bold)
        }
    }
}

/** Полный состав, расшифровка Е-кодов и КБЖУ (US-3.4, US-3.5). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompositionScreen(vm: AppViewModel, id: Long, onBack: () -> Unit) {
    val product by produceState<Product?>(null, id) { value = vm.productById(id) }
    val filters by vm.filters.collectAsStateWithLifecycle()
    val additives by vm.additives.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            TopAppBar(
                title = { Text("Разбор состава и добавок") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }
            )
        }
    ) { pad ->
        val p = product
        if (p == null) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val ev = remember(p, filters, additives) { SafetyEvaluator.evaluate(p, filters, additives) }

        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WhiteCard {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProductThumb(p, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, fontWeight = FontWeight.Bold)
                        Text(p.brand, style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    StatusPill(ev.status, ev.status.shortLabel())
                }
            }

            WhiteCard {
                Column(Modifier.padding(14.dp)) {
                    Text("Полный состав по маркировке", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        p.ingredientsText,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F5F3)).padding(12.dp)
                    )
                }
            }

            if (ev.additives.isNotEmpty()) {
                Text("Пищевые добавки (Е-коды): найдено ${ev.additives.size}", fontWeight = FontWeight.Bold)
                ev.additives.forEach { a ->
                    val level = when (a.riskLevel) {
                        "LOW" -> SafetyStatus.GREEN; "MEDIUM" -> SafetyStatus.YELLOW; else -> SafetyStatus.RED
                    }
                    WhiteCard {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(a.eCode, fontWeight = FontWeight.Bold, color = Teal, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.width(10.dp))
                                Text(a.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    level,
                                    when (level) {
                                        SafetyStatus.GREEN -> "Безопасно"; SafetyStatus.YELLOW -> "Внимание"; SafetyStatus.RED -> "Осторожно"
                                    }
                                )
                                Text(
                                    a.origin, style = MaterialTheme.typography.labelMedium, color = Muted,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFEDF2F0)).padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(a.description, style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                    }
                }
            }

            Text("Пищевая ценность на 100 г", fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NutriTile("Калории", "${p.kcal}", "ккал", null, Modifier.weight(1f))
                NutriTile("Сахар", SafetyEvaluator.fmt(p.sugarG), "г",
                    when { p.sugarG > 15 -> "Высокий" to YellowFg; p.sugarG > 5 -> "Умеренно" to Muted; else -> "Низкий" to GreenFg },
                    Modifier.weight(1f))
                NutriTile("Жиры", SafetyEvaluator.fmt(p.fatG), "г",
                    when { p.fatG > 25 -> "Высокий" to YellowFg; p.fatG > 10 -> "Умеренно" to Muted; else -> "Низкий" to GreenFg },
                    Modifier.weight(1f))
                NutriTile("Белок", SafetyEvaluator.fmt(p.proteinG), "г", null, Modifier.weight(1f))
            }
            Disclaimer()
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun NutriTile(label: String, value: String, unit: String, level: Pair<String, Color>?, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Text(unit, style = MaterialTheme.typography.labelSmall, color = Muted)
        if (level != null) Text(level.first, color = level.second, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall)
    }
}

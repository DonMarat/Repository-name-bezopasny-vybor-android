package ru.bezopasnyvybor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.bezopasnyvybor.AppViewModel
import ru.bezopasnyvybor.domain.SafetyEvaluator
import ru.bezopasnyvybor.domain.SafetyStatus
import ru.bezopasnyvybor.domain.SessionMode

private enum class HistoryFilter(val label: String) {
    ALL("Все"), DANGER("Только опасные"), SAFE("Только безопасные")
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        trailingIcon = { if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, "Очистить") } },
        singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
    )
}

/** История сканирований (US-4.1): фильтры по статусу, поиск, очистка. */
@Composable
fun HistoryScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onScan: () -> Unit, onSetup: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("История сканирований", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (vm.sessionMode != SessionMode.USER) {
            GuestPrompt("История доступна в профиле", onSetup)
            return@Column
        }
        val history by vm.history.collectAsStateWithLifecycle()
        val products by vm.products.collectAsStateWithLifecycle()
        val favorites by vm.favorites.collectAsStateWithLifecycle()
        var query by remember { mutableStateOf("") }
        var filter by remember { mutableStateOf(HistoryFilter.ALL) }
        var confirmClear by remember { mutableStateOf(false) }

        val byId = remember(products) { products.associateBy { it.id } }
        val shown = remember(history, byId, query, filter) {
            history.filter { h ->
                val p = byId[h.productId] ?: return@filter false
                val st = SafetyStatus.valueOf(h.safetyStatus)
                (query.isBlank() || p.name.matchesQuery(query)) &&
                    when (filter) {
                        HistoryFilter.ALL -> true
                        HistoryFilter.DANGER -> st == SafetyStatus.RED
                        HistoryFilter.SAFE -> st == SafetyStatus.GREEN
                    }
            }
        }

        SearchField(query, { query = it }, "Поиск по отсканированным…")
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryFilter.entries.forEach { f ->
                FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) })
            }
        }

        if (history.isEmpty()) {
            EmptyState("🔍", "История пуста", "Отсканируйте первый товар — он появится здесь.", "Перейти к сканеру", onScan)
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown, key = { it.id }) { h ->
                    val p = byId.getValue(h.productId)
                    val st = SafetyStatus.valueOf(h.safetyStatus)
                    WhiteCard(Modifier.clickable { onOpen(p.id) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ProductThumb(p)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text(formatWhen(h.scannedAt), style = MaterialTheme.typography.bodySmall, color = Muted)
                                Spacer(Modifier.height(4.dp))
                                StatusPill(st, st.shortLabel())
                            }
                            IconButton(onClick = { vm.toggleFavorite(p.id) }) {
                                Icon(
                                    if (p.id in favorites) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    "Избранное", tint = Teal
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Delete, null, tint = RedFg)
                        Spacer(Modifier.width(8.dp))
                        Text("Очистить историю", color = RedFg)
                    }
                }
            }
        }

        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text("Очистить историю?") },
                text = { Text("Записи журнала будут удалены. Избранное сохранится.") },
                confirmButton = { TextButton(onClick = { vm.clearHistory(); confirmClear = false }) { Text("Очистить") } },
                dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Отмена") } }
            )
        }
    }
}

/** Избранное (US-4.2). */
@Composable
fun FavoritesScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onScan: () -> Unit, onSetup: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Избранное", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (vm.sessionMode != SessionMode.USER) {
            GuestPrompt("Избранное доступно в профиле", onSetup)
            return@Column
        }
        val products by vm.products.collectAsStateWithLifecycle()
        val favIds by vm.favorites.collectAsStateWithLifecycle()
        val filters by vm.filters.collectAsStateWithLifecycle()
        val additives by vm.additives.collectAsStateWithLifecycle()
        var query by remember { mutableStateOf("") }

        val shown = remember(products, favIds, query) {
            products.filter { it.id in favIds && (query.isBlank() || it.name.matchesQuery(query)) }
        }

        if (favIds.isEmpty()) {
            EmptyState("🔖", "Пока пусто", "Сохраняйте подходящие товары закладкой на карточке продукта.", "Перейти к сканеру", onScan)
        } else {
            SearchField(query, { query = it }, "Искать в безопасных продуктах…")
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown, key = { it.id }) { p ->
                    val ev = SafetyEvaluator.evaluate(p, filters, additives)
                    WhiteCard(Modifier.clickable { onOpen(p.id) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ProductThumb(p)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${p.brand} • ${p.weightG} г", style = MaterialTheme.typography.labelSmall, color = Muted)
                                Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                StatusPill(ev.status, ev.status.shortLabel())
                            }
                            IconButton(onClick = { vm.toggleFavorite(p.id) }) {
                                Icon(Icons.Filled.Bookmark, "Убрать из избранного", tint = Teal)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Профиль: просмотр и правка фильтров на лету. */
@Composable
fun ProfileScreen(vm: AppViewModel, onSetup: () -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val allergens by vm.profileAllergens.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Профиль", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        val p = profile
        if (vm.sessionMode != SessionMode.USER || p == null) {
            GuestPrompt("Вы используете гостевой режим", onSetup)
        } else {
            WhiteCard {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(Mint),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(p.displayName.take(2).uppercase(), fontWeight = FontWeight.Bold, color = TealDark)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(p.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${history.size} проверок • ${favorites.size} в избранном",
                            style = MaterialTheme.typography.bodySmall, color = Muted
                        )
                    }
                }
            }
            var nameField by rememberSaveable { mutableStateOf(p.displayName) }
            OutlinedTextField(
                value = nameField,
                onValueChange = { nameField = it.take(40); vm.setName(nameField) },
                label = { Text("Ваше имя") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
            )
            Text("Аллергены и непереносимости", fontWeight = FontWeight.Bold)
            AllergenChips(allergens) { vm.toggleAllergen(it) }
            SwitchRow("Предупреждать об избытке сахара", "Больше 15 г на 100 г", p.warnHighSugar) { vm.setSugar(it) }
            SwitchRow("Исключать пальмовое масло", "Пальмовое масло и гидрогенизированные жиры", p.excludePalmOil) { vm.setPalm(it) }
            Text("Режим покупок", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = p.shoppingMode == "SELF", onClick = { vm.setShoppingMode("SELF") }, label = { Text("Только для себя") })
                FilterChip(selected = p.shoppingMode == "FAMILY", onClick = { vm.setShoppingMode("FAMILY") }, label = { Text("Для семьи и детей") })
            }
        }
        Disclaimer()
        val fbUid = vm.firebaseService.currentUserId
        val fbStatus = if (fbUid != null) "Firebase Auth: Анонимный аккаунт (${fbUid.take(8)}...)" else "Firebase Auth: Локальный режим"
        Text(fbStatus, style = MaterialTheme.typography.labelSmall, color = TealDark, modifier = Modifier.fillMaxWidth())
        Text("Безопасный Выбор • Релиз 1.0 (MVP)", style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.fillMaxWidth())
    }
}



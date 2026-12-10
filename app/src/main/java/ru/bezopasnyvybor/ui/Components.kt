package ru.bezopasnyvybor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.bezopasnyvybor.domain.Allergen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val DISCLAIMER =
    "Внимание: Оценка носит исключительно ознакомительный характер и не является медицинской " +
        "рекомендацией. Всегда сверяйте состав на физической упаковке."

@Composable
fun WhiteCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) { content() }
}

@Composable
fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp)
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllergenChips(selected: Set<Allergen>, onToggle: (Allergen) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Allergen.entries.forEach { a ->
            val on = a in selected
            FilterChip(
                selected = on,
                onClick = { onToggle(a) },
                label = { Text(a.title) },
                leadingIcon = {
                    Icon(if (on) Icons.Filled.Check else Icons.Filled.Add, null, Modifier.size(18.dp))
                }
            )
        }
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    WhiteCard {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

/** Заглушка для гостя на вкладках «История», «Избранное» и «Профиль». */
@Composable
fun GuestPrompt(title: String, onSetup: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.Person, null, tint = Teal, modifier = Modifier.size(56.dp).background(Mint, RoundedCornerShape(28.dp)).padding(12.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "В гостевом режиме история и избранное не сохраняются. Настройте профиль, чтобы получать персональные предупреждения.",
            textAlign = TextAlign.Center, color = Muted
        )
        Spacer(Modifier.height(20.dp))
        BigButton("Настроить профиль", onSetup)
    }
}

@Composable
fun EmptyState(emoji: String, title: String, text: String, buttonText: String? = null, onClick: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(text, color = Muted, textAlign = TextAlign.Center)
        if (buttonText != null) {
            Spacer(Modifier.height(16.dp))
            BigButton(buttonText, onClick)
        }
    }
}

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val dateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun formatWhen(ts: Long): String {
    val dt = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val day = dt.toLocalDate()
    return when (day) {
        today -> "Сегодня, ${dt.format(timeFmt)}"
        today.minusDays(1) -> "Вчера, ${dt.format(timeFmt)}"
        else -> "${dt.format(dateFmt)}, ${dt.format(timeFmt)}"
    }
}

/** Ключ для поиска по-русски: регистр не важен, «ё» = «е». */
fun String.searchKey(): String = lowercase(java.util.Locale("ru", "RU")).replace('ё', 'е')

fun String.matchesQuery(query: String): Boolean = searchKey().contains(query.trim().searchKey())

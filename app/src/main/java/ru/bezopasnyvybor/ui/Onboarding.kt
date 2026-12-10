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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.bezopasnyvybor.AppViewModel

@Composable
fun WelcomeScreen(onStart: () -> Unit, onGuest: () -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFE6F6F0), Color.White)))
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            "УМНЫЙ ГИД ПО ПОКУПКАМ • РЕЛИЗ 1.0 (MVP)",
            style = MaterialTheme.typography.labelSmall, color = Teal, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFDDEDE8)).padding(horizontal = 12.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(28.dp))
        Icon(
            Icons.Filled.Shield, null, tint = Color.White,
            modifier = Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(Teal).padding(22.dp)
        )
        Spacer(Modifier.height(20.dp))
        Text("Безопасный Выбор", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Мгновенная проверка состава и аллергенов в продуктах питания по штрихкоду",
            textAlign = TextAlign.Center, color = Muted
        )
        Spacer(Modifier.height(24.dp))
        FeatureCard(Icons.Filled.Traffic, "Светофорная оценка", "Оценка безопасности продуктов за 3 секунды", Color(0xFFC8F4D2))
        Spacer(Modifier.height(10.dp))
        FeatureCard(Icons.Filled.Person, "Персональный профиль", "Персональный учёт ваших аллергенов и индивидуальных диет", Color(0xFFC4EFE8))
        Spacer(Modifier.height(10.dp))
        FeatureCard(Icons.Filled.Science, "Понятные Е-добавки", "Расшифровка сложных Е-добавок простым языком", Color(0xFFFFDFC8))
        Spacer(Modifier.height(24.dp))
        BigButton("Начать настройку профиля  →", onStart)
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onGuest) { Text("Продолжить как гость (без сохранения истории)") }
        Text(
            "Нажимая «Начать», вы соглашаетесь с политикой конфиденциальности. Данные хранятся только на вашем устройстве.",
            style = MaterialTheme.typography.bodySmall, color = Muted, textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FeatureCard(icon: ImageVector, title: String, text: String, tint: Color) {
    WhiteCard {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = TealDark, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(tint).padding(12.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold)
                Text(text, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

/** Шаг 1 из 2: аллергены и ограничения рациона (US-1.2, US-1.3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingStep1(vm: AppViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            TopAppBar(
                title = { Text("Настройка аллергенов") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }
            )
        },
        bottomBar = {
            Box(Modifier.navigationBarsPadding().padding(16.dp)) {
                BigButton("Далее: Личные данные (Шаг 2)  →", onNext)
            }
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StepHeader("Шаг 1 из 2: Защита рациона", "50%", 0.5f)
            WhiteCard {
                Column(Modifier.padding(16.dp)) {
                    Text("Настройте ваш профиль", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Отметьте аллергены и ограничения, чтобы приложение мгновенно предупреждало об опасных ингредиентах при сканировании.",
                        style = MaterialTheme.typography.bodySmall, color = Muted
                    )
                }
            }
            WhiteCard {
                Column(Modifier.padding(16.dp)) {
                    Text("Аллергены и непереносимости (выбрано: ${vm.draftAllergens.size})", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text("Нажмите на карточку, чтобы добавить аллерген в персональный фильтр", style = MaterialTheme.typography.bodySmall, color = Muted)
                    Spacer(Modifier.height(10.dp))
                    AllergenChips(vm.draftAllergens) { a ->
                        vm.draftAllergens = if (a in vm.draftAllergens) vm.draftAllergens - a else vm.draftAllergens + a
                    }
                }
            }
            Text("Персональные ограничения", fontWeight = FontWeight.Bold)
            SwitchRow(
                "Предупреждать об избытке сахара",
                "Выделит продукты с высоким содержанием сахара (>15 г на 100 г).",
                vm.draftSugar
            ) { vm.draftSugar = it }
            SwitchRow(
                "Исключать пальмовое масло",
                "Отметит продукты с пальмовым маслом и гидрогенизированными жирами.",
                vm.draftPalm
            ) { vm.draftPalm = it }
            Text(
                "Вы всегда сможете изменить список аллергенов и ограничений в разделе «Профиль».",
                style = MaterialTheme.typography.bodySmall, color = Muted
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Шаг 2 из 2: имя, режим покупок, согласие по 152-ФЗ (US-1.1). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingStep2(vm: AppViewModel, onBack: () -> Unit, onFinish: () -> Unit) {
    val canFinish = vm.draftName.isNotBlank() && vm.draftConsent
    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            TopAppBar(
                title = { Text("Настройка профиля") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }
            )
        },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                BigButton("Завершить и перейти к покупкам", onFinish, enabled = canFinish)
                if (!canFinish) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Укажите имя и подтвердите согласие на обработку данных (152-ФЗ).",
                        style = MaterialTheme.typography.bodySmall, color = Muted, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StepHeader("Шаг 2 из 2: Данные и семья", "100%", 1f)
            Text("Как к вам обращаться?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Эти данные помогут персонализировать предупреждения.", color = Muted)
            OutlinedTextField(
                value = vm.draftName,
                onValueChange = { vm.draftName = it.take(40) },
                label = { Text("Ваше имя") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Text("Основной режим покупок", fontWeight = FontWeight.Bold)
            ModeOption("FAMILY", "Покупаю для семьи и детей",
                "Активирует расширенные проверки на детские консерванты, добавки и критические аллергены.", vm)
            ModeOption("SELF", "Покупаю только для себя",
                "Персональный рацион с упором на выбранные вами непереносимости.", vm)
            WhiteCard {
                Row(
                    Modifier.clickable { vm.draftConsent = !vm.draftConsent }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = vm.draftConsent, onCheckedChange = { vm.draftConsent = it })
                    Text(
                        "Согласен на обработку обезличенных данных о диетах и пищевых предпочтениях в соответствии с 152-ФЗ",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ModeOption(value: String, title: String, text: String, vm: AppViewModel) {
    val selected = vm.draftMode == value
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (selected) GreenBg else Color.White)
            .clickable { vm.draftMode = value }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = { vm.draftMode = value })
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
private fun StepHeader(label: String, percent: String, progress: Float) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Teal, fontWeight = FontWeight.Bold)
            Text(percent, style = MaterialTheme.typography.labelMedium, color = Muted)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)))
    }
}

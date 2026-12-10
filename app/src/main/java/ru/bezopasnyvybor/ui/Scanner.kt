package ru.bezopasnyvybor.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import ru.bezopasnyvybor.AppViewModel
import ru.bezopasnyvybor.domain.SafetyEvaluator
import ru.bezopasnyvybor.domain.SafetyStatus
import java.util.concurrent.Executors

private val ScanBg = Color(0xFF111B19)
private val ScanAccent = Color(0xFF4DE0C0)

/** Главный экран «Сканер»: живая камера EAN-13/EAN-8 + кнопка ручного ввода (US-2.1). */
@Composable
fun ScannerScreen(onProduct: (Long) -> Unit, onNotFound: (String) -> Unit, onManual: () -> Unit, vm: AppViewModel) {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    var torch by remember { mutableStateOf(false) }
    var zoom2 by remember { mutableStateOf(false) }
    var detected by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(detected) {
        val code = detected ?: return@LaunchedEffect
        delay(700) // показываем плашку «Штрихкод зафиксирован»
        val p = vm.findByBarcode(code)
        if (p != null) onProduct(p.id) else onNotFound(code)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Сканер продуктов", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(28.dp)).background(ScanBg)
        ) {
            if (granted) {
                CameraPreview(
                    torch = torch, zoom2 = zoom2,
                    onDetected = { if (detected == null) detected = it },
                    modifier = Modifier.fillMaxSize()
                )
                ScanFrame(Modifier.align(Alignment.Center).fillMaxWidth(0.75f).aspectRatio(1.6f))
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { torch = !torch }) {
                        Icon(if (torch) Icons.Filled.FlashOn else Icons.Filled.FlashOff, "Фонарик", tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Автофокус активен • EAN-13 / EAN-8", color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x66000000)).padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (detected != null) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xE60B3F38)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, null, tint = ScanAccent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Штрихкод зафиксирован", color = Color.White, fontWeight = FontWeight.Bold)
                                Text("$detected • Анализ рисков…", color = Color(0xFFB9E8DC), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(Color(0x66000000)).padding(4.dp),
                        ) {
                            ZoomChip("1x", !zoom2) { zoom2 = false }
                            ZoomChip("2x", zoom2) { zoom2 = true }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Наведите камеру на штрихкод товара", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                PermissionStub(onManual = onManual) {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onManual,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Filled.Keyboard, null)
            Spacer(Modifier.width(8.dp))
            Text("Ввести штрихкод вручную")
        }
    }
}

@Composable
private fun ZoomChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        color = if (selected) Color.Black else Color.White,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

/** Исключение 6.1И2: нет доступа к камере. */
@Composable
private fun PermissionStub(onManual: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("📷", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text("Нет доступа к камере", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Разрешите доступ к камере в настройках Android, чтобы сканировать штрихкоды.",
            color = Color(0xFFB9C7C3), textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onSettings) { Text("Открыть настройки") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onManual) { Text("Ввести штрихкод вручную", color = Color.White) }
    }
}

@Composable
private fun ScanFrame(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val len = 36.dp.toPx()
        val sw = 5.dp.toPx()
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            drawLine(ScanAccent, Offset(x, y), Offset(x + dx * len, y), sw, StrokeCap.Round)
            drawLine(ScanAccent, Offset(x, y), Offset(x, y + dy * len), sw, StrokeCap.Round)
        }
        corner(0f, 0f, 1f, 1f); corner(w, 0f, -1f, 1f)
        corner(0f, h, 1f, -1f); corner(w, h, -1f, -1f)
    }
}

/** CameraX + ML Kit Barcode (EAN-13 / EAN-8). */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraPreview(torch: Boolean, zoom2: Boolean, onDetected: (String) -> Unit, modifier: Modifier) {
    val owner = LocalLifecycleOwner.current
    var camera by remember { mutableStateOf<Camera?>(null) }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8)
                .build()
        )
    }
    val callback by rememberUpdatedState(onDetected)

    DisposableEffect(Unit) {
        onDispose {
            provider?.unbindAll()
            executor.shutdown()
            scanner.close()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { c ->
            val previewView = PreviewView(c).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
            val future = ProcessCameraProvider.getInstance(c)
            future.addListener({
                val cp = future.get()
                provider = cp
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { proxy ->
                    val media = proxy.image
                    if (media == null) {
                        proxy.close()
                    } else {
                        val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                        scanner.process(image)
                            .addOnSuccessListener { list ->
                                list.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.let { callback(it) }
                            }
                            .addOnCompleteListener { proxy.close() }
                    }
                }
                cp.unbindAll()
                camera = cp.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            }, ContextCompat.getMainExecutor(c))
            previewView
        }
    )
    LaunchedEffect(camera, torch) { camera?.cameraControl?.enableTorch(torch) }
    LaunchedEffect(camera, zoom2) { camera?.cameraControl?.setZoomRatio(if (zoom2) 2f else 1f) }
}

/** Резервный ручной поиск по цифрам штрихкода или по названию (US-2.2). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSearchScreen(vm: AppViewModel, onBack: () -> Unit, onProduct: (Long) -> Unit, onNotFound: (String) -> Unit) {
    val products by vm.products.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val additives by vm.additives.collectAsStateWithLifecycle()

    var byDigits by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    val results = remember(query, byDigits, products) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else if (byDigits) products.filter { it.barcodeEan.contains(q) }
        else products.filter { it.name.matchesQuery(q) || it.brand.matchesQuery(q) }
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            TopAppBar(
                title = { Text("Поиск и ручной ввод") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { v -> query = if (byDigits) v.filter { it.isDigit() }.take(13) else v.take(60) },
                placeholder = { Text(if (byDigits) "Цифры штрихкода (EAN-13 / EAN-8)" else "Название или бренд") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Очистить") }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (byDigits) KeyboardType.Number else KeyboardType.Text,
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(onSearch = {
                    if (byDigits && results.isEmpty() && (query.length == 8 || query.length == 13)) onNotFound(query)
                }),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(0xFFE3ECE9)).padding(4.dp)) {
                ModeTab("По названию товара", !byDigits, Modifier.weight(1f)) { byDigits = false; query = "" }
                ModeTab("# По цифрам (EAN-13)", byDigits, Modifier.weight(1f)) { byDigits = true; query = "" }
            }
            Spacer(Modifier.height(14.dp))
            when {
                query.isBlank() -> Text(
                    if (byDigits) "Введите 8 или 13 цифр с упаковки." else "Начните вводить название товара.",
                    color = Muted
                )
                results.isEmpty() -> Text(
                    if (byDigits && (query.length == 8 || query.length == 13))
                        "В каталоге нет такого штрихкода. Нажмите «Поиск» на клавиатуре."
                    else "Совпадений в каталоге нет.",
                    color = Muted
                )
                else -> {
                    Text("Найденные совпадения: ${results.size}", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(results, key = { it.id }) { p ->
                            val ev = SafetyEvaluator.evaluate(p, filters, additives)
                            WhiteCard(Modifier.clickable { onProduct(p.id) }) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ProductThumb(p)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                        Text("Штрихкод: ${p.barcodeEan}", style = MaterialTheme.typography.bodySmall, color = Muted)
                                        Spacer(Modifier.height(4.dp))
                                        val label = when (ev.status) {
                                            SafetyStatus.RED -> "Риск аллергенов: " +
                                                (ev.allergenMatches + ev.traceMatches).distinct().joinToString { it.title }
                                            SafetyStatus.YELLOW -> "Требует внимания"
                                            SafetyStatus.GREEN -> "0 критических рисков"
                                        }
                                        StatusPill(ev.status, label)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Teal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTab(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Teal else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) Color.White else Ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
    }
}

/** Исключение 6.1И1: штрихкод отсутствует в каталоге. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotFoundScreen(barcode: String, onBack: () -> Unit, onManual: () -> Unit, onScan: () -> Unit) {
    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            TopAppBar(
                title = { Text("Товар не найден") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } }
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text("📦", style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(16.dp))
            Text(
                "Штрихкод: $barcode", fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFE3ECE9)).padding(horizontal = 14.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text("Штрихкод пока не найден в базе", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Этого продукта ещё нет в нашем каталоге проверенных товаров. Попробуйте найти товар по названию вручную.",
                color = Muted, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
            BigButton("Найти товар по названию вручную", onManual)
            Spacer(Modifier.height(8.dp))
            TextButtonWide("Вернуться к сканированию", onScan)
        }
    }
}

@Composable
private fun TextButtonWide(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text(text) }
}

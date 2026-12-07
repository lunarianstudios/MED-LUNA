package com.ilachatirlatici.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilachatirlatici.app.AlarmScheduler
import com.ilachatirlatici.app.MedViewModel
import com.ilachatirlatici.app.Medication
import com.ilachatirlatici.app.Notifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TR = Locale.forLanguageTag("tr")
private val DayShort = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
private fun daysText(d: Set<Int>) =
    if (d.size == 7) "Her gün" else d.sorted().joinToString(" · ") { DayShort[it - 1] }
private fun timeText(h: Int, m: Int) = "%02d:%02d".format(h, m)

// ───────────────────────── Kök ─────────────────────────

@Composable
fun MedApp(vm: MedViewModel) {
    var splash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(1700); splash = false }
    Crossfade(targetState = splash, animationSpec = tween(650), label = "root") { s ->
        if (s) SplashScreen() else HomeScreen(vm)
    }
}

@Composable
fun SplashScreen() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val scale by animateFloatAsState(
        if (started) 1f else 0.3f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "scale"
    )
    val alpha by animateFloatAsState(if (started) 1f else 0f, tween(900), label = "alpha")
        val inf = rememberInfiniteTransition(label = "pulse")
    val ring by inf.animateFloat(
        initialValue = 1f, targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Restart), label = "ring"
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF004D40), Color(0xFF00897B), Color(0xFF26A69A)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(110.dp).scale(ring)
                        .background(Color.White.copy(alpha = (1.6f - ring) * 0.35f), CircleShape)
                )
                Box(
                    Modifier.size(110.dp).scale(scale)
                        .background(Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Medication, null,
                        tint = Color(0xFF00897B),
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "MediLuna", color = Color.White.copy(alpha = alpha),
                fontSize = 28.sp, fontWeight = FontWeight.Bold
            )
            Text(
                "İlacın ayında, sağlığın yanında", color = Color.White.copy(alpha = alpha * 0.8f),
                fontSize = 14.sp
            )
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🌙", fontSize = 22.sp, modifier = Modifier.padding(bottom = 2.dp))
            Text(
                "LUNARIAN STUDIOS", color = Color.White.copy(alpha = alpha * 0.9f),
                fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp
            )
        }
    }
}

// ───────────────────────── Ana ekran ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: MedViewModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Medication?>(null) }
    var toDelete by remember { mutableStateOf<Medication?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val today = LocalDate.now().dayOfWeek.value
    val todays = vm.meds.filter { it.enabled && today in it.days }.sortedBy { it.hour * 60 + it.minute }
    val others = vm.meds.filter { m -> todays.none { it.id == m.id } }.sortedBy { it.hour * 60 + it.minute }
    val takenCount = todays.count { it.id in vm.takenToday }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar, Modifier.navigationBarsPadding()) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; sheetOpen = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("İlaç Ekle", fontWeight = FontWeight.SemiBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(bottom = 140.dp)
        ) {
            item { Header(takenCount, todays.size) { Notifier.showTest(ctx) } }

            if (!vm.exactAlarmOk) item {
                ExactAlarmBanner {
                    if (Build.VERSION.SDK_INT >= 31) {
                        ctx.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                        )
                    }
                }
            }

            if (vm.meds.isEmpty()) item { EmptyState() }

            if (todays.isNotEmpty()) {
                item { SectionTitle("Bugünün programı") }
                itemsIndexed(todays, key = { _, m -> m.id }) { i, m ->
                    Box(Modifier.animateItem().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Staggered(i) {
                            MedCard(
                                m, taken = m.id in vm.takenToday, showCheck = true,
                                onToggleTaken = { vm.toggleTaken(m.id) },
                                onSwitch = { vm.setEnabled(m, it) },
                                onClick = { editing = m; sheetOpen = true }
                            )
                        }
                    }
                }
            }
            if (others.isNotEmpty()) {
                item { SectionTitle("Diğer ilaçlar") }
                itemsIndexed(others, key = { _, m -> m.id }) { i, m ->
                    Box(Modifier.animateItem().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Staggered(i) {
                            MedCard(
                                m, taken = false, showCheck = false,
                                onToggleTaken = {},
                                onSwitch = { vm.setEnabled(m, it) },
                                onClick = { editing = m; sheetOpen = true }
                            )
                        }
                    }
                }
            }

            item { BrandFooter() }
        }
    }

    if (sheetOpen) {
        MedSheet(
            initial = editing,
            onDismiss = { sheetOpen = false },
            onSave = { m ->
                val saved = vm.save(m)
                val next = AlarmScheduler.nextTrigger(saved)
                scope.launch {
                    snackbar.showSnackbar(
                        if (next != null)
                            "⏰ Sonraki hatırlatma: " + next.format(DateTimeFormatter.ofPattern("EEEE HH:mm", TR))
                        else "Hatırlatma kapalı"
                    )
                }
            },
            onDelete = { toDelete = editing }
        )
    }

    toDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("İlacı sil") },
            text = { Text("“${m.name}” ve hatırlatıcıları silinecek.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(m.id); toDelete = null; sheetOpen = false }) {
                    Text("Sil", color = Color(0xFFE53935))
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Vazgeç") } }
        )
    }
}

@Composable
fun Staggered(index: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay((index * 70L).coerceAtMost(500L)); visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400)) + slideInVertically(tween(450)) { it / 4 }
    ) { content() }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text, Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

// ───────────────────────── Başlık + ilerleme halkası ─────────────────────────

@Composable
fun Header(taken: Int, total: Int, onTest: () -> Unit) {
    val hour = LocalTime.now().hour
    val greet = when {
        hour < 6 -> "İyi geceler"
        hour < 12 -> "Günaydın"
        hour < 18 -> "İyi günler"
        else -> "İyi akşamlar"
    }
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM, EEEE", TR))
    val progress = if (total == 0) 0f else taken.toFloat() / total
    val anim by animateFloatAsState(progress, tween(1000, easing = FastOutSlowInEasing), label = "progress")
    val inf = rememberInfiniteTransition(label = "bg")
    val drift by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )

    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF00695C), Color(0xFF00897B), Color(0xFF26A69A))))
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                Color.White.copy(alpha = 0.08f), radius = 120.dp.toPx(),
                center = Offset(size.width * (0.85f - 0.1f * drift), 50.dp.toPx() + 20.dp.toPx() * drift)
            )
            drawCircle(
                Color.White.copy(alpha = 0.06f), radius = 80.dp.toPx(),
                center = Offset(size.width * (0.1f + 0.12f * drift), size.height * 0.92f)
            )
        }
        Column(Modifier.statusBarsPadding().padding(horizontal = 22.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greet, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(date, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                }
                IconButton(onClick = onTest) {
                    Icon(Icons.Rounded.NotificationsActive, "Test bildirimi", tint = Color.White)
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 12.dp.toPx()
                        val tl = Offset(stroke / 2, stroke / 2)
                        val sz = Size(size.width - stroke, size.height - stroke)
                        drawArc(Color.White.copy(alpha = 0.25f), -90f, 360f, false, tl, sz, style = Stroke(stroke))
                        if (anim > 0.001f)
                            drawArc(Color.White, -90f, 360f * anim, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    Text("%${(anim * 100).toInt()}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(22.dp))
                Column {
                    Text("Bugünkü ilerleme", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Text("$taken / $total doz", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            total == 0 -> "Bugün planlı doz yok"
                            taken == total -> "Harika! Hepsi tamam 🎉"
                            else -> "${total - taken} doz kaldı"
                        },
                        color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ExactAlarmBanner(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 0.dp).fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Alarm, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Tam zamanlı alarm izni gerekli", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                Text("Bildirimlerin tam saatinde gelmesi için dokun ve izin ver.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

@Composable
fun EmptyState() {
    val inf = rememberInfiniteTransition(label = "empty")
    val s by inf.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "s"
    )
    Column(
        Modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(110.dp).scale(s)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Medication, null, Modifier.size(58.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(20.dp))
        Text("Henüz ilaç eklemedin", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Sağ alttaki “İlaç Ekle” butonuyla ilk hatırlatıcını oluştur.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ───────────────────────── İlaç kartı ─────────────────────────

@Composable
fun MedCard(
    m: Medication, taken: Boolean, showCheck: Boolean,
    onToggleTaken: () -> Unit, onSwitch: (Boolean) -> Unit, onClick: () -> Unit
) {
    val color = MedColors[m.colorIndex % MedColors.size]
    val alpha by animateFloatAsState(if (taken || !m.enabled) 0.6f else 1f, tween(300), label = "a")
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.height(IntrinsicSize.Min).fillMaxWidth()) {
            Box(Modifier.width(7.dp).fillMaxHeight().background(color))
            Column(Modifier.weight(1f).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccessTime, null, Modifier.size(18.dp), tint = color)
                    Spacer(Modifier.width(6.dp))
                    Text(timeText(m.hour, m.minute), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color.copy(alpha = alpha))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    m.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    textDecoration = if (taken) TextDecoration.LineThrough else null,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
                )
                if (m.dosage.isNotBlank())
                    Text(m.dosage, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(daysText(m.days), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.align(Alignment.CenterVertically).padding(end = 16.dp)) {
                if (showCheck) CheckButton(taken, color, onToggleTaken)
                else Switch(checked = m.enabled, onCheckedChange = onSwitch)
            }
        }
    }
}

@Composable
fun CheckButton(taken: Boolean, color: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (taken) color else Color.Transparent, tween(300), label = "bg")
    val sc by animateFloatAsState(
        if (taken) 1f else 0.9f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "sc"
    )
    Box(
        Modifier.size(50.dp).scale(sc).clip(CircleShape)
            .background(bg)
            .border(BorderStroke(2.dp, color), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(taken, enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn()) {
            Icon(Icons.Rounded.Check, "Alındı", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

// ───────────────────────── Ekleme / düzenleme paneli ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedSheet(
    initial: Medication?,
    onDismiss: () -> Unit,
    onSave: (Medication) -> Unit,
    onDelete: () -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var dosage by remember { mutableStateOf(initial?.dosage ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var hour by remember { mutableIntStateOf(initial?.hour ?: 8) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var days by remember { mutableStateOf(initial?.days ?: (1..7).toSet()) }
    var colorIdx by remember { mutableIntStateOf(initial?.colorIndex ?: 0) }
    var enabled by remember { mutableStateOf(initial?.enabled ?: true) }
    var showTime by remember { mutableStateOf(false) }
    val accent = MedColors[colorIdx]

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
                .navigationBarsPadding().imePadding()
        ) {
            Text(
                if (initial == null) "Yeni ilaç" else "İlacı düzenle",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                name, { name = it }, label = { Text("İlaç adı") }, singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Medication, null) },
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                dosage, { dosage = it }, label = { Text("Doz (ör. 1 tablet, 5 ml)") }, singleLine = true,
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                note, { note = it }, label = { Text("Not (ör. tok karnına)") },
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))
            Text("Saat", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = { showTime = true },
                shape = RoundedCornerShape(18.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccessTime, null, tint = accent)
                    Spacer(Modifier.width(12.dp))
                    Text(timeText(hour, minute), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = accent)
                    Spacer(Modifier.weight(1f))
                    Text("Değiştir", color = accent, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Günler", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { days = (1..7).toSet() }) { Text("Her gün") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DayShort.forEachIndexed { i, label ->
                    val d = i + 1
                    DayDot(label, d in days, accent) { days = if (d in days) days - d else days + d }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("Renk", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MedColors.forEachIndexed { i, c -> ColorDot(c, i == colorIdx) { colorIdx = i } }
            }

            if (initial != null) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Hatırlatıcı aktif", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Switch(enabled, { enabled = it })
                }
            }

            Spacer(Modifier.height(22.dp))
            val valid = name.isNotBlank() && days.isNotEmpty()
            Button(
                onClick = {
                    onSave(
                        Medication(
                            id = initial?.id ?: 0, name = name.trim(), dosage = dosage.trim(),
                            hour = hour, minute = minute, days = days, colorIndex = colorIdx,
                            enabled = enabled, note = note.trim()
                        )
                    )
                    scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
                },
                enabled = valid,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Icon(Icons.Rounded.Check, null)
                Spacer(Modifier.width(8.dp))
                Text(if (initial == null) "Kaydet ve hatırlat" else "Güncelle", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            if (initial != null) {
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Delete, null, tint = Color(0xFFE53935))
                    Spacer(Modifier.width(6.dp))
                    Text("İlacı sil", color = Color(0xFFE53935))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showTime) TimeDialog(hour, minute, { showTime = false }) { h, m -> hour = h; minute = m; showTime = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(h: Int, m: Int, onDismiss: () -> Unit, onOk: (Int, Int) -> Unit) {
    val st = rememberTimePickerState(initialHour = h, initialMinute = m, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onOk(st.hour, st.minute) }) { Text("Tamam") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } },
        text = { TimePicker(state = st) }
    )
}

@Composable
fun DayDot(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) color else MaterialTheme.colorScheme.surfaceVariant, label = "dbg")
    val sc by animateFloatAsState(if (selected) 1f else 0.9f, spring(Spring.DampingRatioMediumBouncy), label = "dsc")
    Box(
        Modifier.size(42.dp).scale(sc).clip(CircleShape).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    val sc by animateFloatAsState(if (selected) 1.15f else 0.9f, spring(Spring.DampingRatioMediumBouncy), label = "csc")
    Box(
        Modifier.size(42.dp).scale(sc).clip(CircleShape).background(color).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(selected, enter = scaleIn() + fadeIn()) {
            Icon(Icons.Rounded.Check, null, tint = Color.White)
        }
    }
}

@Composable
fun BrandFooter() {
    Column(
        Modifier.fillMaxWidth().padding(top = 36.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🌙", fontSize = 20.sp)
        Text(
            "LUNARIAN STUDIOS", fontSize = 12.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp, color = MaterialTheme.colorScheme.primary
        )
        Text(
            "MediLuna v1.0.0", fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

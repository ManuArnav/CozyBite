package com.cozybite

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Coral,
                    onPrimary = Ink,
                    background = Bg,
                    surface = SurfaceCard,
                    onSurface = Cream,
                    onBackground = Cream
                )
            ) { App() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val screenH = LocalConfiguration.current.screenHeightDp

    var log by remember { mutableStateOf(store.load()) }
    var favs by remember { mutableStateOf(store.loadFavs()) }
    var goal by remember { mutableIntStateOf(store.prefs.getInt("goal", 2000)) }
    var limitInput by remember { mutableStateOf(goal.toString()) }
    var editLimit by remember { mutableStateOf(false) }
    var limitDraft by remember { mutableStateOf(goal.toString()) }
    var name by remember { mutableStateOf(store.prefs.getString("name", "friend")!!) }
    var autoLog by remember { mutableStateOf(store.prefs.getBoolean("autoLog", false)) }
    var tab by remember { mutableStateOf("Home") }
    var group by remember { mutableStateOf("Meals") }
    var picking by remember { mutableStateOf(false) }
    var chosen by remember { mutableStateOf<Food?>(null) }
    var qty by remember { mutableFloatStateOf(1f) }
    var autoQty by remember { mutableFloatStateOf(1f) }
    var fromScan by remember { mutableStateOf(false) }
    var scanBadge by remember { mutableStateOf("") }
    var scanBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scanThumb by remember { mutableStateOf("") }
    var lastScanPortion by remember { mutableStateOf<PortionEstimate?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var week by remember { mutableIntStateOf(0) }
    var day by remember { mutableStateOf(LocalDate.now()) }
    var confirmWipe by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Entry?>(null) }

    fun update(list: List<Entry>) { log = list; store.save(list) }
    fun toggleFav(fName: String) {
        val next = if (fName in favs) favs - fName else favs + fName
        favs = next
        store.saveFavs(next)
    }
    fun setGoal(v: Int) {
        val c = v.coerceIn(1200, 5000)
        goal = c
        limitInput = c.toString()
        store.prefs.edit().putInt("goal", c).apply()
    }
    fun limitNote(): String {
        val t = log.filter { it.date == LocalDate.now() }.sumOf { it.kcal }
        return if (t > goal) " · ${t - goal} kcal over" else ""
    }
    fun clearSheet(dropThumb: Boolean) {
        if (dropThumb && scanThumb.isNotEmpty()) deleteThumb(context, scanThumb)
        chosen = null
        fromScan = false
        scanBadge = ""
        scanBitmap = null
        scanThumb = ""
        note = ""
    }
    fun openManual(food: Food, initialQty: Float = 1f, why: String = "", keepScan: Boolean = false) {
        if (!keepScan) {
            scanBitmap = null
            scanThumb = ""
            scanBadge = ""
        }
        chosen = food
        qty = initialQty
        autoQty = initialQty
        note = why
        fromScan = false
        picking = false
    }

    suspend fun runScan(bitmap: Bitmap) {
        try {
            val result = withContext(Dispatchers.Default) { analyzeMeal(context, bitmap) }
            val ts = System.currentTimeMillis()
            val savedThumb = withContext(Dispatchers.IO) { saveThumb(context, bitmap, ts) }
            if (result.hit != null) {
                val (food, guess) = result.hit
                val est = result.portion
                if (autoLog) {
                    val autoKcal = (food.kcal * est.qty).toInt()
                    update(log + Entry(ts, LocalDate.now(), food.name, est.qty, autoKcal, savedThumb))
                    snackbar.showSnackbar("Auto-logged ${food.name} (${fmtQty(est.qty)}× · $autoKcal kcal)${limitNote()}")
                } else {
                    scanBitmap = bitmap
                    scanThumb = savedThumb
                    scanBadge = "Detected as ${guess.first} · ${(guess.second * 100).toInt()}% sure"
                    chosen = food
                    qty = est.qty
                    autoQty = est.qty
                    note = est.reason
                    fromScan = true
                    picking = false
                }
            } else {
                lastScanPortion = result.portion
                scanBitmap = bitmap
                scanThumb = savedThumb
                scanBadge = ""
                val prefix = if (result.error != null) "Scan failed (${result.error})."
                else "Not sure. Best guess: ${result.bestGuess ?: "none"}."
                note = "$prefix\n${result.portion.reason}\nPick the food."
                picking = true
            }
        } finally {
            scanning = false
        }
    }

    val camera = rememberLauncherForActivityResult(TakePicturePreview()) { bmp ->
        bmp?.let {
            if (!scanning) {
                scanning = true
                scope.launch { runScan(it) }
            }
        }
    }
    val gallery = rememberLauncherForActivityResult(GetContent()) { uri ->
        uri?.let {
            if (scanning) return@let
            scanning = true
            scope.launch {
                val decoded = withContext(Dispatchers.Default) {
                    try {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it)) { d, info, _ ->
                            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            d.setTargetSampleSize(maxOf(1, maxOf(info.size.width, info.size.height) / 1024))
                        }
                    } catch (_: Exception) { null }
                }
                if (decoded != null) runScan(decoded)
                else {
                    scanning = false
                    snackbar.showSnackbar("Could not open that image.")
                }
            }
        }
    }

    val days = log.groupBy { it.date }.mapValues { d -> d.value.sumOf { it.kcal } }
    val todayLog = log.filter { it.date == LocalDate.now() }.sortedByDescending { it.time }
    val today = todayLog.sumOf { it.kcal }
    val carbs = todayLog.sumOf { ((foodByName(it.name)?.carbs ?: 0) * it.qty).roundToInt() }
    val prot = todayLog.sumOf { ((foodByName(it.name)?.protein ?: 0) * it.qty).roundToInt() }
    val fat = todayLog.sumOf { ((foodByName(it.name)?.fat ?: 0) * it.qty).roundToInt() }

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbar) { d -> CozySnackbar(d) } },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(SurfaceDeep)) {
                HorizontalDivider(color = BorderCol, thickness = 1.dp)
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    listOf("Home", "History", "Stats", "Settings").forEach { t ->
                        val active = tab == t
                        val col = if (active) Coral else Muted
                        Column(
                            Modifier.clip(RoundedCornerShape(14.dp))
                                .clickable { tab = t }
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            NavIcon(t, col, active)
                            Txt(t, 11, col, if (active) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    ) { pad ->
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color(0x28F2967C), Color.Transparent),
                    center = Offset(180f, 80f),
                    radius = 900f
                )
            )
        ) {
            Column(
                Modifier.fillMaxSize()
                    .padding(pad)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tab) {
                    "Home" -> {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            Arrangement.SpaceBetween,
                            Alignment.CenterVertically
                        ) {
                            Txt("Hello, $name", 22, Cream, FontWeight.SemiBold)
                            Box(
                                Modifier.size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF342E2C))
                                    .border(1.dp, Color(0xFF4D4340), CircleShape)
                                    .clickable { tab = "Settings" },
                                contentAlignment = Alignment.Center
                            ) { BtnIcon("avatar", Muted, 22) }
                        }
                        CalorieArcCard(today, goal, carbs, prot, fat) {
                            limitDraft = goal.toString()
                            editLimit = true
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                            Button(
                                { camera.launch(null) },
                                Modifier.weight(1f).height(50.dp),
                                enabled = !scanning,
                                shape = RoundedCornerShape(26.dp),
                                colors = ButtonDefaults.buttonColors(Coral, Ink)
                            ) {
                                BtnIcon("camera", Ink, 18)
                                Spacer(Modifier.width(8.dp))
                                Txt("Scan Meal", 14, Ink, FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                { gallery.launch("image/*") },
                                Modifier.weight(1f).height(50.dp),
                                enabled = !scanning,
                                shape = RoundedCornerShape(26.dp),
                                border = BorderStroke(1.dp, Color(0xFF4B403D)),
                                colors = ButtonDefaults.outlinedButtonColors(SurfaceCard, Cream)
                            ) {
                                BtnIcon("gallery", Cream, 18)
                                Spacer(Modifier.width(8.dp))
                                Txt("Gallery", 14, Cream, FontWeight.Medium)
                            }
                        }
                        if (scanning) {
                            Row(
                                Modifier.fillMaxWidth(),
                                Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = Coral, strokeWidth = 2.dp)
                                Txt("Detecting food & portion…", 13, Coral)
                            }
                        }
                        if (todayLog.isNotEmpty()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                Arrangement.SpaceBetween,
                                Alignment.CenterVertically
                            ) {
                                Txt("Today's Log", 16, Cream, FontWeight.SemiBold)
                                Txt(
                                    "${todayLog.size} item${if (todayLog.size == 1) "" else "s"} · tap to remove",
                                    11,
                                    Muted
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                todayLog.forEach { e ->
                                    val f = foodByName(e.name)
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(SurfaceCard)
                                            .border(1.dp, BorderCol, RoundedCornerShape(18.dp))
                                            .clickable { pendingDelete = e }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        DishThumb(f?.icon ?: "🍽", e.thumb, 42, context)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Txt(e.name, 15, Cream, FontWeight.Medium, maxLines = 1)
                                            Txt("${fmtQty(e.qty)}× ${f?.unit ?: "serving"}", 12, Muted)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Txt("${e.kcal} kcal", 14, Coral, FontWeight.SemiBold)
                                            Txt(fmtTime(e.time), 11, Muted)
                                        }
                                    }
                                }
                            }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                            listOf("Meals", "Snacks", "Drinks", "Favorites").forEach { g ->
                                val on = group == g
                                Box(
                                    Modifier.clip(RoundedCornerShape(22.dp))
                                        .background(if (on) Coral else SurfaceCard)
                                        .border(1.dp, if (on) Coral else BorderCol, RoundedCornerShape(22.dp))
                                        .clickable { group = g }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Txt(
                                        g,
                                        13,
                                        if (on) Ink else Muted,
                                        if (on) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                        val shown = if (group == "Favorites") FOODS.filter { it.name in favs }
                        else FOODS.filter { it.group == group }
                        if (shown.isEmpty()) {
                            Txt("No favorites yet. Tap the star on any food card.", 13, Muted)
                        } else {
                            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                                shown.forEach { f ->
                                    val starred = f.name in favs
                                    Column(
                                        Modifier.width(138.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(SurfaceCard)
                                            .border(1.dp, BorderCol, RoundedCornerShape(22.dp))
                                            .clickable { openManual(f) }
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.fillMaxWidth()) {
                                            Box(Modifier.align(Alignment.Center)) { DishThumb(f.icon, "", 60, context) }
                                            Box(
                                                Modifier.align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .clickable { toggleFav(f.name) }
                                                    .padding(2.dp)
                                            ) {
                                                BtnIcon(
                                                    if (starred) "star_on" else "star",
                                                    if (starred) Coral else Muted,
                                                    16
                                                )
                                            }
                                        }
                                        Text(
                                            f.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Cream,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                        Txt("${f.kcal} kcal / ${f.unit}", 11, Muted, align = TextAlign.Center)
                                        Box(
                                            Modifier.fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF332926))
                                                .border(1.dp, Color(0xFF4F3E3A), RoundedCornerShape(14.dp))
                                                .clickable {
                                                    update(log + Entry(System.currentTimeMillis(), LocalDate.now(), f.name, 1f, f.kcal))
                                                    scope.launch {
                                                        snackbar.showSnackbar("Added ${f.name} (1× · ${f.kcal} kcal)${limitNote()}")
                                                    }
                                                }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) { Txt("+ Quick Add", 11, CoralHi, FontWeight.Medium) }
                                    }
                                }
                            }
                        }
                        Txt("Quick Log Food · tap a card to customize", 12, Muted)
                    }
                    "History" -> {
                        Txt("History", 30, Cream, FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            OutlinedButton(
                                { week-- },
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, BorderCol)
                            ) { Txt("←", 16) }
                            Txt(
                                if (week == 0) "This Week" else "${-week} week(s) ago",
                                18,
                                Cream,
                                FontWeight.SemiBold
                            )
                            OutlinedButton(
                                { if (week < 0) week++ },
                                enabled = week < 0,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, BorderCol)
                            ) { Txt("→", 16) }
                        }
                        val start = LocalDate.now().minusDays(LocalDate.now().dayOfWeek.value % 7L).plusWeeks(week.toLong())
                        val dates = (0L..6L).map { start.plusDays(it) }
                        val top = maxOf(goal, dates.maxOf { days[it] ?: 0 })
                        Row(
                            Modifier.fillMaxWidth()
                                .height(210.dp)
                                .background(SurfaceCard, CardShape)
                                .border(1.dp, BorderCol, CardShape)
                                .padding(14.dp),
                            Arrangement.spacedBy(8.dp),
                            Alignment.Bottom
                        ) {
                            dates.forEach { d ->
                                val v = days[d] ?: 0
                                Column(
                                    Modifier.weight(1f).clickable { day = d },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth()
                                            .height((10 + 150f * v / top).dp)
                                            .background(
                                                if (d == day) Coral else if (v > goal) Over else TrackCol,
                                                RoundedCornerShape(10.dp)
                                            )
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Txt("${d.dayOfMonth}", 11, if (d == day) Coral else Muted)
                                }
                            }
                        }
                        val total = dates.sumOf { days[it] ?: 0 }
                        Txt(
                            "Total ${fmtNum(total)} kcal · Avg ${fmtNum(total / maxOf(1, dates.count { it in days }))} / logged day",
                            13,
                            Muted
                        )
                        Txt("$day (tap an entry to delete)", 13, Coral)
                        log.filter { it.date == day }.forEach { e ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(CardShape)
                                    .background(SurfaceCard)
                                    .border(1.dp, BorderCol, CardShape)
                                    .clickable { pendingDelete = e }
                                    .padding(14.dp),
                                Arrangement.SpaceBetween,
                                Alignment.CenterVertically
                            ) {
                                Column {
                                    Txt(e.name, 16, Cream, FontWeight.Medium)
                                    Txt("× ${fmtQty(e.qty)} · ${fmtTime(e.time)}", 12, Muted)
                                }
                                Txt("${e.kcal} kcal", 15, Coral, FontWeight.SemiBold)
                            }
                        }
                    }
                    "Stats" -> {
                        Txt("Statistics", 30, Cream, FontWeight.Bold)
                        var d = LocalDate.now()
                        var streak = 0
                        while (d in days) {
                            streak++
                            d = d.minusDays(1)
                        }
                        listOf(
                            "${fmtNum(days.values.sum())} kcal" to "Total intake",
                            "${fmtNum(if (days.isEmpty()) 0 else days.values.average().toInt())} kcal" to "Daily average",
                            "${days.size}" to "Days tracked",
                            "${days.values.count { it <= goal }}" to "Logged days within limit",
                            "$streak day${if (streak == 1) "" else "s"}" to "Logging streak"
                        ).forEach { (big, sub) ->
                            Column(
                                Modifier.fillMaxWidth()
                                    .background(SurfaceCard, CardShape)
                                    .border(1.dp, BorderCol, CardShape)
                                    .padding(18.dp)
                            ) {
                                Txt(big, 24, Coral, FontWeight.Bold)
                                Txt(sub, 13, Muted)
                            }
                        }
                    }
                    else -> {
                        Txt("Settings", 30, Cream, FontWeight.Bold)
                        OutlinedTextField(
                            name,
                            { name = it; store.prefs.edit().putString("name", it).apply() },
                            Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Your name") }
                        )
                        Column(
                            Modifier.fillMaxWidth()
                                .background(SurfaceCard, CardShape)
                                .border(1.dp, BorderCol, CardShape)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Txt("Daily calorie limit: ${fmtNum(goal)} kcal", 18, Cream, FontWeight.SemiBold)
                            Slider(
                                goal.toFloat(),
                                { setGoal((it / 50f).roundToInt() * 50) },
                                valueRange = 1200f..5000f,
                                steps = 75,
                                colors = SliderDefaults.colors(
                                    thumbColor = Coral,
                                    activeTrackColor = Coral,
                                    inactiveTrackColor = TrackCol
                                )
                            )
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                                listOf(-100, -50, 50, 100).forEach { step ->
                                    Button(
                                        { setGoal(goal + step) },
                                        Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(PillBg, Cream)
                                    ) {
                                        Text(
                                            if (step > 0) "+$step" else "$step",
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                Arrangement.spacedBy(8.dp),
                                Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    limitInput,
                                    { s -> limitInput = s.filter { it.isDigit() }.take(4) },
                                    Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text("Custom (1200–5000)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                Button(
                                    {
                                        limitInput.toIntOrNull()?.let {
                                            setGoal(it)
                                            scope.launch {
                                                snackbar.showSnackbar("Daily limit set to ${fmtNum(goal)} kcal")
                                            }
                                        } ?: run { limitInput = goal.toString() }
                                    },
                                    colors = ButtonDefaults.buttonColors(Coral, Ink)
                                ) { Txt("Save", 14, Ink, FontWeight.SemiBold) }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth()
                                .background(SurfaceCard, CardShape)
                                .border(1.dp, BorderCol, CardShape)
                                .padding(18.dp),
                            Arrangement.SpaceBetween,
                            Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                Txt("Auto-log after scan", 16, Cream, FontWeight.Medium)
                                Txt("Skip confirm popup and add detected food + est. size", 12, Muted)
                            }
                            Switch(
                                autoLog,
                                { autoLog = it; store.prefs.edit().putBoolean("autoLog", it).apply() }
                            )
                        }
                        Column(
                            Modifier.fillMaxWidth()
                                .clip(CardShape)
                                .background(SurfaceCard)
                                .border(1.dp, BorderCol, CardShape)
                                .clickable {
                                    if (confirmWipe) {
                                        update(emptyList())
                                        clearThumbs(context)
                                    }
                                    confirmWipe = !confirmWipe
                                }
                                .padding(18.dp)
                        ) {
                            Txt(
                                if (confirmWipe) "Tap again to delete everything" else "Delete food log",
                                16,
                                if (confirmWipe) Over else Cream,
                                FontWeight.Medium
                            )
                            Txt("Cannot be undone", 12, Muted)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (picking) AlertDialog(
        {
            picking = false
            lastScanPortion = null
            if (scanThumb.isNotEmpty()) deleteThumb(context, scanThumb)
            scanBitmap = null
            scanThumb = ""
        },
        confirmButton = {
            TextButton({
                picking = false
                lastScanPortion = null
                if (scanThumb.isNotEmpty()) deleteThumb(context, scanThumb)
                scanBitmap = null
                scanThumb = ""
            }) { Txt("Cancel", 14, Coral) }
        },
        containerColor = SheetBg,
        title = { Txt("Pick food", 20, Cream, FontWeight.Bold) },
        text = {
            Column(
                Modifier.heightIn(max = (screenH * 0.52f).dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (note.isNotEmpty()) Txt(note, 13, Muted)
                FOODS.forEach { f ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PillBg)
                            .clickable {
                                val p = lastScanPortion
                                openManual(f, p?.qty ?: 1f, p?.reason ?: "", keepScan = scanBitmap != null)
                                lastScanPortion = null
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DishThumb(f.icon, "", 34, context)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Txt(f.name, 15, Cream, FontWeight.Medium)
                            Txt("${f.kcal} kcal / ${f.unit}", 12, Muted)
                        }
                    }
                }
            }
        }
    )

    chosen?.let { f ->
        val kcal = (f.kcal * qty).toInt()
        val pG = (f.protein * qty).roundToInt()
        val cG = (f.carbs * qty).roundToInt()
        val fG = (f.fat * qty).roundToInt()
        val compact = screenH < 780
        val previewDp = if (compact) 114 else 138
        val gap = if (compact) 6.dp else 8.dp
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { clearSheet(dropThumb = true) },
            modifier = Modifier.statusBarsPadding(),
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = SheetBg,
            contentColor = Cream,
            dragHandle = {
                Box(
                    Modifier.padding(top = 12.dp, bottom = 6.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF5D5350))
                )
            }
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    Txt(f.name, if (compact) 21 else 23, Cream, FontWeight.Bold)
                    if (scanBadge.isNotEmpty()) {
                        Row(
                            Modifier.background(Color(0xFF392622), RoundedCornerShape(20.dp))
                                .border(1.dp, Color(0xFF6B4138), RoundedCornerShape(20.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BtnIcon("sparkle", Coral, 12)
                            Txt(scanBadge, 11, CoralHi)
                        }
                    }
                    if (note.isNotEmpty()) Txt(note, 11, Muted, align = TextAlign.Center)
                    ScannerPreview(scanBitmap, f.icon, previewDp)
                    Txt("About $kcal kcal", if (compact) 24 else 27, Coral, FontWeight.Bold)
                    Box(
                        Modifier.background(PillBg, RoundedCornerShape(20.dp))
                            .border(1.dp, Color(0xFF423936), RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) { Txt("Protein ${pG}g  ·  Carbs ${cG}g  ·  Fat ${fG}g", 12, Cream) }
                    Row(
                        Modifier.fillMaxWidth()
                            .height(if (compact) 48.dp else 52.dp)
                            .background(PillBg, RoundedCornerShape(28.dp))
                            .border(1.dp, Color(0xFF423936), RoundedCornerShape(28.dp))
                            .padding(horizontal = 8.dp),
                        Arrangement.SpaceBetween,
                        Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(36.dp)
                                .clip(CircleShape)
                                .background(Coral)
                                .clickable { if (qty > 0.5f) qty -= 0.5f },
                            Alignment.Center
                        ) { Txt("−", 22, Ink, FontWeight.Bold) }
                        Txt("${fmtQty(qty)} ${f.unit}", 15, Cream, FontWeight.SemiBold)
                        Box(
                            Modifier.size(36.dp)
                                .clip(CircleShape)
                                .background(Coral)
                                .clickable { qty += 0.5f },
                            Alignment.Center
                        ) { Txt("+", 22, Ink, FontWeight.Bold) }
                    }
                    if (fromScan) {
                        Row(
                            Modifier.clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    chosen = null
                                    fromScan = false
                                    picking = true
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BtnIcon("edit", Coral, 14)
                            Txt("Wrong food? Change item", 13, Coral)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 14.dp),
                    Arrangement.spacedBy(10.dp)
                ) {
                    val canSkip = fromScan && qty == autoQty
                    OutlinedButton(
                        {
                            if (canSkip) {
                                val ak = (f.kcal * autoQty).toInt()
                                update(log + Entry(System.currentTimeMillis(), LocalDate.now(), f.name, autoQty, ak, scanThumb))
                                clearSheet(dropThumb = false)
                                scope.launch {
                                    snackbar.showSnackbar("Skipped · added ${f.name} (${fmtQty(autoQty)}× · $ak kcal)${limitNote()}")
                                }
                            } else clearSheet(dropThumb = true)
                        },
                        Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.dp, Color(0xFF4F4542)),
                        colors = ButtonDefaults.outlinedButtonColors(Color.Transparent, Cream)
                    ) { Txt(if (canSkip) "Skip" else "Cancel", 14, Cream, FontWeight.Medium) }
                    Button(
                        {
                            update(log + Entry(System.currentTimeMillis(), LocalDate.now(), f.name, qty, kcal, scanThumb))
                            clearSheet(dropThumb = false)
                            scope.launch {
                                snackbar.showSnackbar("Added ${f.name} (${fmtQty(qty)}× · $kcal kcal)${limitNote()}")
                            }
                        },
                        Modifier.weight(1.7f).height(48.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(Coral, Ink)
                    ) { Txt("Add Meal", 15, Ink, FontWeight.Bold) }
                }
            }
        }
    }

    pendingDelete?.let { e ->
        AlertDialog(
            { pendingDelete = null },
            containerColor = SheetBg,
            confirmButton = {
                Button(
                    {
                        deleteThumb(context, e.thumb)
                        update(log - e)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(Over, Ink)
                ) { Txt("Remove", 14, Ink, FontWeight.Bold) }
            },
            dismissButton = { TextButton({ pendingDelete = null }) { Txt("Cancel", 14, Muted) } },
            title = { Txt("Remove entry?", 20, Cream, FontWeight.Bold) },
            text = { Txt("${e.name} · ${fmtQty(e.qty)}× · ${e.kcal} kcal", 14, Muted) }
        )
    }

    if (editLimit) {
        val draftVal = (limitDraft.toIntOrNull() ?: goal).coerceIn(1200, 5000)
        AlertDialog(
            { editLimit = false },
            containerColor = SheetBg,
            confirmButton = {
                Button(
                    {
                        setGoal(draftVal)
                        editLimit = false
                        scope.launch {
                            snackbar.showSnackbar("Daily limit set to ${fmtNum(goal)} kcal")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(Coral, Ink)
                ) { Txt("Save", 14, Ink, FontWeight.Bold) }
            },
            dismissButton = { TextButton({ editLimit = false }) { Txt("Cancel", 14, Muted) } },
            title = { Txt("Daily calorie limit", 20, Cream, FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Txt("${fmtNum(draftVal)} kcal / day", 24, Coral, FontWeight.Bold)
                    Slider(
                        draftVal.toFloat(),
                        { limitDraft = ((it / 50f).roundToInt() * 50).toString() },
                        valueRange = 1200f..5000f,
                        steps = 75,
                        colors = SliderDefaults.colors(
                            thumbColor = Coral,
                            activeTrackColor = Coral,
                            inactiveTrackColor = TrackCol
                        )
                    )
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                        listOf(-100, -50, 50, 100).forEach { step ->
                            Button(
                                { limitDraft = (draftVal + step).coerceIn(1200, 5000).toString() },
                                Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(PillBg, Cream)
                            ) {
                                Text(
                                    if (step > 0) "+$step" else "$step",
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        limitDraft,
                        { s -> limitDraft = s.filter { it.isDigit() }.take(4) },
                        Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Exact kcal (1200–5000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        )
    }
}

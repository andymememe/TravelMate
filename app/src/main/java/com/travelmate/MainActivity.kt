package com.travelmate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model by viewModels<TravelModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(lightColorScheme(
                primary = Color(0xFF00685D), onSurface = Color(0xFF142E30),
                surface = Color(0xFFF7FAF8), surfaceContainerLow = Color.White
            )) {
                Surface(Modifier.fillMaxSize()) { TravelApp(model) }
            }
        }
    }
}

@Composable
private fun TravelApp(model: TravelModel) {
    val trips by model.trips.collectAsStateWithLifecycle()
    val list = trips ?: return
    val nav = rememberNavController()
    NavHost(nav, startDestination = "trips", modifier = Modifier.safeDrawingPadding()) {
        composable("trips") {
            Page("我的旅行", "TravelMate") {
                Button({ nav.navigate("edit/0") }) { Text("新增旅行") }
                if (list.isEmpty()) Text("還沒有旅行，先加一趟吧。")
                list.forEach { trip ->
                    Card({ nav.navigate("trip/${trip.id}") }, Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), Arrangement.spacedBy(6.dp)) {
                            Text(trip.destination, color = MaterialTheme.colorScheme.primary)
                            Text(trip.name, style = MaterialTheme.typography.titleLarge)
                            Text("${trip.start}  –  ${trip.end}")
                        }
                    }
                }
            }
        }
        composable("edit/{id}") { entry ->
            val id = entry.arguments!!.getString("id")!!.toLong()
            val trip = list.find { it.id == id }
            if (id == 0L || trip != null) {
                TripForm(trip, model.repository) { nav.popBackStack() }
            }
        }
        composable("trip/{id}") { entry ->
            val trip = list.find { it.id.toString() == entry.arguments!!.getString("id") }
            if (trip == null) {
                LaunchedEffect(entry) { if (nav.currentBackStackEntry == entry) nav.popBackStack() }
                return@composable
            }
            var deleting by rememberSaveable { mutableStateOf(false) }
            val first = LocalDate.parse(trip.start)
            val last = LocalDate.parse(trip.end)
            var day by rememberSaveable(first, last) {
                mutableStateOf(initialDay(first, last, LocalDate.now()))
            }
            Page(trip.name, trip.destination) {
                Row {
                    TextButton({ nav.popBackStack() }) { Text("旅行清單") }
                    TextButton({ nav.navigate("edit/${trip.id}") }) { Text("編輯旅行") }
                    TextButton({ deleting = true }) {
                        Text("刪除旅行", color = MaterialTheme.colorScheme.error)
                    }
                }
                Text("${trip.start}  –  ${trip.end}")
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween,
                    androidx.compose.ui.Alignment.CenterVertically) {
                    TextButton({ day = day.minusDays(1) }, enabled = day > first) { Text("前一天") }
                    Text(day.toString(), style = MaterialTheme.typography.titleMedium)
                    TextButton({ day = day.plusDays(1) }, enabled = day < last) { Text("後一天") }
                }
                HorizontalDivider()
                Schedule(model.repository, trip, day.toString()) { day = LocalDate.parse(it) }
            }
            if (deleting) {
                var count by remember(trip.id) { mutableStateOf<Counts?>(null) }
                LaunchedEffect(trip.id) { count = model.repository.counts(trip) }
                count?.let { total ->
                    DeleteDialog("刪除「${trip.name}」？\n${trip.start} 至 ${trip.end}\n將一併刪除 ${total.stops} 筆活動、${total.rides} 筆交通、${total.stays} 筆住宿，無法復原。",
                        { deleting = false }) {
                        if (model.repository.remove(trip, total) == 1) null else {
                            count = model.repository.counts(trip)
                            "紀錄已變更，請重新確認"
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Page(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        Arrangement.spacedBy(14.dp)) {
        Text(subtitle, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        Text(title, style = MaterialTheme.typography.headlineLarge)
        content()
    }
}

@Composable
fun Field(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth().testTag(label),
        label = { Text(label) }, singleLine = true)
}

@Composable
private fun TripForm(trip: Trip?, repository: TravelRepository, back: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(trip?.name.orEmpty()) }
    var destination by rememberSaveable { mutableStateOf(trip?.destination.orEmpty()) }
    var start by rememberSaveable { mutableStateOf(trip?.start ?: LocalDate.now().toString()) }
    var end by rememberSaveable { mutableStateOf(trip?.end ?: start) }
    Page(if (trip == null) "新增旅行" else "編輯旅行", "基本資料") {
        Field("旅行名稱", name) { name = it }
        Field("目的地", destination) { destination = it }
        Field("開始日期 YYYY-MM-DD", start) { start = it }
        Field("結束日期 YYYY-MM-DD", end) { end = it }
        SaveActions(back) {
            when {
                name.isBlank() || destination.isBlank() -> "請填寫旅行名稱與目的地"
                !validPeriod(start, end) -> "請輸入有效日期，結束日不得早於開始日"
                else -> repository.save(Trip(name.trim(), destination.trim(), start, end, trip?.id ?: 0))
            }
        }
    }
}

@Composable
fun SaveActions(back: () -> Unit, label: String = "儲存", save: suspend () -> String?) {
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button({
            if (!busy) {
                busy = true
                scope.launch(Dispatchers.Main) {
                    error = try {
                        save()
                    } catch (_: android.database.sqlite.SQLiteException) {
                        "無法儲存，請確認裝置空間後重試"
                    }
                    if (error == null) back() else busy = false
                }
            }
        }, enabled = !busy) { Text(label) }
        TextButton(back, enabled = !busy) { Text("取消") }
    }
}

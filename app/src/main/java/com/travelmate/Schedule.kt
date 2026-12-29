package com.travelmate

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun Schedule(repository: TravelRepository, trip: Trip, day: String, select: (String) -> Unit) {
    val stops by remember(trip.id, day) { repository.stops(trip.id, day) }
        .collectAsStateWithLifecycle(null)
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    Button({ editing = 0L }) { Text("新增活動") }
    val entries = stops?.filter { it.day == day && it.tripId == trip.id } ?: return
    val rides by remember(trip.id, day) { repository.rides(trip.id, day) }
        .collectAsStateWithLifecycle(null)
    val events = rides?.filter { it.tripId == trip.id }?.flatMap { ride ->
        listOf(ride.start to ride, ride.end to ride)
    }?.filter { it.first.day == day }?.sortedBy { it.first.instant() } ?: return
    var rideId by rememberSaveable { mutableStateOf<Long?>(null) }
    var flight by rememberSaveable { mutableStateOf(true) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ flight = true; rideId = 0L }) { Text("新增航班") }
        Button({ flight = false; rideId = 0L }) { Text("新增車班") }
    }
    if (rideId != null) {
        val point = Endpoint("", day, "", java.time.ZoneId.systemDefault().id)
        val ride = if (rideId == 0L) Transport(trip.id, "", flight, point, point)
            // 改期後原日的查詢可能先刷新，保留表單直到儲存與選日完成。
            else remember(rideId) { events.find { it.second.id == rideId }?.second }
        if (ride != null) {
            Dialog({ rideId = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(Modifier.fillMaxSize()) {
                    RideForm(repository, ride, trip.name, { rideId = null }, select)
                }
            }
        }
    }
    if (entries.isEmpty() && events.isEmpty()) Text("尚無安排")
    events.forEach { (point, ride) ->
        val action = when {
            ride.flight -> if (point == ride.start) "出發" else "抵達"
            else -> if (point == ride.start) "上車" else "下車"
        }
        Card({ rideId = ride.id }, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), Arrangement.spacedBy(6.dp)) {
                Text("${point.time}　$action　${ride.number}", style = MaterialTheme.typography.titleLarge)
                Text(point.place)
                Text(point.zone + if (point.offset.isEmpty()) "" else " UTC${point.offset}")
            }
        }
    }
    if (entries.isNotEmpty()) Text("活動", style = MaterialTheme.typography.titleMedium)
    entries.forEach { stop ->
        Card({ editing = stop.id }, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), Arrangement.spacedBy(6.dp)) {
                Text(stop.time, color = MaterialTheme.colorScheme.primary)
                Text(stop.name, style = MaterialTheme.typography.titleLarge)
                if (stop.place.isNotBlank()) Text(stop.place)
                if (stop.notes.isNotBlank()) Text(stop.notes)
            }
        }
    }
    val id = editing ?: return
    val original = if (id == 0L) Stop(trip.id, "", day, "", "", "")
        else entries.find { it.id == id } ?: return
    Dialog(onDismissRequest = { editing = null },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            StopForm(repository, original, trip.name, { editing = null }, select)
        }
    }
}

@Composable
private fun StopForm(repository: TravelRepository, stop: Stop, tripName: String,
                     back: () -> Unit, select: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(stop.name) }
    var date by rememberSaveable { mutableStateOf(stop.day) }
    var time by rememberSaveable { mutableStateOf(stop.time) }
    var place by rememberSaveable { mutableStateOf(stop.place) }
    var notes by rememberSaveable { mutableStateOf(stop.notes) }
    var deleting by remember { mutableStateOf(false) }
    Page(if (stop.id == 0L) "新增活動" else "編輯活動", tripName) {
        Field("活動名稱", name) { name = it }
        Field("活動日期 YYYY-MM-DD", date) { date = it }
        Field("當地時間 HH:mm", time) { time = it }
        Field("地點", place) { place = it }
        Field("備註", notes) { notes = it }
        SaveActions(back) {
            val error = repository.save(stop.copy(name = name.trim(), day = date, time = time,
                place = place.trim(), notes = notes.trim()))
            if (error == null) select(date)
            error
        }
        if (stop.id != 0L) {
            TextButton({ deleting = true }) { Text("刪除活動", color = MaterialTheme.colorScheme.error) }
        }
        if (deleting) {
            DeleteDialog("刪除「${stop.name}」？", { deleting = false }) {
                if (repository.remove(stop) == 1) {
                    back()
                    null
                } else "找不到這筆活動"
            }
        }
    }
}

@Composable
fun DeleteDialog(message: String, cancel: () -> Unit, remove: suspend () -> String?) {
    AlertDialog(onDismissRequest = cancel, title = { Text(message) }, confirmButton = {
        SaveActions(cancel, "確認刪除", remove)
    })
}

@Composable
private fun PointFields(label: String, placeLabel: String, original: Endpoint): Endpoint {
    var place by rememberSaveable { mutableStateOf(original.place) }
    var day by rememberSaveable { mutableStateOf(original.day) }
    var time by rememberSaveable { mutableStateOf(original.time) }
    var zone by rememberSaveable { mutableStateOf(original.zone) }
    val point = Endpoint(place.trim(), day, time, zone.trim())
    var offset by rememberSaveable(day, time, zone) { mutableStateOf(original.offset) }
    Field(placeLabel, place) { place = it }
    Field("${label}日期 YYYY-MM-DD", day) { day = it }
    Field("${label}時間 HH:mm", time) { time = it }
    Field("${label}時區", zone) { zone = it }
    val offsets = point.offsets()
    if (offsets.size < 2) return point
    Text("當地時間重複，請選擇 UTC 偏移量")
    Row {
        offsets.forEach { option ->
            FilterChip(offset == option.id, { offset = option.id }, { Text(option.id) })
        }
    }
    return point.copy(offset = offset)
}

@Composable
private fun RideForm(repository: TravelRepository, ride: Transport, tripName: String,
                     back: () -> Unit, select: (String) -> Unit) {
    var number by rememberSaveable { mutableStateOf(ride.number) }
    var deleting by remember { mutableStateOf(false) }
    val type = if (ride.flight) "航班" else "車班"
    Page(if (ride.id == 0L) "新增$type" else "編輯$type", tripName) {
        Field(if (ride.flight) "航班號" else "車班名稱", number) { number = it }
        Text("依票面輸入兩地的當地時間與時區，例如 Asia/Taipei、Asia/Tokyo。")
        val start = PointFields(if (ride.flight) "出發" else "上車", if (ride.flight) "出發機場" else "上車站", ride.start)
        val end = PointFields(if (ride.flight) "抵達" else "下車", if (ride.flight) "抵達機場" else "下車站", ride.end)
        SaveActions(back) {
            val error = repository.save(ride.copy(number = number.trim(), start = start, end = end))
            if (error == null) select(start.day)
            error
        }
        if (ride.id != 0L) {
            TextButton({ deleting = true }) { Text("移除$type", color = MaterialTheme.colorScheme.error) }
        }
        if (deleting) {
            DeleteDialog("移除「${ride.number}」的出發與抵達紀錄？", { deleting = false }) {
                if (repository.remove(ride) == 1) {
                    back()
                    null
                } else "找不到這筆交通"
            }
        }
    }
}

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
    if (entries.isEmpty()) Text("尚無安排")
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

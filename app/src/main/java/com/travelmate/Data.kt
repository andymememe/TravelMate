package com.travelmate

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

@Entity
data class Trip(
    val name: String, val destination: String, val start: String, val end: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

@Entity(
    foreignKeys = [ForeignKey(entity = Trip::class, parentColumns = ["id"],
        childColumns = ["tripId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tripId", "day", "time")]
)
data class Stop(
    val tripId: Long, val name: String, val day: String, val time: String,
    val place: String, val notes: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

@Entity(
    foreignKeys = [ForeignKey(entity = Trip::class, parentColumns = ["id"],
        childColumns = ["tripId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tripId")]
)
data class Transport(
    val tripId: Long, val number: String, val flight: Boolean,
    @Embedded(prefix = "start_") val start: Endpoint,
    @Embedded(prefix = "end_") val end: Endpoint,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

@Entity(
    foreignKeys = [ForeignKey(entity = Trip::class, parentColumns = ["id"],
        childColumns = ["tripId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("tripId")]
)
data class Stay(
    val tripId: Long, val name: String, val address: String, val checkIn: String, val checkOut: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

data class Counts(val stops: Int, val rides: Int, val stays: Int)

@Dao
abstract class TripDao {
    @Query("SELECT * FROM Trip ORDER BY start, id")
    abstract fun trips(): Flow<List<Trip>>

    @Insert
    abstract suspend fun insert(trip: Trip): Long

    @Update
    protected abstract suspend fun update(trip: Trip): Int

    @Query("SELECT * FROM Stop WHERE tripId=:tripId AND day=:day ORDER BY time, id")
    abstract fun stops(tripId: Long, day: String): Flow<List<Stop>>

    @Query("SELECT * FROM Stop WHERE tripId=:tripId AND day NOT BETWEEN :first AND :last ORDER BY day, time")
    protected abstract suspend fun outside(tripId: Long, first: String, last: String): List<Stop>

    @Transaction
    open suspend fun edit(trip: Trip): String? {
        val affected = outside(trip.id, trip.start, trip.end)
        val bookings = mutableListOf<String>()
        for (ride in transports(trip.id)) {
            for (point in listOf(ride.start, ride.end)) {
                if (point.day !in trip.start..trip.end) bookings.add("${point.day}　${ride.number}　${point.place}")
            }
        }
        for (stay in staysForTrip(trip.id)) {
            for (day in listOf(stay.checkIn, stay.checkOut)) {
                if (day !in trip.start..trip.end) bookings.add("$day　${stay.name}")
            }
        }
        if (bookings.isNotEmpty()) {
            return "請先移動或移除以下紀錄：\n" +
                (bookings + affected.map { "${it.day}　${it.name}" }).sorted().joinToString("\n")
        }
        if (affected.isNotEmpty()) {
            return "請先移動或移除以下活動：\n" + affected.joinToString("\n") { "${it.day}　${it.name}" }
        }
        check(update(trip) == 1)
        return null
    }

    @Query("SELECT * FROM Trip WHERE id=:id")
    protected abstract suspend fun trip(id: Long): Trip?

    @Insert
    protected abstract suspend fun insertStop(stop: Stop)

    @Query("UPDATE Stop SET name=:name, day=:day, time=:time, place=:place, notes=:notes WHERE tripId=:tripId AND id=:id")
    protected abstract suspend fun updateStop(tripId: Long, id: Long, name: String, day: String,
        time: String, place: String, notes: String): Int

    @Transaction
    open suspend fun saveStop(stop: Stop): String? {
        val owner = trip(stop.tripId) ?: return "找不到這趟旅行"
        if (!withinTrip(stop.day, owner.start, owner.end)) return "活動日期須在 ${owner.start} 至 ${owner.end} 之間"
        if (stop.id == 0L) insertStop(stop)
        else if (updateStop(stop.tripId, stop.id, stop.name, stop.day, stop.time, stop.place, stop.notes) != 1)
            return "找不到這筆活動"
        return null
    }

    @Query("DELETE FROM Stop WHERE tripId=:tripId AND id=:id")
    abstract suspend fun deleteStop(tripId: Long, id: Long): Int

    @Query("SELECT count(*) FROM Stop WHERE tripId=:tripId")
    abstract fun countStops(tripId: Long): Flow<Int>

    @Query("SELECT * FROM Transport WHERE tripId=:tripId")
    protected abstract suspend fun transports(tripId: Long): List<Transport>

    @Query("SELECT * FROM Transport WHERE tripId=:tripId AND (start_day=:day OR end_day=:day) ORDER BY id")
    abstract fun rides(tripId: Long, day: String): Flow<List<Transport>>

    @Insert
    protected abstract suspend fun insertRide(ride: Transport)

    @Update
    protected abstract suspend fun updateRide(ride: Transport)

    @Transaction
    open suspend fun saveRide(ride: Transport): String? {
        val owner = trip(ride.tripId) ?: return "找不到這趟旅行"
        if (ride.start.day !in owner.start..owner.end || ride.end.day !in owner.start..owner.end)
            return "交通日期須在 ${owner.start} 至 ${owner.end} 之間"
        if (ride.id == 0L) insertRide(ride)
        else if (transports(owner.id).any { it.id == ride.id }) updateRide(ride)
        else return "找不到這筆交通"
        return null
    }

    @Query("DELETE FROM Transport WHERE tripId=:tripId AND id=:id")
    abstract suspend fun deleteRide(tripId: Long, id: Long): Int

    @Query("SELECT * FROM Stay WHERE tripId=:tripId ORDER BY checkIn, id")
    abstract fun stays(tripId: Long): Flow<List<Stay>>

    @Query("SELECT * FROM Stay WHERE tripId=:tripId")
    protected abstract suspend fun staysForTrip(tripId: Long): List<Stay>

    @Insert
    protected abstract suspend fun insertStay(stay: Stay)

    @Update
    protected abstract suspend fun updateStay(stay: Stay)

    @Transaction
    open suspend fun saveStay(stay: Stay): String? {
        val owner = trip(stay.tripId) ?: return "找不到這趟旅行"
        if (stay.checkIn < owner.start || stay.checkOut > owner.end)
            return "住宿日期須在 ${owner.start} 至 ${owner.end} 之間"
        if (stay.id == 0L) insertStay(stay)
        else if (staysForTrip(owner.id).any { it.id == stay.id }) updateStay(stay)
        else return "找不到這筆住宿"
        return null
    }

    @Query("DELETE FROM Stay WHERE tripId=:tripId AND id=:id")
    abstract suspend fun deleteStay(tripId: Long, id: Long): Int

    @Query("""SELECT (SELECT count(*) FROM Stop WHERE tripId=:tripId) AS stops,
        (SELECT count(*) FROM Transport WHERE tripId=:tripId) AS rides,
        (SELECT count(*) FROM Stay WHERE tripId=:tripId) AS stays""")
    abstract suspend fun counts(tripId: Long): Counts

    @Query("DELETE FROM Trip WHERE id=:tripId")
    protected abstract suspend fun deleteTripRow(tripId: Long): Int

    @Transaction
    open suspend fun deleteTrip(tripId: Long, expected: Counts): Int =
        if (counts(tripId) == expected) deleteTripRow(tripId) else 0
}

@Database(entities = [Trip::class, Stop::class, Transport::class, Stay::class], version = 4,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4)])
abstract class TravelDatabase : RoomDatabase() {
    abstract fun dao(): TripDao
}

class TravelRepository(private val dao: TripDao) {
    val trips = dao.trips()

    suspend fun save(trip: Trip): String? {
        require(trip.name.isNotBlank() && trip.destination.isNotBlank())
        require(validPeriod(trip.start, trip.end))
        if (trip.id != 0L) return dao.edit(trip)
        dao.insert(trip)
        return null
    }

    fun stops(tripId: Long, day: String) = dao.stops(tripId, day)

    suspend fun save(stop: Stop): String? = when {
        stop.name.isBlank() -> "請填寫活動名稱"
        !validTime(stop.time) -> "請以 HH:mm 輸入有效時間"
        else -> dao.saveStop(stop)
    }

    suspend fun remove(stop: Stop) = dao.deleteStop(stop.tripId, stop.id)

    fun rides(tripId: Long, day: String) = dao.rides(tripId, day)
    suspend fun save(ride: Transport): String? {
        if (ride.number.isBlank()) return "請填寫班次"
        transportError(ride.start, ride.end)?.let { return it }
        return dao.saveRide(ride)
    }
    suspend fun remove(ride: Transport) = dao.deleteRide(ride.tripId, ride.id)
    fun stays(tripId: Long) = dao.stays(tripId)
    suspend fun save(stay: Stay): String? = when {
        stay.name.isBlank() || stay.address.isBlank() -> "請填寫住宿名稱與地址"
        !validStay(stay.checkIn, stay.checkOut) -> "請確認日期，退房日須晚於入住日"
        else -> dao.saveStay(stay)
    }
    suspend fun remove(stay: Stay) = dao.deleteStay(stay.tripId, stay.id)

    suspend fun counts(trip: Trip) = dao.counts(trip.id)

    suspend fun remove(trip: Trip, count: Counts) = dao.deleteTrip(trip.id, count)
}

class TravelModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, TravelDatabase::class.java, "travel.db").build()
    val repository = TravelRepository(db.dao())
    val trips = repository.trips.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    override fun onCleared() = db.close()
}

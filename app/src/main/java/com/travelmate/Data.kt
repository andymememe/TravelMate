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

    @Query("DELETE FROM Trip WHERE id=:tripId AND (SELECT count(*) FROM Stop WHERE tripId=:tripId)=:count")
    abstract suspend fun deleteTrip(tripId: Long, count: Int): Int
}

@Database(entities = [Trip::class, Stop::class], version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)])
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

    fun countStops(trip: Trip) = dao.countStops(trip.id)

    suspend fun remove(trip: Trip, count: Int) = dao.deleteTrip(trip.id, count)
}

class TravelModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, TravelDatabase::class.java, "travel.db").build()
    val repository = TravelRepository(db.dao())
    val trips = repository.trips.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    override fun onCleared() = db.close()
}

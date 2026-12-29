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

@Dao
interface TripDao {
    @Query("SELECT * FROM Trip ORDER BY start, id")
    fun trips(): Flow<List<Trip>>

    @Insert
    suspend fun insert(trip: Trip): Long

    @Update
    suspend fun update(trip: Trip): Int
}

@Database(entities = [Trip::class], version = 1)
abstract class TravelDatabase : RoomDatabase() {
    abstract fun dao(): TripDao
}

class TravelRepository(private val dao: TripDao) {
    val trips = dao.trips()

    suspend fun save(trip: Trip) {
        require(trip.name.isNotBlank() && trip.destination.isNotBlank())
        require(validPeriod(trip.start, trip.end))
        if (trip.id == 0L) dao.insert(trip) else check(dao.update(trip) == 1)
    }
}

class TravelModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, TravelDatabase::class.java, "travel.db").build()
    val repository = TravelRepository(db.dao())
    val trips = repository.trips.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    override fun onCleared() = db.close()
}

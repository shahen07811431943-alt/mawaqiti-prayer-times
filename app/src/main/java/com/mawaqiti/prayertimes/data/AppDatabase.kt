package com.mawaqiti.prayertimes.data

import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "saved_locations")
data class SavedLocation(
    @PrimaryKey val id: Int = 1,
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
)

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations WHERE id = 1 LIMIT 1")
    suspend fun getCurrent(): SavedLocation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(location: SavedLocation)
}

@Database(entities = [SavedLocation::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedLocationDao(): SavedLocationDao
}

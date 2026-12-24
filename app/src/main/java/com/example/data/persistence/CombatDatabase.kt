package com.example.data.persistence

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "dynasty_saves")
data class SaveSlotEntity(
    @PrimaryKey val slotId: String = "autosave",
    val promotionName: String,
    val week: Int,
    val year: Int,
    val jsonPayload: String,
    val updatedAtMillis: Long
)

@Dao
interface SaveSlotDao {
    @Query("SELECT * FROM dynasty_saves WHERE slotId = :slotId LIMIT 1")
    fun observeSave(slotId: String = "autosave"): Flow<SaveSlotEntity?>

    @Query("SELECT * FROM dynasty_saves WHERE slotId = :slotId LIMIT 1")
    suspend fun getSaveOnce(slotId: String = "autosave"): SaveSlotEntity?

    @Query("SELECT * FROM dynasty_saves ORDER BY slotId ASC")
    suspend fun getAllSavesOnce(): List<SaveSlotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(entity: SaveSlotEntity)

    @Query("DELETE FROM dynasty_saves WHERE slotId = :slotId")
    suspend fun deleteSave(slotId: String = "autosave")
}

@Database(entities = [SaveSlotEntity::class], version = 1, exportSchema = false)
abstract class CombatDatabase : RoomDatabase() {
    abstract fun saveSlotDao(): SaveSlotDao
}

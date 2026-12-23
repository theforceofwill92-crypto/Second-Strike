package com.example.data.persistence

import android.content.Context
import androidx.room.Room
import com.example.domain.data.InitialUniverse
import com.example.domain.model.GameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GameRepository(context: Context) {

    private val database: CombatDatabase = Room.databaseBuilder(
        context.applicationContext,
        CombatDatabase::class.java,
        "combat_dynasty.db"
    ).fallbackToDestructiveMigration(true).build()

    private val dao = database.saveSlotDao()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(GameState::class.java).indent("  ")

    suspend fun loadOrCreate(): GameState = withContext(Dispatchers.IO) {
        val existing = dao.getSaveOnce("autosave")
        if (existing != null) {
            val parsed = runCatching { adapter.fromJson(existing.jsonPayload) }.getOrNull()
            if (parsed != null && parsed.schemaVersion >= 3 && parsed.roster.size >= 48) {
                val expanded = com.example.domain.data.ExpandedRoster24.ensureExpandedRoster(parsed)
                val upgraded = com.example.domain.data.WrestlingRosterPack.ensureWrestlingRoster(expanded)
                if (upgraded !== parsed) save(upgraded)
                return@withContext upgraded
            }
        }
        val initial = InitialUniverse.createInitialGameState()
        save(initial)
        initial
    }

    suspend fun save(state: GameState) = withContext(Dispatchers.IO) {
        val stamped = state.copy(savedAtMillis = System.currentTimeMillis())
        val json = adapter.toJson(stamped)
        dao.upsertSave(
            SaveSlotEntity(
                slotId = "autosave",
                promotionName = stamped.promotion.name,
                week = stamped.promotion.week,
                year = stamped.promotion.year,
                jsonPayload = json,
                updatedAtMillis = stamped.savedAtMillis
            )
        )
    }

    suspend fun exportJson(state: GameState): String = withContext(Dispatchers.IO) {
        adapter.toJson(state.copy(savedAtMillis = System.currentTimeMillis()))
    }

    suspend fun importJson(rawJson: String): Result<GameState> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = adapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Invalid Combat Dynasty JSON format.")
            if (parsed.roster.isEmpty() || parsed.divisions.isEmpty()) {
                throw IllegalArgumentException("Save file is missing roster or divisions.")
            }
            val expanded = com.example.domain.data.ExpandedRoster24.ensureExpandedRoster(parsed)
            val upgraded = com.example.domain.data.WrestlingRosterPack.ensureWrestlingRoster(expanded)
            save(upgraded)
            upgraded
        }
    }

    suspend fun resetDynasty(): GameState = withContext(Dispatchers.IO) {
        dao.deleteSave("autosave")
        val fresh = InitialUniverse.createInitialGameState()
        save(fresh)
        fresh
    }
}

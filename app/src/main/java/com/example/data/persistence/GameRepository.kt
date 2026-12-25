package com.example.data.persistence

import android.content.Context
import androidx.room.Room
import com.example.domain.data.ExpandedRoster24
import com.example.domain.data.InitialUniverse
import com.example.domain.data.WrestlingRosterPack
import com.example.domain.model.GameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SaveSlotSummary(
    val slotId: String,
    val slotNumber: Int,
    val promotionName: String,
    val year: Int,
    val week: Int,
    val dayOfWeek: Int,
    val cashBalance: Long,
    val activeChampionsCount: Int,
    val rosterCount: Int,
    val updatedAtMillis: Long,
    val isEmpty: Boolean,
    val isActive: Boolean
)

class GameRepository(context: Context) {

    companion object {
        val SLOT_IDS = listOf("slot_1", "slot_2", "slot_3")
        private const val LEGACY_AUTOSAVE_ID = "autosave"
        private const val PREFS_NAME = "combat_dynasty_prefs"
        private const val KEY_ACTIVE_SLOT = "active_save_slot"
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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

    fun getActiveSlotId(): String {
        val saved = prefs.getString(KEY_ACTIVE_SLOT, SLOT_IDS.first())
        return if (saved != null && saved in SLOT_IDS) saved else SLOT_IDS.first()
    }

    private fun setActiveSlotId(slotId: String) {
        if (slotId in SLOT_IDS) prefs.edit().putString(KEY_ACTIVE_SLOT, slotId).apply()
    }

    private fun upgradeState(parsed: GameState): GameState {
        val expanded = ExpandedRoster24.ensureExpandedRoster(parsed)
        val wrestled = WrestlingRosterPack.ensureWrestlingRoster(expanded)
        val newDisc = com.example.domain.data.NewDisciplinesRosterPack.ensureNewDisciplinesRoster(wrestled)
        val gyms = com.example.domain.engine.GymPoliticsEngine.ensureGymsInitialized(newDisc)
        return com.example.domain.engine.SumoBanzukeEngine.ensureBanzukeInitialized(gyms)
    }

    suspend fun loadOrCreate(): GameState = withContext(Dispatchers.IO) {
        val activeId = getActiveSlotId()
        // Migrate legacy single-slot autosave into slot_1 on first launch after upgrade
        val legacy = dao.getSaveOnce(LEGACY_AUTOSAVE_ID)
        if (legacy != null && dao.getSaveOnce("slot_1") == null) {
            dao.upsertSave(legacy.copy(slotId = "slot_1"))
            dao.deleteSave(LEGACY_AUTOSAVE_ID)
        }
        val existing = dao.getSaveOnce(activeId) ?: dao.getSaveOnce("slot_1")
        if (existing != null) {
            val parsed = runCatching { adapter.fromJson(existing.jsonPayload) }.getOrNull()
            if (parsed != null && parsed.schemaVersion >= 3 && parsed.roster.size >= 48) {
                val upgraded = upgradeState(parsed)
                setActiveSlotId(existing.slotId)
                if (upgraded !== parsed) saveToSlot(existing.slotId, upgraded)
                return@withContext upgraded
            }
        }
        val initial = InitialUniverse.createInitialGameState()
        setActiveSlotId("slot_1")
        saveToSlot("slot_1", initial)
        initial
    }

    suspend fun save(state: GameState) = saveToSlot(getActiveSlotId(), state)

    suspend fun saveToSlot(slotId: String, state: GameState) = withContext(Dispatchers.IO) {
        val targetSlot = if (slotId in SLOT_IDS) slotId else getActiveSlotId()
        val stamped = state.copy(savedAtMillis = System.currentTimeMillis())
        val json = adapter.toJson(stamped)
        dao.upsertSave(
            SaveSlotEntity(
                slotId = targetSlot,
                promotionName = stamped.promotion.name,
                week = stamped.promotion.week,
                year = stamped.promotion.year,
                jsonPayload = json,
                updatedAtMillis = stamped.savedAtMillis
            )
        )
    }

    suspend fun listSaveSlots(): List<SaveSlotSummary> = withContext(Dispatchers.IO) {
        val activeId = getActiveSlotId()
        val rowsById = dao.getAllSavesOnce().associateBy { it.slotId }
        SLOT_IDS.mapIndexed { idx, slotId ->
            val entity = rowsById[slotId]
            val parsed = entity?.let { runCatching { adapter.fromJson(it.jsonPayload) }.getOrNull() }
            if (entity == null || parsed == null) {
                SaveSlotSummary(
                    slotId = slotId,
                    slotNumber = idx + 1,
                    promotionName = "Empty Career Slot ${idx + 1}",
                    year = 2026,
                    week = 1,
                    dayOfWeek = 1,
                    cashBalance = 0L,
                    activeChampionsCount = 0,
                    rosterCount = 0,
                    updatedAtMillis = 0L,
                    isEmpty = true,
                    isActive = slotId == activeId
                )
            } else {
                val activeChamps = parsed.divisions.count { it.championId != null }
                SaveSlotSummary(
                    slotId = slotId,
                    slotNumber = idx + 1,
                    promotionName = parsed.promotion.name,
                    year = parsed.promotion.year,
                    week = parsed.promotion.week,
                    dayOfWeek = parsed.promotion.dayOfWeek.coerceIn(1, 7),
                    cashBalance = parsed.finances.cashBalance,
                    activeChampionsCount = activeChamps,
                    rosterCount = parsed.roster.size,
                    updatedAtMillis = entity.updatedAtMillis,
                    isEmpty = false,
                    isActive = slotId == activeId
                )
            }
        }
    }

    suspend fun loadOrCreateSlot(slotId: String): GameState = withContext(Dispatchers.IO) {
        val targetSlot = if (slotId in SLOT_IDS) slotId else SLOT_IDS.first()
        val entity = dao.getSaveOnce(targetSlot)
        val parsed = entity?.let { runCatching { adapter.fromJson(it.jsonPayload) }.getOrNull() }
        val result = if (parsed != null && parsed.roster.isNotEmpty() && parsed.divisions.isNotEmpty()) {
            upgradeState(parsed)
        } else {
            InitialUniverse.createInitialGameState()
        }
        setActiveSlotId(targetSlot)
        saveToSlot(targetSlot, result)
        result
    }

    suspend fun renameSlot(slotId: String, newName: String): GameState? = withContext(Dispatchers.IO) {
        val trimmed = newName.trim().take(30)
        if (trimmed.isEmpty() || slotId !in SLOT_IDS) return@withContext null
        val entity = dao.getSaveOnce(slotId) ?: return@withContext null
        val parsed = runCatching { adapter.fromJson(entity.jsonPayload) }.getOrNull() ?: return@withContext null
        val updated = parsed.copy(
            promotion = parsed.promotion.copy(name = trimmed),
            savedAtMillis = System.currentTimeMillis()
        )
        saveToSlot(slotId, updated)
        updated
    }

    suspend fun deleteSlot(slotId: String) = withContext(Dispatchers.IO) {
        if (slotId in SLOT_IDS) dao.deleteSave(slotId)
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
            val upgraded = upgradeState(parsed)
            saveToSlot(getActiveSlotId(), upgraded)
            upgraded
        }
    }

    suspend fun resetDynasty(slotId: String = getActiveSlotId()): GameState = withContext(Dispatchers.IO) {
        val targetSlot = if (slotId in SLOT_IDS) slotId else SLOT_IDS.first()
        dao.deleteSave(targetSlot)
        val fresh = InitialUniverse.createInitialGameState()
        setActiveSlotId(targetSlot)
        saveToSlot(targetSlot, fresh)
        fresh
    }
}

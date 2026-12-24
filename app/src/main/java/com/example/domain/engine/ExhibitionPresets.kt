package com.example.domain.engine

import com.example.domain.model.*

/**
 * Custom mythic presets and unrestricted fighter pool builder for Exhibition Sandlot Mode.
 * All returned fighters are ephemeral copies so GameState is never mutated.
 */
object ExhibitionPresets {

    val customPresets: List<Fighter> = listOf(
        Fighter(
            id = "preset_pride_kenji", name = "Kenji Sato", nickname = "Pride Lightning",
            nationality = "Japan", age = 26, stance = "Southpaw", styleLabel = "Pride-Era Striker",
            primaryDiscipline = Discipline.MMA.name, secondaryDiscipline = Discipline.KICKBOXING.name,
            divisionId = "preset_ow", weightClass = "Openweight", status = FighterStatus.ACTIVE.name,
            record = FighterRecord(31, 3, 1, 22, 6, 3),
            attributes = FighterAttributes(94, 83, 80, 88, 92, 95, 91, 89, 95, 92, 35),
            drawPower = 96, morale = 100, wear = 0, streak = 9, campQuality = 95,
            archetype = Archetype.DUTCH_KICKBOXER.label, potentialCeiling = 96, peakStarPower = 96,
            gender = "Men", gymAffiliation = "K-1 Tokyo Dojo"
        ),
        Fighter(
            id = "preset_bk_delgado", name = "Hector Delgado", nickname = "Knuckle Law",
            nationality = "Mexico", age = 28, stance = "Orthodox", styleLabel = "Bare-Knuckle Brawler",
            primaryDiscipline = Discipline.BOXING.name, secondaryDiscipline = null,
            divisionId = "preset_ow", weightClass = "Welterweight", status = FighterStatus.ACTIVE.name,
            record = FighterRecord(27, 1, 0, 24, 0, 3),
            attributes = FighterAttributes(95, 58, 60, 82, 96, 89, 90, 94, 97, 88, 40),
            drawPower = 92, morale = 100, wear = 0, streak = 11, campQuality = 90,
            archetype = Archetype.KNOCKOUT_ARTIST.label, potentialCeiling = 95, peakStarPower = 92,
            gender = "Men", gymAffiliation = "Tijuana Ironworks"
        ),
        Fighter(
            id = "preset_catch_hale", name = "Marcus Hale", nickname = "Bone Collector",
            nationality = "USA", age = 29, stance = "Orthodox", styleLabel = "Catch Wrestling Legend",
            primaryDiscipline = Discipline.GRAPPLING.name, secondaryDiscipline = Discipline.WRESTLING.name,
            divisionId = "preset_ow", weightClass = "Light Heavyweight", status = FighterStatus.ACTIVE.name,
            record = FighterRecord(24, 2, 0, 3, 19, 2),
            attributes = FighterAttributes(68, 97, 94, 93, 84, 83, 94, 90, 94, 95, 30),
            drawPower = 90, morale = 100, wear = 0, streak = 8, campQuality = 92,
            archetype = Archetype.LEG_LOCK_SPECIALIST.label, potentialCeiling = 96, peakStarPower = 90,
            gender = "Men", gymAffiliation = "Iowa Hawkeye WC"
        ),
        Fighter(
            id = "preset_valkyrie_volkov", name = "Elena Volkov", nickname = "Iron Valkyrie",
            nationality = "Sweden", age = 27, stance = "Southpaw", styleLabel = "Openweight Phenom",
            primaryDiscipline = Discipline.MMA.name, secondaryDiscipline = Discipline.WRESTLING.name,
            divisionId = "preset_ow", weightClass = "Featherweight", status = FighterStatus.ACTIVE.name,
            record = FighterRecord(22, 0, 0, 12, 7, 3),
            attributes = FighterAttributes(91, 90, 91, 90, 88, 92, 95, 90, 96, 93, 28),
            drawPower = 94, morale = 100, wear = 0, streak = 22, campQuality = 95,
            archetype = Archetype.ALL_ROUNDER.label, potentialCeiling = 96, peakStarPower = 94,
            gender = "Women", gymAffiliation = "Allstars Stockholm"
        ),
        Fighter(
            id = "preset_titan_okafor", name = "Samuel Okafor", nickname = "The Monolith",
            nationality = "Nigeria", age = 29, stance = "Orthodox", styleLabel = "Heavyweight Monster",
            primaryDiscipline = Discipline.KICKBOXING.name, secondaryDiscipline = Discipline.MMA.name,
            divisionId = "preset_ow", weightClass = "Heavyweight", status = FighterStatus.ACTIVE.name,
            record = FighterRecord(34, 4, 0, 29, 0, 5),
            attributes = FighterAttributes(93, 66, 72, 86, 99, 86, 84, 92, 93, 87, 45),
            drawPower = 97, morale = 100, wear = 0, streak = 6, campQuality = 91,
            archetype = Archetype.KNOCKOUT_ARTIST.label, potentialCeiling = 95, peakStarPower = 97,
            gender = "Men", gymAffiliation = "Hemmers Gym"
        )
    )

    fun buildPickerPool(state: GameState): List<SandlotFighterOption> {
        val hofIds = state.history.hallOfFame.map { it.fighterId }.toSet()
        val rosterIds = state.roster.map { it.id }.toSet()
        val rosterOptions = state.roster.map { f ->
            val tag = when {
                f.id in hofIds -> "HOF"
                f.statusEnum == FighterStatus.RETIRED -> "RETIRED"
                else -> "ACTIVE"
            }
            SandlotFighterOption(f, tag)
        }
        // Any Hall of Fame legend no longer present on state.roster still remains selectable!
        val orphanHof = state.history.hallOfFame
            .filter { it.fighterId !in rosterIds }
            .map { hof ->
                val disc = Discipline.entries.firstOrNull { it.name == hof.discipline } ?: Discipline.MMA
                val w = hof.recordDisplay.substringBefore("-").toIntOrNull() ?: 20
                val l = hof.recordDisplay.substringAfter("-").substringBefore("-").toIntOrNull() ?: 3
                val f = Fighter(
                    id = hof.fighterId, name = hof.fighterName, nickname = hof.nickname,
                    nationality = "Legend", age = 38, stance = "Orthodox", styleLabel = hof.titlesLabel,
                    primaryDiscipline = disc.name, secondaryDiscipline = null, divisionId = "hof_ow",
                    weightClass = "Legend", status = FighterStatus.RETIRED.name,
                    record = FighterRecord(w, l, 0, (w * 0.55).toInt(), (w * 0.2).toInt(), (w * 0.25).toInt()),
                    attributes = FighterAttributes(88, 86, 84, 85, 86, 82, 84, 84, 94, 94, 30),
                    drawPower = hof.careerPeakStarPower.coerceIn(75, 99), morale = 100, wear = 20,
                    streak = 0, campQuality = 90, archetype = Archetype.ALL_ROUNDER.label,
                    peakStarPower = hof.careerPeakStarPower
                )
                SandlotFighterOption(f, "HOF")
            }
        val presetOptions = customPresets.map { SandlotFighterOption(it, "PRESET", isPreset = true) }
        return presetOptions + orphanHof + rosterOptions
    }
}

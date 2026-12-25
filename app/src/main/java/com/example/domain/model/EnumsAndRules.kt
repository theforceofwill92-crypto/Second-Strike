package com.example.domain.model

enum class Discipline(
    val displayName: String,
    val shortCode: String,
    val arenaType: String,
    val gloveSpec: String,
    val standardRounds: Int,
    val titleRounds: Int,
    val roundMinutes: Int,
    val legalStrikes: List<String>,
    val allowedTechniques: String,
    val scoringCriteria: List<String>,
    val scoringSummary: String
) {
    MMA(
        displayName = "Mixed Martial Arts",
        shortCode = "MMA",
        arenaType = "Octagon Cage",
        gloveSpec = "4oz Fingerless",
        standardRounds = 3,
        titleRounds = 5,
        roundMinutes = 5,
        legalStrikes = listOf("Punches", "Kicks", "Elbows", "Knees", "Ground & Pound", "Clinch Strikes"),
        allowedTechniques = "Strikes, Elbows, Knees, Takedowns & Submissions",
        scoringCriteria = listOf("Effective Striking & Damage", "Effective Grappling & Sub Threats", "Cage Aggression", "Octagon Control"),
        scoringSummary = "10-Point Must (Damage, Grappling & Control)"
    ),
    BOXING(
        displayName = "Professional Boxing",
        shortCode = "BOX",
        arenaType = "4-Rope Boxing Ring",
        gloveSpec = "10oz Laced",
        standardRounds = 10,
        titleRounds = 12,
        roundMinutes = 3,
        legalStrikes = listOf("Jabs", "Straights", "Hooks", "Uppercuts", "Body Punches"),
        allowedTechniques = "Punches Only • 10-Count Knockdown Rule",
        scoringCriteria = listOf("Clean Effective Punching", "Ring Generalship", "Defense & Slipping", "Knockdowns (10-8)"),
        scoringSummary = "10-Point Must (Clean Punching, Ring Generalship)"
    ),
    KICKBOXING(
        displayName = "Kickboxing / Muay Thai",
        shortCode = "KB/MT",
        arenaType = "Ring / Hybrid Cage",
        gloveSpec = "8oz Fight Gloves",
        standardRounds = 3,
        titleRounds = 5,
        roundMinutes = 3,
        legalStrikes = listOf("Punches", "Low/Body/High Kicks", "Knees", "Spinning Strikes", "Standing Clinch Knees"),
        allowedTechniques = "Punches, Kicks, Knees & Standing Clinch",
        scoringCriteria = listOf("Clean Standup Impact", "Damage & Knockdowns (3-KD Rule)", "Aggression & Forward Pace", "Clinch Balance"),
        scoringSummary = "10-Point Must (Clean Standup Strikes, 3-KD Rule)"
    ),
    GRAPPLING(
        displayName = "Submission Grappling",
        shortCode = "BJJ",
        arenaType = "Open Submission Mat",
        gloveSpec = "No Gloves",
        standardRounds = 1,
        titleRounds = 1,
        roundMinutes = 10,
        legalStrikes = listOf("No Strikes Legal (Grappling Only)"),
        allowedTechniques = "Takedowns, Guard Passes, Back Control & Subs",
        scoringCriteria = listOf("Submission Finishes", "Locked Submission Attempts", "Back & Mount Control", "OT Fastest Escape Clock"),
        scoringSummary = "Sub-Only / Overtime Escape Clock"
    ),
    WRESTLING(
        displayName = "Freestyle Wrestling",
        shortCode = "WRE",
        arenaType = "Open Wrestling Mat",
        gloveSpec = "No Gloves",
        standardRounds = 2,
        titleRounds = 2,
        roundMinutes = 3,
        legalStrikes = listOf("No Strikes Legal (Wrestling Only)"),
        allowedTechniques = "Takedowns, Reversals, Exposures, Push-Outs & Pins",
        scoringCriteria = listOf("Takedowns (2 or 4 pts)", "Exposure / Near-Fall (2 or 4 pts)", "Reversals & Push-Outs (1 pt)", "Tech Fall (10-pt lead) / Pinfall"),
        scoringSummary = "2×3m Periods • Points, 10-Pt Tech Fall & Pinfall"
    ),
    BARE_KNUCKLE(
        displayName = "Bare-Knuckle Boxing",
        shortCode = "BKFC",
        arenaType = "Circular Bare-Knuckle Ring",
        gloveSpec = "0oz Bare Knuckles",
        standardRounds = 5,
        titleRounds = 7,
        roundMinutes = 2,
        legalStrikes = listOf("Bare-Knuckle Punches", "Dirty-Boxing Clinch Uppercuts", "Hooks", "Body Shots"),
        allowedTechniques = "Punches & Dirty-Boxing Clinch Only • 0oz",
        scoringCriteria = listOf("Clean Bare-Knuckle Impact", "Lacerations & Knockdowns", "Clinch Uppercuts", "10-Point Must"),
        scoringSummary = "5×2m (7×2m Title) • 0oz • 2.4x Cut & Broken Hand Risk"
    ),
    SUMO(
        displayName = "Grand Sumo",
        shortCode = "SUMO",
        arenaType = "Raised Clay Dohyo",
        gloveSpec = "Mawashi Belt Only",
        standardRounds = 1,
        titleRounds = 1,
        roundMinutes = 1,
        legalStrikes = listOf("No Strikes Legal (Tachiai & Belt Grappling Only)"),
        allowedTechniques = "Tachiai Charge, Belt Throws, Push-Outs & Ring-Outs",
        scoringCriteria = listOf("Ring-Out (Yorikiri / Oshidashi)", "Touch-Down (Uwatenage / Hatakikomi)", "Openweight Balance & Mass", "No Round Clock"),
        scoringSummary = "Openweight • No Clock • Ring-Out or Touch-Down"
    ),
    COMBAT_SAMBO(
        displayName = "Combat Sambo",
        shortCode = "SAMBO",
        arenaType = "Open Sambo Mat",
        gloveSpec = "Kurtka Jacket + 4oz Gloves",
        standardRounds = 1,
        titleRounds = 2,
        roundMinutes = 5,
        legalStrikes = listOf("Punches", "Kicks", "Knees", "Jacketed Throws", "Ground Strikes", "Leg Locks"),
        allowedTechniques = "Full Strikes, Kurtka Throws, GnP & Leg Locks",
        scoringCriteria = listOf("High-Amplitude Throws (4 pts)", "Total Victory (Throw + Pin)", "KO/TKO & Leg Locks", "Mat Control & Points"),
        scoringSummary = "1×5m (2×5m Title) • Kurtka + 4oz • Throws, KO & Subs"
    )
}

enum class FighterStatus(val label: String) {
    ACTIVE("Active"),
    INJURED("Injured"),
    SUSPENDED("Suspended"),
    FREE_AGENT("Free Agent"),
    RETIRED("Retired")
}

enum class Archetype(val label: String) {
    KNOCKOUT_ARTIST("Knockout Artist"),
    PRESSURE_BOXER("Pressure Boxer"),
    DAGESTANI_WRESTLER("Dagestani Wrestler"),
    BJJ_WIZARD("BJJ Wizard"),
    DUTCH_KICKBOXER("Dutch Kickboxer"),
    COUNTER_STRIKER("Counter Striker"),
    LEG_LOCK_SPECIALIST("Leg Lock Specialist"),
    ALL_ROUNDER("All-Rounder")
}

enum class BroadcastTier(
    val label: String,
    val rightsPerEvent: Long,
    val ppvMultiplier: Double,
    val minReputation: Int,
    val upgradeCost: Long
) {
    REGIONAL("Regional Cable", 180_000L, 0.25, 0, 0L),
    STREAMING("Global Streaming", 520_000L, 0.55, 35, 750_000L),
    NATIONAL_TV("Prime Broadcast", 1_150_000L, 0.85, 55, 2_000_000L),
    GLOBAL_PPV("Global PPV Flagship", 2_400_000L, 1.35, 75, 5_500_000L)
}

enum class TestingPolicy(
    val label: String,
    val costPerEvent: Long,
    val catchChance: Double,
    val commissionBonus: Int,
    val description: String
) {
    BASIC("Event-Night Screen", 25_000L, 0.04, -4, "Minimal cost, low detection, commission scrutiny."),
    STANDARD("Standard Commission", 75_000L, 0.12, 2, "Balanced urine & blood panel for ranked bouts."),
    STRICT("Enhanced Random Panel", 160_000L, 0.25, 8, "Year-round unannounced testing. High trust, higher risk of pullouts.")
}

enum class BoutSlot(val label: String, val hypeWeight: Double) {
    MAIN_EVENT("MAIN EVENT", 1.65),
    CO_MAIN("CO-MAIN EVENT", 1.25),
    MAIN_CARD("MAIN CARD", 1.0),
    PRELIM("PRELIMINARY", 0.72)
}

enum class FinishMethod(val label: String) {
    KO("KO"),
    TKO("TKO"),
    SUBMISSION("SUB"),
    UNANIMOUS_DEC("U-DEC"),
    SPLIT_DEC("S-DEC"),
    MAJORITY_DEC("M-DEC"),
    OVERTIME_WIN("OT-ESC"),
    DRAW("DRAW"),
    DOCTOR_STOP("DOC-TKO"),
    TECH_FALL("TECH FALL"),
    PINFALL("PINFALL"),
    RING_OUT("RING-OUT"),
    TOUCH_DOWN("TOUCH-DOWN"),
    TOTAL_VICTORY("TOTAL VIC")
}

enum class CrisisSeverity(val label: String) {
    LOW("Routine"),
    MEDIUM("Urgent"),
    HIGH("Critical")
}

enum class TransactionType {
    REVENUE,
    EXPENSE
}

enum class EventType(
    val label: String,
    val shortLabel: String,
    val ppvMultiplier: Double,
    val broadcastBonus: Long,
    val minHype: Int,
    val maxBouts: Int,
    val description: String
) {
    PPV_MEGA_CARD(
        label = "PPV Mega-Card",
        shortLabel = "PPV MEGA",
        ppvMultiplier = 1.45,
        broadcastBonus = 850_000L,
        minHype = 68,
        maxBouts = 10,
        description = "Flagship PPV headlined by champions with peak buy-rate multiplier."
    ),
    BROADCAST_FIGHT_NIGHT(
        label = "Broadcast Fight Night",
        shortLabel = "FIGHT NIGHT",
        ppvMultiplier = 0.42,
        broadcastBonus = 420_000L,
        minHype = 52,
        maxBouts = 8,
        description = "Prime-time network card built to grow rising contenders & ratings."
    ),
    INTERNATIONAL_STADIUM(
        label = "International Stadium Show",
        shortLabel = "STADIUM SHOW",
        ppvMultiplier = 1.15,
        broadcastBonus = 680_000L,
        minHype = 62,
        maxBouts = 10,
        description = "Massive global stadium spectacle driving record live ticket gates."
    )
}

data class HostCityPreset(
    val id: String,
    val city: String,
    val venue: String,
    val region: String,
    val capacity: Int,
    val siteFee: Long,
    val ticketMultiplier: Double,
    val isInternational: Boolean
)

object HostCityPresets {
    val all: List<HostCityPreset> = listOf(
        HostCityPreset("vegas", "Las Vegas, NV", "T-Mobile Arena", "North America", 19_500, 250_000L, 1.20, false),
        HostCityPreset("nyc", "New York, NY", "Madison Arena", "North America", 18_200, 400_000L, 1.32, false),
        HostCityPreset("miami", "Miami, FL", "Kaseya Center", "North America", 14_500, 120_000L, 1.00, false),
        HostCityPreset("london", "London, UK", "Wembley Stadium", "Europe", 68_000, 1_200_000L, 1.15, true),
        HostCityPreset("tokyo", "Tokyo, JP", "Saitama Dome", "Asia", 36_000, 850_000L, 1.10, true),
        HostCityPreset("riyadh", "Riyadh, SA", "Kingdom Arena", "Middle East", 26_000, 1_500_000L, 1.35, true),
        HostCityPreset("dublin", "Dublin, IE", "3Arena", "Europe", 13_500, 180_000L, 1.05, true),
        HostCityPreset("bangkok", "Bangkok, TH", "Lumpinee Arena", "Asia", 12_000, 95_000L, 0.85, true)
    )

    fun forCity(city: String): HostCityPreset? = all.firstOrNull { it.city.equals(city, ignoreCase = true) }
}


package com.example.domain.model

enum class DivisionGender(val label: String) {
    MEN("Men"),
    WOMEN("Women")
}

object ExpandedWeightClasses {
    val MEN_CLASSES = listOf(
        "Heavyweight",
        "Light Heavyweight",
        "Middleweight",
        "Welterweight",
        "Lightweight",
        "Featherweight",
        "Bantamweight",
        "Flyweight"
    )

    val WOMEN_CLASSES = listOf(
        "Featherweight",
        "Bantamweight",
        "Flyweight",
        "Strawweight"
    )

    val ALL_CLASSES = listOf(
        "Heavyweight",
        "Light Heavyweight",
        "Middleweight",
        "Welterweight",
        "Lightweight",
        "Featherweight",
        "Bantamweight",
        "Flyweight",
        "Strawweight",
        "Openweight",
        "-185 lbs",
        "-155 lbs"
    )

    fun forGender(genderFilter: String): List<String> = when (genderFilter) {
        "Men" -> MEN_CLASSES
        "Women" -> WOMEN_CLASSES
        else -> ALL_CLASSES
    }

    fun weightLimitLbs(weightClass: String): Int = when (weightClass) {
        "Heavyweight", "Openweight" -> 265
        "Light Heavyweight" -> 205
        "Middleweight", "-185 lbs" -> 185
        "Welterweight" -> 170
        "Lightweight", "-155 lbs" -> 155
        "Featherweight" -> 145
        "Bantamweight" -> 135
        "Flyweight" -> 125
        "Strawweight" -> 115
        else -> 170
    }
}

package com.omkar.sankalpfocus.domain

import kotlin.random.Random

enum class PoliticalRank(
    val levelOrdinal: Int,
    val title: String,
    val shortTitle: String,
    val ministryPerkTitle: String?,
    val ministryPerkDescription: String?
) {
    CADET(
        levelOrdinal = 0,
        title = "Cadet / Karyakarta",
        shortTitle = "Karyakarta",
        ministryPerkTitle = null,
        ministryPerkDescription = "Starting rank of discipline. Earn study coins to rise through the cabinet."
    ),
    MLA(
        levelOrdinal = 1,
        title = "MLA",
        shortTitle = "MLA",
        ministryPerkTitle = "Constituency Mandate",
        ministryPerkDescription = "Earned your first legislative seat through sustained daily study."
    ),
    MP(
        levelOrdinal = 2,
        title = "MP",
        shortTitle = "MP",
        ministryPerkTitle = "Parliamentary Voice",
        ministryPerkDescription = "Recognized national scholar status in the Parliament of Focus."
    ),
    CM(
        levelOrdinal = 3,
        title = "CM",
        shortTitle = "CM",
        ministryPerkTitle = "State Executive",
        ministryPerkDescription = "Commanding discipline across your full daily routine."
    ),
    SENIOR_MINISTER(
        levelOrdinal = 4,
        title = "Senior Minister",
        shortTitle = "Sr. Minister",
        ministryPerkTitle = "Cabinet Portfolio",
        ministryPerkDescription = "Elevated into the inner circle of the Cabinet."
    ),
    DEFENCE_MINISTER(
        levelOrdinal = 5,
        title = "Defence Minister",
        shortTitle = "Defence",
        ministryPerkTitle = "Streak Shield (+1 Free Shield)",
        ministryPerkDescription = "Automatically grants +1 Free Streak Shield to absorb a No-Confidence demotion."
    ),
    HOME_MINISTER(
        levelOrdinal = 6,
        title = "Home Minister",
        shortTitle = "Home",
        ministryPerkTitle = "Civic Discipline (+1 Habit Bonus)",
        ministryPerkDescription = "Grants +1 Bonus Coin whenever you complete a non-study daily habit."
    ),
    PM(
        levelOrdinal = 7,
        title = "PM",
        shortTitle = "PM",
        ministryPerkTitle = "2x Coin Hour Booster",
        ministryPerkDescription = "Unlocks the weekly 2x Coin Hour booster on the Focus screen."
    ),
    PRESIDENT(
        levelOrdinal = 8,
        title = "President",
        shortTitle = "President",
        ministryPerkTitle = "Presidential Veto",
        ministryPerkDescription = "Grants a Presidential Veto that automatically cancels 1 No-Confidence demotion."
    ),
    SUPREME_LEADER(
        levelOrdinal = 9,
        title = "Supreme Leader",
        shortTitle = "Supreme",
        ministryPerkTitle = "Neon Gold Seal & Hall of Fame",
        ministryPerkDescription = "Unlocks exclusive Neon Gold & Obsidian UI accent + Permanent Hall of Fame Certificate."
    );

    companion object {
        fun fromOrdinal(ordinal: Int): PoliticalRank =
            entries.getOrElse(ordinal.coerceIn(0, entries.lastIndex)) { CADET }
    }
}

object RankThresholdGenerator {
    fun generateThresholds(random: Random = Random.Default): List<Pair<Int, Int>> {
        val bands = listOf(
            18..30,
            52..78,
            105..145,
            180..235,
            275..340,
            385..455,
            500..570,
            620..685,
            730..780
        )
        var previous = 0
        return bands.mapIndexed { index, range ->
            val minVal = maxOf(range.first, previous + 12)
            val maxVal = maxOf(minVal + 5, range.last)
            val chosen = random.nextInt(minVal, maxVal + 1)
            previous = chosen
            (index + 1) to chosen
        }
    }
}

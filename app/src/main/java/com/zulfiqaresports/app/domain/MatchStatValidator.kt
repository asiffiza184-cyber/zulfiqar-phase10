package com.zulfiqaresports.app.domain

/** Validation rules for the current 48-player scoring workflow. */
object MatchStatValidator {
    const val MAX_KILLS = 999
    const val MIN_ELIMINATION_NUMBER = 1
    const val MAX_ELIMINATION_NUMBER = 48
    const val KILL_POINTS_PER_KILL = 1
    const val BOOYAH_BONUS_POINTS = 2
    private const val LEGACY_MAX_DAMAGE = 999_999
    private const val LEGACY_MAX_SURVIVAL_SECONDS = 86_400

    /** Validation only for historical database compatibility. */
    @Deprecated("Legacy historical field; not used by current scoring")
    fun requireDamage(value: Int?) { require(value == null || value in 0..LEGACY_MAX_DAMAGE) { "Historical damage value is out of range." } }

    /** Validation only for historical database compatibility. */
    @Deprecated("Legacy historical field; not used by current scoring")
    fun requireSurvivalSeconds(value: Int?) { require(value == null || value in 0..LEGACY_MAX_SURVIVAL_SECONDS) { "Historical survival value is out of range." } }

    fun requireKills(value: Int?) {
        require(value == null || value in 0..MAX_KILLS) {
            "Kills 0 se $MAX_KILLS ke darmiyan honi chahiye."
        }
    }

    fun requireEliminationNumber(value: Int?) {
        require(value == null || value in MIN_ELIMINATION_NUMBER..MAX_ELIMINATION_NUMBER) {
            "Elimination number 1 se 48 ke darmiyan hona chahiye."
        }
    }

    fun eliminationPoints(value: Int): Int {
        requireEliminationNumber(value)
        return 49 - value
    }

    fun isValid(kills: Int?, eliminationNumber: Int?): Boolean =
        (kills == null || kills in 0..MAX_KILLS) &&
            (eliminationNumber == null || eliminationNumber in MIN_ELIMINATION_NUMBER..MAX_ELIMINATION_NUMBER)

    fun totalPoints(kills: Int, eliminationNumber: Int, booyah: Boolean): Int {
        requireKills(kills)
        requireEliminationNumber(eliminationNumber)
        require(!booyah || eliminationNumber == 1) {
            "Booyah sirf elimination number 1 wale winner ko mil sakta hai."
        }
        return eliminationPoints(eliminationNumber) + kills * KILL_POINTS_PER_KILL +
            if (booyah) BOOYAH_BONUS_POINTS else 0
    }
}

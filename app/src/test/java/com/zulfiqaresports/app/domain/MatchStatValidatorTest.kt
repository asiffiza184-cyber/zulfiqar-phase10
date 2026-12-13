package com.zulfiqaresports.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class MatchStatValidatorTest {
    @Test
    fun acceptsAllDocumentedBoundaries() {
        MatchStatValidator.requireKills(0)
        MatchStatValidator.requireKills(MatchStatValidator.MAX_KILLS)
        MatchStatValidator.requireDamage(0)
        MatchStatValidator.requireDamage(MatchStatValidator.MAX_DAMAGE)
        MatchStatValidator.requireSurvivalSeconds(0)
        MatchStatValidator.requireSurvivalSeconds(MatchStatValidator.MAX_SURVIVAL_SECONDS)
        assertTrue(MatchStatValidator.isValid(999, 999_999, 86_400))
    }

    @Test
    fun rejectsNegativeAndOverLimitValues() {
        assertThrows(IllegalArgumentException::class.java) { MatchStatValidator.requireKills(-1) }
        assertThrows(IllegalArgumentException::class.java) { MatchStatValidator.requireKills(1_000) }
        assertThrows(IllegalArgumentException::class.java) { MatchStatValidator.requireDamage(-1) }
        assertThrows(IllegalArgumentException::class.java) { MatchStatValidator.requireDamage(1_000_000) }
        assertThrows(IllegalArgumentException::class.java) { MatchStatValidator.requireSurvivalSeconds(-1) }
        assertThrows(IllegalArgumentException::class.java) { MatchStatValidator.requireSurvivalSeconds(86_401) }
        assertFalse(MatchStatValidator.isValid(-1, 100, 100))
    }

    @Test
    fun nullValuesRemainValidForPartiallyEnteredForms() {
        assertTrue(MatchStatValidator.isValid(null, null, null))
    }
}

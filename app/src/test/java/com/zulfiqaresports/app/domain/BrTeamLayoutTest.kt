package com.zulfiqaresports.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrTeamLayoutTest {
    @Test
    fun soloKeepsFortyEightIndividualPositionsWithoutTeamMetadata() {
        val slots = BrTeamLayout.createSlots("solo", BrTeamLayout.SOLO, 100L)
        assertEquals(48, slots.size)
        assertTrue(slots.all { it.teamNumber == null && it.teamMemberPosition == null })
        assertTrue(BrTeamLayout.hasValidLayout(BrTeamLayout.SOLO, slots))
    }

    @Test
    fun duoCreatesTwentyFourTeamsWithTwoOrderedMembersEach() {
        val slots = BrTeamLayout.createSlots("duo", BrTeamLayout.DUO, 100L)
        assertEquals(24, BrTeamLayout.teamCount(BrTeamLayout.DUO))
        assertEquals(2, BrTeamLayout.teamSize(BrTeamLayout.DUO))
        assertEquals(1 to 1, slots[0].teamNumber to slots[0].teamMemberPosition)
        assertEquals(1 to 2, slots[1].teamNumber to slots[1].teamMemberPosition)
        assertEquals(2 to 1, slots[2].teamNumber to slots[2].teamMemberPosition)
        assertEquals(24 to 2, slots[47].teamNumber to slots[47].teamMemberPosition)
        assertTrue(BrTeamLayout.hasValidLayout(BrTeamLayout.DUO, slots))
    }

    @Test
    fun squadCreatesTwelveTeamsWithFourOrderedMembersEach() {
        val slots = BrTeamLayout.createSlots("squad", BrTeamLayout.SQUAD, 100L)
        assertEquals(12, BrTeamLayout.teamCount(BrTeamLayout.SQUAD))
        assertEquals(4, BrTeamLayout.teamSize(BrTeamLayout.SQUAD))
        assertEquals(listOf(1, 2, 3, 4), slots.take(4).map { it.teamMemberPosition })
        assertEquals(listOf(1, 1, 1, 1), slots.take(4).map { it.teamNumber })
        assertEquals(12 to 4, slots[47].teamNumber to slots[47].teamMemberPosition)
        assertTrue(BrTeamLayout.hasValidLayout(BrTeamLayout.SQUAD, slots))
    }

    @Test
    fun incorrectMemberMappingIsRejected() {
        val slots = BrTeamLayout.createSlots("duo", BrTeamLayout.DUO, 100L).toMutableList()
        slots[1] = slots[1].copy(teamNumber = 2)
        assertFalse(BrTeamLayout.hasValidLayout(BrTeamLayout.DUO, slots))
    }

    @Test
    fun invalidFormatsAndSlotNumbersAreRejected() {
        assertFalse(runCatching { BrTeamLayout.teamCount("TRIO") }.isSuccess)
        assertFalse(runCatching { BrTeamLayout.teamNumber(BrTeamLayout.DUO, 49) }.isSuccess)
        assertNull(BrTeamLayout.teamNumber(BrTeamLayout.SOLO, 1))
    }
}

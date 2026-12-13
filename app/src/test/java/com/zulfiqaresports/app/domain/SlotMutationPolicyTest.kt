package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotMutationPolicyTest {
    @Test
    fun emptySlotCanBeClearedOrReassigned() {
        assertTrue(SlotMutationPolicy.canReplaceOrClear(slot()))
    }

    @Test
    fun booyahTrueBlocksReplacementEvenWhenRequiredStatsAreEmpty() {
        assertFalse(SlotMutationPolicy.canReplaceOrClear(slot(booyah = true)))
    }

    @Test
    fun booyahFalseAlsoCountsAsRecordedMatchData() {
        assertFalse(SlotMutationPolicy.canReplaceOrClear(slot(booyah = false)))
    }


    @Test
    fun anyRequiredStatBlocksReplacementUntilCleared() {
        assertFalse(SlotMutationPolicy.canReplaceOrClear(slot().copy(kills = 0)))
        assertFalse(SlotMutationPolicy.canReplaceOrClear(slot().copy(damage = 0)))
        assertFalse(SlotMutationPolicy.canReplaceOrClear(slot().copy(survivalSeconds = 0)))
    }


    @Test
    fun clearingBooyahReturnsSlotToReplaceableState() {
        val recorded = slot(booyah = false)
        assertTrue(SlotMutationPolicy.canReplaceOrClear(recorded.copy(booyah = null)))
    }

    private fun slot(booyah: Boolean? = null) = RecordPlayerSlotEntity(
        recordId = "record-1",
        slotNumber = 1,
        playerId = "player-1",
        assignedAt = 10L,
        updatedAt = 10L,
        booyah = booyah
    )
}

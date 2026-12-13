package com.zulfiqaresports.app.domain

import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity

/** A player cannot be replaced or removed until every recorded match field is cleared. */
object SlotMutationPolicy {
    fun hasRecordedStats(slot: RecordPlayerSlotEntity): Boolean =
        slot.kills != null || slot.eliminationNumber != null || slot.booyah != null ||
            // Keep the legacy values as a guard so historical data cannot be detached from a player.
            slot.damage != null || slot.survivalSeconds != null

    fun canReplaceOrClear(slot: RecordPlayerSlotEntity): Boolean =
        !hasRecordedStats(slot)
}

package com.zulfiqaresports.app.data

import com.zulfiqaresports.app.data.local.PlayerEntity
import com.zulfiqaresports.app.data.local.RecordEntity
import com.zulfiqaresports.app.data.local.RecordPlayerSlotEntity
import com.zulfiqaresports.app.data.local.RecordSlotHistoryEntity
import com.zulfiqaresports.app.data.local.ScoringSettingsEntity

/** Local domain boundary for change journaling. Offline builds intentionally do not enqueue network work. */
interface ChangeJournal {
    suspend fun player(player: PlayerEntity)
    suspend fun record(record: RecordEntity)
    suspend fun matchStat(slot: RecordPlayerSlotEntity)
    suspend fun slotHistory(history: RecordSlotHistoryEntity)
    suspend fun scoring(settings: ScoringSettingsEntity)
}

/** No-op journal used by the offline-first application. All domain data is persisted directly in Room. */
class OfflineChangeJournal : ChangeJournal {
    override suspend fun player(player: PlayerEntity) = Unit
    override suspend fun record(record: RecordEntity) = Unit
    override suspend fun matchStat(slot: RecordPlayerSlotEntity) = Unit
    override suspend fun slotHistory(history: RecordSlotHistoryEntity) = Unit
    override suspend fun scoring(settings: ScoringSettingsEntity) = Unit
}

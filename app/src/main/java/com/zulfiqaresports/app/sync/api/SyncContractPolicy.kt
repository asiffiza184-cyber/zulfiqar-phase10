package com.zulfiqaresports.app.sync.api

import com.zulfiqaresports.app.sync.model.SyncChange

/** Runtime guards for the shared Android/FastAPI data contract v3. */
object SyncContractPolicy {
    const val MAX_PUSH_BATCH_SIZE = 200
    const val MAX_PULL_LIMIT = 500
    private val supportedEntities = setOf(
        "player", "record", "match_stat", "slot_history", "scoring_rule"
    )

    fun validatePush(deviceId: String, changes: List<SyncChange>) {
        require(deviceId.isNotBlank() && deviceId.length <= 120) {
            "Device ID must contain 1–120 characters"
        }
        require(changes.size <= MAX_PUSH_BATCH_SIZE) {
            "A sync push cannot contain more than $MAX_PUSH_BATCH_SIZE changes"
        }
        require(changes.map { it.changeId }.toSet().size == changes.size) {
            "A push batch cannot contain duplicate change IDs"
        }
        changes.forEach { change ->
            require(change.deviceId == deviceId) { "Every change must belong to the request device ID" }
            validateChangeEnvelope(change)
        }
    }

    fun validatePullRequest(cursor: Long, limit: Int) {
        require(cursor >= 0) { "Sync cursor cannot be negative" }
        require(limit in 1..MAX_PULL_LIMIT) { "Pull limit must be between 1 and $MAX_PULL_LIMIT" }
    }

    fun validatePullPage(
        requestedCursor: Long,
        limit: Int,
        changes: List<SyncChange>,
        cursorNext: Long,
        hasMore: Boolean
    ) {
        validatePullRequest(requestedCursor, limit)
        require(changes.size <= limit) { "Server returned more changes than the requested page limit" }
        require(changes.map { it.changeId }.toSet().size == changes.size) {
            "Server returned duplicate change IDs in one pull page"
        }
        require(cursorNext >= requestedCursor) { "Server cursor moved backwards" }
        if (changes.isNotEmpty()) {
            require(cursorNext > requestedCursor) { "Server returned changes without advancing the cursor" }
        }
        if (hasMore) {
            require(changes.isNotEmpty() && cursorNext > requestedCursor) {
                "Server marked an empty or non-advancing page as having more data"
            }
        }
    }

    fun validateChangeEnvelope(change: SyncChange) {
        require(change.changeId.length in 8..80) { "Change ID must contain 8–80 characters" }
        require(change.deviceId.isNotBlank() && change.deviceId.length <= 120) { "Invalid change device ID" }
        require(change.entityType in supportedEntities) { "Unsupported synchronized entity '${change.entityType}'" }
        require(change.entityId.isNotBlank() && change.entityId.length <= 120) { "Invalid entity ID" }
        require(change.baseVersion >= 0L && change.baseVersion < Long.MAX_VALUE && change.version == change.baseVersion + 1L) {
            "Change version must equal baseVersion + 1"
        }
        require(change.operation == "UPSERT") { "Only UPSERT operations are supported by contract v3" }
        require(change.createdAtEpochMillis > 0L) { "Change timestamp must be positive epoch milliseconds" }
    }
}

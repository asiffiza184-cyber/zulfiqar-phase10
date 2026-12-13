package com.zulfiqaresports.app.sync.api

import com.zulfiqaresports.app.sync.model.SyncChange
import org.junit.Assert.assertThrows
import org.junit.Test

class SyncContractPolicyTest {
    private fun change(
        deviceId: String = "android-device-01",
        entityType: String = "player",
        entityId: String = "player-01",
        baseVersion: Long = 0,
        version: Long = 1,
        operation: String = "UPSERT",
        createdAt: Long = 1_765_000_000_000
    ) = SyncChange(
        changeId = "change-000001",
        deviceId = deviceId,
        entityType = entityType,
        entityId = entityId,
        baseVersion = baseVersion,
        version = version,
        operation = operation,
        payloadJson = "{}",
        createdAtEpochMillis = createdAt
    )

    @Test fun acceptsValidContractV2Envelope() {
        SyncContractPolicy.validatePush("android-device-01", listOf(change()))
    }

    @Test fun rejectsDeviceMismatch() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePush("android-device-02", listOf(change()))
        }
    }

    @Test fun rejectsUnknownEntity() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePush("android-device-01", listOf(change(entityType = "payout")))
        }
    }

    @Test fun rejectsDeleteOperation() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePush("android-device-01", listOf(change(operation = "DELETE")))
        }
    }

    @Test fun rejectsNonSequentialVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePush("android-device-01", listOf(change(baseVersion = 2, version = 4)))
        }
    }

    @Test fun rejectsMoreThan200Changes() {
        val batch = (0..200).map { index -> change().copy(changeId = "change-${index.toString().padStart(6, '0')}", entityId = "player-$index") }
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePush("android-device-01", batch)
        }
    }

    @Test fun rejectsDuplicateChangeIdsInPushBatch() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePush("android-device-01", listOf(change(), change().copy(entityId = "player-02")))
        }
    }

    @Test fun rejectsNegativeCursor() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePullRequest(-1, 200)
        }
    }

    @Test fun rejectsPullLimitOutsideServerRange() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePullRequest(0, 501)
        }
    }

    @Test fun rejectsBackwardsCursor() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePullPage(10, 200, emptyList(), 9, false)
        }
    }

    @Test fun rejectsHasMorePageWithoutProgress() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePullPage(10, 200, emptyList(), 10, true)
        }
    }

    @Test fun rejectsDuplicateChangeIdsInPullPage() {
        assertThrows(IllegalArgumentException::class.java) {
            SyncContractPolicy.validatePullPage(10, 200, listOf(change(), change()), 12, false)
        }
    }

    @Test fun acceptsAdvancingNonFinalPage() {
        SyncContractPolicy.validatePullPage(10, 2, listOf(change(), change().copy(changeId = "change-000002")), 12, true)
    }
}

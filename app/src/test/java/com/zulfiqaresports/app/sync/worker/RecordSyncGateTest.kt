package com.zulfiqaresports.app.sync.worker

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class RecordSyncGateTest {
    @Test fun recordSyncRemainsDisabledInThisRelease() {
        assertFalse(RecordSyncGate.ENABLED)
        assertThrows(IllegalStateException::class.java) { RecordSyncGate.requireEnabled() }
    }
}

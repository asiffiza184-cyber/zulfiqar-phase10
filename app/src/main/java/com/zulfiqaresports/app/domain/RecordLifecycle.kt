package com.zulfiqaresports.app.domain

/** Local-only lifecycle states. Archived records remain readable and restorable. */
object RecordLifecycle {
    const val ACTIVE = "ACTIVE"
    const val FINALIZED = "FINALIZED"
    const val ARCHIVED = "ARCHIVED"

    val allowed = setOf(ACTIVE, FINALIZED, ARCHIVED)
}

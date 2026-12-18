package com.corecraft.fieldsales

/**
 * Every business rule that a reviewer might ask you to tweak lives here,
 * so a "change it live" request is a one-line edit.
 */
object Rules {
    /** A check-in farther than this from the shop (and beyond GPS accuracy) is flagged "outside range". */
    const val CHECKIN_RADIUS_M = 100f

    /** If device clock and server clock differ by more than this at sync time, the visit is flagged. */
    const val MAX_CLOCK_SKEW_MS = 5 * 60 * 1000L

    /** Longest edge of the proof photo before upload, in pixels. */
    const val PHOTO_MAX_EDGE_PX = 1280
}

/** Stand-in identity until Firebase Auth is added in milestone 2. */
object DevIdentity {
    const val REP_ID = "rep_001"
    const val REP_NAME = "Rahim Uddin"
}

/** How far a record has travelled to the cloud. Stored as plain strings in Room. */
object SyncStatus {
    const val PENDING = "PENDING"   // only on this device
    const val SYNCED = "SYNCED"     // confirmed by the server
    const val FAILED = "FAILED"     // gave up after repeated errors; needs attention
}

object OrderStatus {
    const val DRAFT = "DRAFT"           // editable, never leaves the device
    const val SUBMITTED = "SUBMITTED"   // final, queued for sync
}

/** What an outbox row asks the sync worker to do. */
object OutboxType {
    const val VISIT = "VISIT"
    const val PHOTO = "PHOTO"
    const val ORDER = "ORDER"
}

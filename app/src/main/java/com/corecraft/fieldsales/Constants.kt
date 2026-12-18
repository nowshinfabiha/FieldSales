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

    /**
     * Proof photo size. Photos are stored inside Firestore documents (1 MiB limit per document),
     * because Cloud Storage needs a paid plan. 1024 px at quality 70 is roughly 100-250 KB.
     */
    const val PHOTO_MAX_EDGE_PX = 1024
    const val PHOTO_JPEG_QUALITY = 70

    /** How long a catalog download may take before we assume there is no usable connection. */
    const val CATALOG_TIMEOUT_MS = 10_000L

    /** How long we wait for a GPS fix before telling the rep to try again. */
    const val GPS_TIMEOUT_MS = 20_000L
}

/**
 * Shops whose repId is SHARED are visible to every rep (simple territory model for this version).
 * Per-rep assignment works too: a shop with repId = <that rep's uid> is visible only to that rep.
 */
object Territory {
    const val SHARED = "ALL"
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

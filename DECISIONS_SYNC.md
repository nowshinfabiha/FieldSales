Paste into README.md: tick the "Offline outbox and sync" and "Price-conflict handling" boxes, and add this under "Decisions".

### Offline sync

- **Transactional outbox.** A visit or order and its queue row are saved in one database transaction. A row leaves the queue only after the server confirms the write. If the app is killed mid-upload, nothing is lost and nothing is half-sent.
- **WorkManager runs the uploads.** It survives app restarts and phone reboots and starts by itself when a network appears (`NetworkType.CONNECTED`). Failed runs back off exponentially (30 s, 1 min, 2 min...). The queue is also kicked on every app open and by the "Upload now" button.
- **Uploads are idempotent.** Every Firestore document id is the UUID created on the phone and every write is `set()`, never `add()`. A retry after a timeout overwrites the same document instead of creating a duplicate.
- **Strict order, stop at the first failure.** Visit, then photo, then order, oldest first. A dropped connection pauses the queue; it never reorders it.
- **Two kinds of failure.** Network problems (offline, timeout, unavailable) are transient: not counted, retried later. Real errors (permission denied, invalid data) are counted; after 8 the item is parked and shown as "Upload failed" so it does not block the rest. "Upload now" retries parked items.
- **Photos are stored as blobs in Firestore** (own collection, about 100-250 KB each) because Cloud Storage needs a paid plan. In production I would use object storage with signed URLs.
- **Clock honesty.** Each upload stores the phone's clock and the server's clock at the same instant. The manager page flags a phone whose clock is off by more than 5 minutes, because its visit times cannot be trusted.

### Conflict: price changed while the rep was offline

- **Rule: the price the rep quoted is honored, and any difference is flagged to the manager.** The shop agreed to buy at that price, so silently re-pricing the order would be wrong and silently ignoring the change would lose money. The manager decides (accept, or renegotiate).
- **How it is detected.** Each order line stores the price and version quoted. Before an order is uploaded, the app downloads the current catalog and compares per line. Statuses: `ok`, `price_changed`, `discontinued` (product turned off), `unavailable` (product gone).
- **What the manager sees.** `needsReview`, the quoted total (honored) and the total at current prices, plus every line's quoted vs current price.
- **What the rep sees.** A notice on the order, and the local catalog is refreshed so the next order uses the new price.
- **If the catalog cannot be downloaded, the order is not uploaded.** An unchecked order is never sent; it waits for the next retry.
- **Compared on price, not version.** A version bump with the same price is not a conflict worth a manager's time.
- **Why no server-side check.** Cloud Functions need a paid plan. With more time, a Function would re-validate prices at write time so a modified client could not bypass the check.
- **Known limits.** Visits and submitted orders are append-only, so there are no edit conflicts. Parked uploads are shown but there is no dead-letter screen. If two accounts used one phone, the first account's queue waits for that account to sign in again.

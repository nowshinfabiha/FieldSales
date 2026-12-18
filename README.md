# Field Sales App

A native Android app (Kotlin, Jetpack Compose) for FMCG sales reps, with a Firebase backend and a manager web page.

**The client's problem:** managers can't verify that reps visit shops, orders are on paper, and many areas have weak or no internet.

**What it does**

- A rep **checks in at a shop** with a fresh GPS fix and a photo taken at that moment, as proof of visit.
- A rep **takes an order** from a product list.
- It works **fully offline**. Everything is saved on the phone and uploaded automatically when a connection returns.
- A manager opens a **web page** and sees today's visits and orders per rep, live, with photos and flags for anything suspicious.

## Links

- **APK:** _https://drive.google.com/file/d/1dJDTDwYNyTeZ3U1i4pRX1-U8lUzJdxy7/view?usp=sharing_
- **Demo video:** _https://drive.google.com/file/d/1FDpGUpci6_V6J3QMqaw8ZKpjH1CAKXyD/view?usp=sharing_
- **Manager page:** Run locally ([see Setup](#3-manager-web-page))
## How it fits together

```
 PHONE (Kotlin, Compose)                                   FIREBASE
 ------------------------                                  --------------------------------
  Screens ---> Room database  <-- single source of truth
                  |  \
                  |   outbox table (durable to-do list of uploads)
                  |        |
                  |   WorkManager + SyncEngine ------------> Firestore: visits, orders, visit_photos
                  |        ^  (runs when a network exists)
   Catalog refresh <------ + --------------------------------  Firestore: shops, products
                                                              Firebase Auth (email + password)

  MANAGER WEB PAGE (one static HTML file) <--- live listeners --- Firestore
```

The screens only ever read from the local database, so the app behaves the same online and offline. The network is just a way of moving data in and out.

## Repository layout

| Path | What is in it |
|---|---|
| `app/.../data/local/` | Room database: entities, DAOs |
| `app/.../data/sync/` | The outbox sync: `SyncEngine`, `SyncWorker`, `SyncRemote`, `PriceCheck` (conflict rule) |
| `app/.../data/remote/`, `CatalogRepository.kt` | Downloading shops and products |
| `app/.../data/VisitRepository.kt`, `OrderRepository.kt` | Saving a visit or order together with its outbox row |
| `app/.../ui/` | Compose screens: login, shop list, shop, check-in, order |
| `app/.../util/` | GPS helper, photo shrinking |
| `Constants.kt` | Every tunable rule in one place (check-in radius, clock skew, photo size, retry limits) |
| `manager/index.html` | The manager web page |
| `firestore.rules` | Security rules |

## Setup

### 1. Firebase project

1. Create a project at https://console.firebase.google.com
2. **Android app:** add one with package name `com.corecraft.fieldsales`. Download `google-services.json` into the `app/` folder. (It is git-ignored; each developer uses their own project.)
3. **Authentication > Sign-in method:** enable Email/Password. Add one user for a rep (for example `rep1@test.com`) and one for the manager (`manager@test.com`).
4. **Firestore Database:** create it. Then create the role record for the manager: collection `users`, document ID = the manager's **User UID** (from the Authentication tab), field `role` (string) = `manager`.
5. **Security rules:** paste `firestore.rules` into Firestore > Rules > Publish (or `firebase deploy --only firestore:rules`).
6. **Sample data:** the catalog (8 sample shops and 11 products around Dhaka) is uploaded by the **DEV: upload sample catalog** button, which appears in debug builds and works when signed in as the **manager** account (only managers may change the catalog). Sign in as the manager in the app once, tap the button, then sign out.

### 2. Android app

1. Install Android Studio (current stable) with JDK 17.
2. Open the project folder and let Gradle sync.
3. Run on an emulator or device (Android 7.0 / API 24 or higher). Sign in as the rep.
4. **Emulator tip:** the emulator's default location is in California, so every shop looks "outside range". To test an in-range check-in, open the emulator's `...` menu > Location and set the point to a shop, for example Gulshan Super Store: 23.7806, 90.4167.

### 3. Manager web page

1. Firebase console > Project settings > Your apps > **Add app > Web**. Paste the `firebaseConfig` values into the marked block in `manager/index.html`.
2. Run it: `cd manager && python3 -m http.server 8000`, then open http://localhost:8000. (Opening the file directly does not work: Firebase Auth needs http or https.)
3. Optional public URL: `npm i -g firebase-tools`, `firebase login`, `firebase use --add`, `firebase deploy --only hosting`.
4. Sign in with the manager account. Rep accounts are refused.

### 4. Try the offline behavior

1. Put the emulator in airplane mode.
2. Check in at a shop and submit an order. Both show "Waiting to upload", and Home says how many items are waiting.
3. **To see the price conflict:** while still offline, edit a product you ordered in the Firestore console: set `pricePaisa` to a new value and `priceVersion` to 2.
4. Turn airplane mode off. The items upload on their own (or tap **Upload now**). The order shows a notice that prices changed, and on the manager page it has a "Needs review" badge showing the quoted total against the total at current prices.

## Decisions

### Assumptions

- Each rep has their own account and phone; managers are separate accounts created by hand.
- Shops and products are set up by the company in advance. Reps cannot add or edit them. The catalog is small enough to download in full.
- A rep visits shops on a route and checks in when they arrive. More than one visit to a shop in a day is allowed.
- An order belongs to a visit: no proof of visit, no order.
- "Today" means the rep's own calendar day on their phone.
- Money is in BDT. Quantities are whole units.
- The phone has GPS and a camera. If it has no signal at all, only the first login is blocked; everything else works offline.

### Offline-first design

- **Room is the single source of truth.** Screens read only from the local database.
- **IDs are UUIDs created on the phone.** An upload that is repeated (timeout, retry) overwrites the same document and can never create a duplicate.
- **Money is stored in whole paisa (integers), never floating point,** so totals are exact.
- **Visits and submitted orders are never edited afterwards.** Append-only data means almost no sync conflicts to resolve.
- **Firestore's own offline cache is switched off.** Two offline stores (Firestore's and Room) could disagree, and would hide how syncing works. Room plus the outbox is the one mechanism.
- **Only the first login needs internet.** Firebase stores the session on the device, so the app opens offline afterwards.
- **Catalog download is all-or-nothing** in one transaction. On any failure the old data is kept and the screen says it is showing saved data.
- **Catalog updates use "upsert", not "replace".** Replace deletes then re-inserts the row, which a foreign key from a saved visit correctly refuses. Upsert updates in place. (This was a real bug found during testing.)

### Check-in: the case the brief left open

- **A check-in from far away is allowed but flagged.** If the distance to the shop is greater than max(100 m, GPS accuracy), the rep must type a reason, and the visit is saved with an "outside range" flag. The manager sees the flag, the distance and the reason.
    - Why not block it: shops move, GPS drifts indoors, and a hard block loses real sales. Flagging keeps it auditable without punishing honest reps.
    - The allowed distance widens with GPS error: a fix accurate to only 300 m cannot honestly be called outside a 100 m radius.
    - The radius is one constant (`Rules.CHECKIN_RADIUS_M`).
- **A fresh GPS fix is required.** A cached last-known location is not accepted, because a stale position is not proof of presence.
- **The photo is taken in the system camera** (no gallery picking), so it has to be taken at that moment. It is shrunk to 1024 px with rotation applied, so each photo is about 100-250 KB.
- **Fake-location apps are detected, not blocked.** The mock-location flag is stored and shown to the manager. This is a deterrent, not a guarantee: a rooted phone can defeat it.
- **Clock honesty.** Each upload records both the phone's clock and the server's clock at the same moment. The manager page flags a phone whose clock is off by more than 5 minutes, because its timestamps cannot be trusted.

### Sync

- **Transactional outbox.** A visit or order and its upload row are saved in one database transaction, and the row is removed only after the server confirms. If the app is killed mid-upload, nothing is lost or half-sent.
- **WorkManager** runs the uploads. It survives app restarts and reboots and starts by itself when a network appears. Failed runs back off exponentially. The queue is also started whenever the outbox grows, on app open, and by the "Upload now" button.
- **Strict order, stop at the first failure.** Visit, then photo, then order. A dropped connection pauses the queue; it never reorders it.
- **Two kinds of failure.** Connection problems are not counted against an item and are retried later. Real errors (such as permission denied) are counted; after 8 the item is parked and shown as "Upload failed" so it does not block the rest. "Upload now" retries parked items.
- **Photos are stored as blobs in Firestore,** in their own collection, because Cloud Storage requires a paid plan. A production system would use object storage with signed URLs.

### Conflict: the price changed while the rep was offline

- **The rule: the price the rep quoted is honored, and any difference is flagged to the manager.** The shop agreed to buy at that price, so silently re-pricing the order would be wrong, and silently ignoring a change would lose money. The manager decides whether to accept it or renegotiate.
- **How it is detected.** Each order line stores the price and price version quoted. Before an order uploads, the app downloads the current catalog and compares each line. Statuses: `ok`, `price_changed`, `discontinued`, `unavailable`. The comparison is on price, not version, so a version bump with the same price is not a conflict.
- **What the manager sees:** a "Needs review" badge, the quoted total (honored), the total at current prices, and each line's old and new price.
- **What the rep sees:** a notice on the order, and the local catalog is refreshed so the next order uses the new price.
- **If the catalog cannot be downloaded, the order is not uploaded.** An unchecked order is never sent; it waits for the next retry.

### Manager view

- **A plain web page, no build step:** one HTML file using the Firebase JS SDK. A manager needs a link, not an app install, and it hosts free on Firebase Hosting.
- **Live:** it uses Firestore listeners, so a visit appears as soon as the phone uploads it.
- **Each document stores the rep's calendar day,** so the page asks for a day with a simple equality query (no composite index) and respects the rep's local day.
- **Photos load on demand** when the manager clicks, so the list stays fast.
- **Everything that comes from a phone is HTML-escaped** before display, so a rep cannot inject script into the manager's browser.

### Security rules

- A manager is an account whose `users/{uid}.role` is `manager`. Roles are created by hand in the console and cannot be written from any client.
- Reps can read the catalog and create or re-send **only their own** visits, photos and orders. They cannot read other reps' data.
- Managers can read everything and edit the catalog. Nobody can delete. Anything not listed is denied.
- The role check is enforced by the server rules, not just the page.

## What I would improve with more time

1. **Server-side validation with Cloud Functions.** Today a tampered app could send false values for fields like `outsideRange` or `needsReview` for its own documents; rules cannot recompute distance or prices. A Function would recompute both at write time and could also reject impossible check-in speeds between shops. (Functions need a paid plan, so I left them out.)
2. **Manager actions on conflicts.** Let the manager accept or reject a price-changed order from the page and push the result back to the rep, instead of only flagging it.
3. **Tests.** Unit tests for `PriceCheck` and the distance rule, and tests for the `SyncEngine` using a fake remote to prove ordering, retry and idempotency. I tested these paths by hand on an emulator, not with automated tests.
4. **Object storage for photos** with signed URLs and thumbnails, and a timestamp watermark on each photo.
5. **A "failed uploads" screen** with the stored error for each parked item, instead of only a status label.
6. **Scale:** delta catalog sync using `updatedAt`, pagination on the manager page, and a map view of each rep's day.
7. **Structure:** ViewModels, dependency injection (Hilt) and the Navigation library; I kept hand-rolled navigation and manual wiring because the app is small and I wanted every moving part to be easy to explain.
8. **Hardening:** an encrypted local database, release signing and code shrinking, and a real device test matrix (battery-saver and Doze behavior of background sync on different manufacturers).
9. **Product:** draft orders and editing, barcode scanning, a Bangla translation, and accessibility checks.

## Known limitations

- The first login needs internet.
- Sync depends on the Firebase free plan quotas.
- If two accounts use one phone, the first account's queued uploads wait until that account signs in again.
- Mock-location detection can be defeated on a rooted device.
- I did not test on a physical device with a real GPS; location behavior was tested on the emulator with set locations.

## Note on AI assistance

I used an AI assistant (Claude) while building this, as the task allows. I reviewed the code, tested it on an emulator, and can explain every part of it.
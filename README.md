# Field Sales App

Native Android (Kotlin) app for FMCG sales reps: check in at a shop with GPS and a photo, take orders, work fully offline, sync when the network returns. A manager can see today's visits and orders per rep.

> Work in progress. Milestone 1 (local database) is done. See the checklist below.

## Status

- [x] Gradle setup, Room entities, DAOs, seed data
- [ ] Login and Firebase catalog download
- [ ] Shop check-in (GPS + photo)
- [ ] Orders
- [ ] Offline outbox and sync
- [ ] Price-conflict handling
- [ ] Manager web page
- [ ] APK and demo video

## Setup

1. Install Android Studio (current stable) with JDK 17.
2. Open the `FieldSales` folder (File > Open) and let Gradle sync.
3. Run on an emulator or device (Android 7.0 / API 24 or higher).

Firebase setup steps will be added in milestone 2.

## APK / demo video

_Link goes here._

## Decisions

_Assumptions, key decisions and why, and what I'd improve with more time. Filled in as the project grows._

### Local data (milestone 1)

- **Room is the source of truth.** The UI reads only from the local database, so the app behaves the same online and offline. The network is just a way to move data in and out.
- **IDs are UUIDs created on the device.** A retried upload overwrites the same server document, so it can never create a duplicate.
- **Money is stored as whole paisa (Long),** never floating point, so totals are exact.
- **Visits and submitted orders are never edited after creation.** Append-only data means almost no sync conflicts.
- **Order lines snapshot name, price and price version.** Later catalog changes cannot rewrite what the rep actually quoted.
- **The outbox table** is a durable queue of uploads. A record and its outbox row are written in a single transaction, so nothing is saved without also being queued.
- **Tunable rules live in one file** (`Constants.kt`): check-in radius, allowed clock skew, photo size.

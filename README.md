# Field Sales App

Native Android (Kotlin) app for FMCG sales reps: check in at a shop with GPS and a photo, take orders, work fully offline, sync when the network returns. A manager can see today's visits and orders per rep.

> Work in progress. See the checklist below.

## Status

- [x] Gradle setup, Room entities, DAOs, seed data
- [x] Login and Firebase catalog download
- [ ] Shop check-in (GPS + photo)
- [ ] Orders
- [ ] Offline outbox and sync
- [ ] Price-conflict handling
- [ ] Manager web page
- [ ] APK and demo video

## Setup

### 1. Android app

1. Install Android Studio (current stable) with JDK 17.
2. Open the project folder (File > Open) and let Gradle sync.

### 2. Firebase project

1. Create a project at https://console.firebase.google.com
2. Add an **Android app** with package name `com.corecraft.fieldsales`. Download `google-services.json` and put it in the `app/` folder. (It is git-ignored; each developer uses their own.)
3. **Authentication** > Sign-in method > enable **Email/Password**. Add a user for the rep (Users tab > Add user).
4. **Firestore Database** > Create database. For development use *test mode*; production rules are described in Decisions.
5. Run the app on an emulator or device (Android 7.0 / API 24 or higher), sign in, and tap **DEV: upload sample catalog to Firestore** (debug builds only), then **Sync now**.

## APK / demo video

_Link goes here._

## Decisions

_Assumptions, key decisions and why, and what I'd improve with more time. Filled in as the project grows._

### Local data

- **Room is the source of truth.** The UI reads only from the local database, so the app behaves the same online and offline. The network is just a way to move data in and out.
- **IDs are UUIDs created on the device.** A retried upload overwrites the same server document, so it can never create a duplicate.
- **Money is stored as whole paisa (Long),** never floating point, so totals are exact.
- **Visits and submitted orders are never edited after creation.** Append-only data means almost no sync conflicts.
- **Order lines snapshot name, price and price version.** Later catalog changes cannot rewrite what the rep actually quoted.
- **The outbox table** is a durable queue of uploads. A record and its outbox row are written in a single transaction, so nothing is saved without also being queued.
- **Tunable rules live in one file** (`Constants.kt`): check-in radius, allowed clock skew, photo size.

### Login and catalog

- **Firebase Auth, email and password.** Accounts are created by the manager; there is no self-signup because reps are employees.
- **Only the first login needs internet.** Firebase stores the session on the device, so the app opens offline afterwards.
- **Firestore's own offline cache is switched off.** Two offline stores (Firestore's and Room) could disagree and would hide how syncing really works. Room plus the outbox is the single mechanism.
- **Catalog download is all-or-nothing.** Shops and products are fetched first and written in one transaction. On any failure (no network, timeout) the old local data is kept untouched and the screen says it is showing saved data.
- **Downloads use `Source.SERVER` with a 10 s timeout** so "offline" is detected quickly instead of the app hanging.
- **Shop assignment:** a shop with `repId = ALL` is visible to every rep; a shop with a rep's uid is visible only to that rep. Assuming shared territory keeps the demo simple.
- **Discontinued products are kept** with `active = false` rather than deleted, so old orders still resolve to a name.

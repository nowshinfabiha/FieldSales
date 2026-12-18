Paste into README.md: tick "Manager web page", add the setup steps under "Setup", and add the decisions under "Decisions".

### Setup: manager page and security rules

1. Firebase console > Project settings > Your apps > **Add app > Web**. Copy the `firebaseConfig` values into `manager/index.html` (the block marked "PASTE YOUR FIREBASE WEB CONFIG HERE").
2. Authentication > Users > **Add user** for the manager (for example `manager@test.com`). Copy its **User UID**.
3. Firestore > **Start collection** `users` > document ID = that UID > field `role` (string) = `manager`.
4. Publish the security rules: paste `firestore.rules` into Firestore > Rules > Publish (or `firebase deploy --only firestore:rules`).
5. Run the page locally: `cd manager && python3 -m http.server 8000`, then open http://localhost:8000. (Opening the file directly does not work: Firebase Auth needs http or https.)
6. Optional public URL: `npm i -g firebase-tools`, `firebase login`, `firebase use --add`, then `firebase deploy --only hosting`.

### Manager view

- **A plain web page, no build step.** One HTML file using the Firebase JS SDK. A manager needs a link, not an app install, and it can be hosted free on Firebase Hosting.
- **Live.** The page uses Firestore listeners, so a visit appears as soon as the phone uploads it, with no refresh.
- **It answers the client's question directly:** per rep, today's visits (time, shop, distance from shop, photo) and orders (shop, total, lines).
- **Flags are shown, not hidden:** outside range (with the rep's written reason), mock location, a phone clock more than 5 minutes off, and orders whose prices changed while the rep was offline (with quoted vs current total).
- **"Today" means the rep's calendar day.** Each document stores a `dayKey` (yyyy-mm-dd on the rep's phone), so the page asks for a day with a simple equality query. No composite index is needed and the rep's local day is respected.
- **Photos load on demand** (click "Photo"), so the list stays fast.
- **Everything from phones is HTML-escaped** before display (shop names, reasons), so a rep cannot inject script into the manager's browser.

### Security rules

- **Roles:** a manager is an account whose `users/{uid}.role` is `manager`. Roles are created by hand in the console and cannot be written from any client.
- **Reps** can read the catalog and create or re-send only their own visits, photos and orders (`repId` must equal their uid). They cannot read other reps' data.
- **Managers** can read everything and edit the catalog.
- **No deletes** from any client. Anything not listed is denied.
- **The role check is enforced by the server rules,** not only by the page, so a non-manager who opens the page's code still cannot read other people's data.
- **Known limit:** a tampered client could still send false values for fields like `outsideRange` or `needsReview` for its own documents. Rules cannot recompute distance or prices. With more time, a Cloud Function would recompute those server-side.

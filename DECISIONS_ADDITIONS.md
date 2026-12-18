Paste this into README.md: tick the two boxes in "Status" and add this under "Decisions".

Status:
- [x] Shop check-in (GPS + photo)
- [x] Orders

### Check-in

- **Check-in from far away is allowed but flagged.** If the distance to the shop is greater than max(100 m, GPS accuracy), the rep must type a reason, the visit is saved with `outsideRange = true`, and the manager sees the flag and the distance. Why not block it: shops move, GPS drifts indoors, and a hard block loses real sales. Flagging keeps it auditable. The radius is `Rules.CHECKIN_RADIUS_M`.
- **The allowed distance widens with GPS error.** A fix that is only accurate to 300 m can't honestly be called "outside" a 100 m radius.
- **A fresh GPS fix is required,** never a cached last-known location (a stale position is not proof of presence). A fix that does not arrive within 20 s shows "try again".
- **Fake-location apps are detected, not blocked.** `Location.isMock` is stored on the visit and shown to the manager. This is a deterrent, not a guarantee (a rooted phone can defeat it).
- **The photo is taken in the system camera app** (no gallery picking), so it must be taken at that moment. It is shrunk to 1024 px, rotation baked in, JPEG quality 70, so each photo is roughly 100-250 KB.
- **No CAMERA permission is declared.** The camera app is launched by intent and needs none; declaring it without requesting it would crash the intent.
- **No proof of visit, no order.** An order is always attached to a visit.
- **Orders are written once, on Submit.** Until then quantities are only in memory, so there are no half-saved drafts to reconcile.
- **Visit + outbox row are saved in one database transaction.** A crash cannot leave a visit that will never upload.

# Event Manager – Admin App (native Android, Java)

COMP1786 Coursework 1 – features a) to e) of the Admin app.

## How to run
1. Install Android Studio (Koala 2024.1 or newer) with a JDK 17 (bundled).
2. `File > Open` and select this folder (`EventManagerJava`).
3. Wait for the Gradle sync to finish (internet is needed the first time).
4. Create/select an emulator (API 24+) or a real phone and press **Run**.

## Cloud service
Events and sessions are uploaded to a Firebase Realtime Database through its REST API
(`CloudSync.java`). The URL is stored in `BASE_URL`; replace it with your own database if needed.
Menu `⋮ > Upload to cloud` uploads everything; changes made on the device are also synchronised
automatically in a background thread.

## Source files (app/src/main/java/com/example/eventmanager)
| File | Purpose |
|---|---|
| MainActivity | event list, quick search, upload |
| AddEditEventActivity | add/edit/delete event, validation, confirmation dialog |
| EventDetailActivity | event details, sessions list, session search |
| AddEditSessionActivity | add/edit/delete session |
| AdvancedSearchActivity | search by date and organiser |
| EventDbHelper | SQLite (events + sessions, cascade delete, search queries) |
| CloudSync / NetworkUtils | background upload, network check |
| Validators / UiUtils / Extras | helpers |
| Event / Session / EventAdapter / SessionAdapter | models and RecyclerView adapters |

## References
Android developer documentation (SQLiteOpenHelper, RecyclerView, Material components) and the
module lecture/lab material. Firebase Realtime Database REST API documentation.

package com.example.eventmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** SQLite storage for events and their sessions. */
public class EventDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "events.db";
    private static final int DB_VERSION = 3;

    public EventDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // SQLite does NOT enforce foreign keys by default. Without this line,
    // "delete an event => delete its sessions" (ON DELETE CASCADE) would not work.
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE events ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "date TEXT NOT NULL, "
                + "location TEXT NOT NULL, "
                + "organiser TEXT NOT NULL, "
                + "type TEXT NOT NULL, "
                + "status TEXT NOT NULL, "
                + "description TEXT NOT NULL DEFAULT '', "
                + "contact_email TEXT NOT NULL DEFAULT '', "
                + "contact_phone TEXT NOT NULL DEFAULT '')");
        createSessionsTable(db);
    }

    private void createSessionsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE sessions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "event_id INTEGER NOT NULL, "
                + "name TEXT NOT NULL, "
                + "time TEXT NOT NULL, "
                + "speaker TEXT NOT NULL DEFAULT '', "
                + "room TEXT NOT NULL DEFAULT '', "
                + "type TEXT NOT NULL, "
                + "description TEXT NOT NULL DEFAULT '', "
                + "FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE)");
    }

    // Tables are never dropped on upgrade, so user data is not lost.
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE events ADD COLUMN description TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE events ADD COLUMN contact_email TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE events ADD COLUMN contact_phone TEXT NOT NULL DEFAULT ''");
        }
        if (oldVersion < 3) {
            createSessionsTable(db);
        }
    }

    // ================= EVENTS =================

    private ContentValues toValues(Event e) {
        ContentValues v = new ContentValues();
        v.put("name", e.getName());
        v.put("date", e.getDate());
        v.put("location", e.getLocation());
        v.put("organiser", e.getOrganiser());
        v.put("type", e.getType());
        v.put("status", e.getStatus());
        v.put("description", e.getDescription());
        v.put("contact_email", e.getContactEmail());
        v.put("contact_phone", e.getContactPhone());
        return v;
    }

    private Event cursorToEvent(Cursor c) {
        return new Event(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("name")),
                c.getString(c.getColumnIndexOrThrow("date")),
                c.getString(c.getColumnIndexOrThrow("location")),
                c.getString(c.getColumnIndexOrThrow("organiser")),
                c.getString(c.getColumnIndexOrThrow("type")),
                c.getString(c.getColumnIndexOrThrow("status")),
                c.getString(c.getColumnIndexOrThrow("description")),
                c.getString(c.getColumnIndexOrThrow("contact_email")),
                c.getString(c.getColumnIndexOrThrow("contact_phone")));
    }

    public long insert(Event e) {
        return getWritableDatabase().insert("events", null, toValues(e));
    }

    public int update(Event e) {
        return getWritableDatabase().update("events", toValues(e), "id=?",
                new String[]{String.valueOf(e.getId())});
    }

    /** Deletes the event; its sessions are removed by ON DELETE CASCADE. */
    public int delete(long id) {
        return getWritableDatabase().delete("events", "id=?", new String[]{String.valueOf(id)});
    }

    public List<Event> getAll() {
        List<Event> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                "events", null, null, null, null, null, "id DESC")) {
            while (c.moveToNext()) list.add(cursorToEvent(c));
        }
        return list;
    }

    /** Returns the event, or null when it does not exist. */
    public Event getById(long id) {
        try (Cursor c = getReadableDatabase().query(
                "events", null, "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? cursorToEvent(c) : null;
        }
    }

    /**
     * True when another event already has the same name and date.
     * excludeId is the event being edited, so an event does not clash with itself.
     */
    public boolean existsByNameAndDate(String name, String date, long excludeId) {
        try (Cursor c = getReadableDatabase().query(
                "events", new String[]{"id"},
                "name = ? COLLATE NOCASE AND date = ? AND id != ?",
                new String[]{name, date, String.valueOf(excludeId)},
                null, null, null, "1")) {
            return c.moveToFirst();
        }
    }

    // ================= SESSIONS =================

    private ContentValues toValues(Session s) {
        ContentValues v = new ContentValues();
        v.put("event_id", s.getEventId());
        v.put("name", s.getName());
        v.put("time", s.getTime());
        v.put("speaker", s.getSpeaker());
        v.put("room", s.getRoom());
        v.put("type", s.getType());
        v.put("description", s.getDescription());
        return v;
    }

    private Session cursorToSession(Cursor c) {
        return new Session(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getLong(c.getColumnIndexOrThrow("event_id")),
                c.getString(c.getColumnIndexOrThrow("name")),
                c.getString(c.getColumnIndexOrThrow("time")),
                c.getString(c.getColumnIndexOrThrow("speaker")),
                c.getString(c.getColumnIndexOrThrow("room")),
                c.getString(c.getColumnIndexOrThrow("type")),
                c.getString(c.getColumnIndexOrThrow("description")));
    }

    public long insertSession(Session s) {
        return getWritableDatabase().insert("sessions", null, toValues(s));
    }

    public int updateSession(Session s) {
        return getWritableDatabase().update("sessions", toValues(s), "id=?",
                new String[]{String.valueOf(s.getId())});
    }

    public int deleteSession(long id) {
        return getWritableDatabase().delete("sessions", "id=?",
                new String[]{String.valueOf(id)});
    }

    /** Returns the session, or null when it does not exist. */
    public Session getSessionById(long id) {
        try (Cursor c = getReadableDatabase().query(
                "sessions", null, "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? cursorToSession(c) : null;
        }
    }

    // Sessions of one event ordered by time ("HH:mm" 24h, so text order is time order)
    public List<Session> getSessionsByEvent(long eventId) {
        List<Session> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                "sessions", null, "event_id=?", new String[]{String.valueOf(eventId)},
                null, null, "time ASC, id ASC")) {
            while (c.moveToNext()) list.add(cursorToSession(c));
        }
        return list;
    }

    /** Total number of sessions of ONE event (event detail screen). */
    public int countSessions(long eventId) {
        return (int) DatabaseUtils.queryNumEntries(
                getReadableDatabase(), "sessions", "event_id=?",
                new String[]{String.valueOf(eventId)});
    }

    /** Number of sessions of EVERY event at once: eventId -> count (main list). */
    public Map<Long, Integer> getSessionCounts() {
        Map<Long, Integer> map = new HashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT event_id, COUNT(*) FROM sessions GROUP BY event_id", null)) {
            while (c.moveToNext()) map.put(c.getLong(0), c.getInt(1));
        }
        return map;
    }

    // ================= SEARCH =================

    // Escapes \ % _ so the text typed by the user is matched literally
    // (otherwise typing "%" would match everything). prefixOnly => "abc%".
    private String likeArg(String q, boolean prefixOnly) {
        String escaped = q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return prefixOnly ? escaped + "%" : "%" + escaped + "%";
    }

    /** Events whose name OR description contains the text; names starting with it come first. */
    public List<Event> searchEvents(String query) {
        String contains = likeArg(query, false);
        String prefix = likeArg(query, true);
        List<Event> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM events "
                        + "WHERE name LIKE ? ESCAPE '\\' OR description LIKE ? ESCAPE '\\' "
                        + "ORDER BY CASE WHEN name LIKE ? ESCAPE '\\' THEN 0 ELSE 1 END, id DESC",
                new String[]{contains, contains, prefix})) {
            while (c.moveToNext()) list.add(cursorToEvent(c));
        }
        return list;
    }

    /** Sessions of ONE event whose name OR description contains the text. */
    public List<Session> searchSessions(long eventId, String query) {
        String like = likeArg(query, false);
        List<Session> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                "sessions", null,
                "event_id = ? AND (name LIKE ? ESCAPE '\\' OR description LIKE ? ESCAPE '\\')",
                new String[]{String.valueOf(eventId), like, like},
                null, null, "time ASC, id ASC")) {
            while (c.moveToNext()) list.add(cursorToSession(c));
        }
        return list;
    }

    /** Advanced search: exact date and/or organiser contains text. Both given => AND. */
    public List<Event> advancedSearch(String date, String organiser) {
        List<String> clauses = new ArrayList<>();
        List<String> args = new ArrayList<>();
        if (!date.isEmpty()) {
            clauses.add("date = ?");
            args.add(date);
        }
        if (!organiser.isEmpty()) {
            clauses.add("organiser LIKE ? ESCAPE '\\'");
            args.add(likeArg(organiser, false));
        }
        String selection = clauses.isEmpty() ? null : String.join(" AND ", clauses);
        String[] selectionArgs = args.isEmpty() ? null : args.toArray(new String[0]);

        List<Event> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                "events", null, selection, selectionArgs, null, null, "id DESC")) {
            while (c.moveToNext()) list.add(cursorToEvent(c));
        }
        return list;
    }
}

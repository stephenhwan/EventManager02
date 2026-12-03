package com.example.eventmanager;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Uploads all events and sessions to the cloud (Firebase Realtime Database over REST).
 * The work runs on a background thread, so the UI never freezes.
 */
public final class CloudSync {

    private static final String BASE_URL =
            "https://fir-car-e6945-default-rtdb.asia-southeast1.firebasedatabase.app";
    private static final String PREFS = "cloud_sync";
    private static final String KEY_DIRTY = "dirty";

    // One single thread => uploads run one after another and never overlap
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final AtomicInteger PENDING = new AtomicInteger(0); // uploads waiting

    private CloudSync() { }

    /** Thrown (as the failure reason) when there is no internet connection. */
    public static class OfflineException extends Exception {
        public OfflineException() {
            super("No internet connection");
        }
    }

    /** Result of one upload: counts on success, or the error on failure. */
    public static class SyncResult {
        private final int events;
        private final int sessions;
        private final Exception error;

        private SyncResult(int events, int sessions, Exception error) {
            this.events = events;
            this.sessions = sessions;
            this.error = error;
        }

        static SyncResult success(int events, int sessions) {
            return new SyncResult(events, sessions, null);
        }

        static SyncResult failure(Exception error) {
            return new SyncResult(0, 0, error);
        }

        public boolean isSuccess() { return error == null; }
        public int getEvents() { return events; }
        public int getSessions() { return sessions; }
        public Exception getError() { return error; }
    }

    /** Called on the UI thread when an upload finishes. */
    public interface Callback {
        void onDone(SyncResult result);
    }

    /** True when local changes have not reached the cloud yet. */
    public static boolean isDirty(Context context) {
        return prefs(context).getBoolean(KEY_DIRTY, false);
    }

    private static void setDirty(Context context, boolean dirty) {
        prefs(context).edit().putBoolean(KEY_DIRTY, dirty).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void sync(Context context) {
        sync(context, null);
    }

    /**
     * Uploads everything stored on the device (runs in the background, safe to call
     * from the UI thread). The optional callback is invoked on the UI thread.
     */
    public static void sync(Context context, Callback callback) {
        final Context app = context.getApplicationContext();
        setDirty(app, true);   // mark first; the flag is cleared only after a successful upload
        PENDING.incrementAndGet();

        EXECUTOR.execute(() -> {
            SyncResult result;
            if (!NetworkUtils.isOnline(app)) {
                result = SyncResult.failure(new OfflineException());
            } else {
                EventDbHelper db = new EventDbHelper(app);
                try {
                    result = push(db);
                } finally {
                    db.close();
                }
            }

            int remaining = PENDING.decrementAndGet();
            if (result.isSuccess()) {
                if (remaining == 0) setDirty(app, false); // keep the flag while uploads are queued
            } else {
                setDirty(app, true);
            }

            if (callback != null) {
                final SyncResult finalResult = result;
                MAIN_HANDLER.post(() -> callback.onDone(finalResult));
            }
        });
    }

    private static SyncResult push(EventDbHelper db) {
        try {
            List<Event> events = db.getAll();
            int sessionTotal = 0;
            JSONObject root = new JSONObject();

            for (Event e : events) {
                List<Session> sessions = db.getSessionsByEvent(e.getId());
                sessionTotal += sessions.size();

                JSONObject eventJson = new JSONObject();
                eventJson.put("id", e.getId());
                eventJson.put("name", e.getName());
                eventJson.put("date", e.getDate());
                eventJson.put("location", e.getLocation());
                eventJson.put("organiser", e.getOrganiser());
                eventJson.put("type", e.getType());
                eventJson.put("status", e.getStatus());
                eventJson.put("description", e.getDescription());
                eventJson.put("contactEmail", e.getContactEmail());
                eventJson.put("contactPhone", e.getContactPhone());
                eventJson.put("sessionCount", sessions.size());

                if (!sessions.isEmpty()) {
                    JSONObject sessionsJson = new JSONObject();
                    for (Session s : sessions) {
                        JSONObject sessionJson = new JSONObject();
                        sessionJson.put("id", s.getId());
                        sessionJson.put("name", s.getName());
                        sessionJson.put("time", s.getTime());
                        sessionJson.put("speaker", s.getSpeaker());
                        sessionJson.put("room", s.getRoom());
                        sessionJson.put("type", s.getType());
                        sessionJson.put("description", s.getDescription());
                        sessionsJson.put("session_" + s.getId(), sessionJson);
                    }
                    eventJson.put("sessions", sessionsJson);
                }
                // "event_<id>" instead of a plain number: Firebase turns
                // consecutive numeric keys into an array
                root.put("event_" + e.getId(), eventJson);
            }

            httpPut(BASE_URL + "/eventmanager/events.json", root.toString());
            return SyncResult.success(events.size(), sessionTotal);
        } catch (Exception ex) {
            return SyncResult.failure(ex);
        }
    }

    // PUT replaces the whole node with the new data
    // (an empty "{}" removes the node, which is correct when the device has no events left)
    private static void httpPut(String url, String body) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setRequestMethod("PUT");
            conn.setConnectTimeout(10_000);
            conn.setReadTimeout(10_000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code < 200 || code > 299) {
                throw new IOException("HTTP " + code + " " + readAll(conn.getErrorStream()));
            }
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }
}

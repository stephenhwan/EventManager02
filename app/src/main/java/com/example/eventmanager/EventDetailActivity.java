package com.example.eventmanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

/** Full details of one event plus its sessions (with search inside the sessions). */
public class EventDetailActivity extends AppCompatActivity {

    private EventDbHelper db;
    private SessionAdapter adapter;
    private long eventId = -1L;
    private String currentQuery = "";

    private TextView tvName, tvBody, tvHeader, tvNoSessions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
            bar.setTitle(R.string.title_event_detail);
        }

        eventId = getIntent().getLongExtra(Extras.EVENT_ID, -1L);
        if (eventId == -1L) {
            finish();
            return;
        }

        db = new EventDbHelper(this);
        tvName = findViewById(R.id.tvDetailName);
        tvBody = findViewById(R.id.tvDetailBody);
        tvHeader = findViewById(R.id.tvSessionsHeader);
        tvNoSessions = findViewById(R.id.tvNoSessions);

        adapter = new SessionAdapter(session -> {
            Intent intent = new Intent(this, AddEditSessionActivity.class);
            intent.putExtra(Extras.EVENT_ID, eventId);
            intent.putExtra(Extras.SESSION_ID, session.getId());
            startActivity(intent);
        });
        RecyclerView rv = findViewById(R.id.rvSessions);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.fabAddSession).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEditSessionActivity.class);
            intent.putExtra(Extras.EVENT_ID, eventId);
            startActivity(intent);
        });
    }

    // Reload every time the screen is shown again (after editing the event or a session)
    @Override
    protected void onResume() {
        super.onResume();
        if (eventId == -1L) return;

        // The event may have just been deleted on the edit screen => go back to the list
        Event event = db.getById(eventId);
        if (event == null) {
            finish();
            return;
        }

        tvName.setText(event.getName());
        StringBuilder body = new StringBuilder();
        body.append("📅  ").append(event.getDate()).append('\n');
        body.append("📍  ").append(event.getLocation()).append('\n');
        body.append("👤  ").append(event.getOrganiser()).append('\n');
        body.append("🏷  ").append(event.getType()).append("  ·  ").append(event.getStatus());
        if (!event.getContactEmail().isEmpty()) {
            body.append("\n✉️  ").append(event.getContactEmail());
        }
        if (!event.getContactPhone().isEmpty()) {
            body.append("\n📞  ").append(event.getContactPhone());
        }
        if (!event.getDescription().isEmpty()) {
            body.append("\n\n").append(event.getDescription());
        }
        tvBody.setText(body.toString());

        loadSessions();
    }

    private void loadSessions() {
        int total = db.countSessions(eventId);
        boolean searching = !currentQuery.isEmpty();
        List<Session> sessions = searching
                ? db.searchSessions(eventId, currentQuery)
                : db.getSessionsByEvent(eventId);
        adapter.submit(sessions);

        tvHeader.setText(searching
                ? getString(R.string.sessions_found, sessions.size(), total)
                : getString(R.string.sessions_header, total));
        tvNoSessions.setText(searching ? R.string.no_search_results : R.string.no_sessions);
        tvNoSessions.setVisibility(sessions.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_event_detail, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search_sessions);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint(getString(R.string.search_sessions_hint));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText == null ? "" : newText.trim();
                loadSessions();
                return true;
            }
        });
        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) {
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                currentQuery = "";
                loadSessions();
                return true;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_edit_event) {
            Intent intent = new Intent(this, AddEditEventActivity.class);
            intent.putExtra(Extras.EVENT_ID, eventId);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}

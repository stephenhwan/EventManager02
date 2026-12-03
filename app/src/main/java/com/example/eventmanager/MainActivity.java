package com.example.eventmanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

/** Main screen: list of all events, quick search, upload to cloud, advanced search. */
public class MainActivity extends AppCompatActivity {

    private EventDbHelper db;
    private EventAdapter adapter;
    private TextView tvEmpty;
    private String currentQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar bar = getSupportActionBar();
        if (bar != null) bar.setTitle(R.string.title_main);

        db = new EventDbHelper(this);
        tvEmpty = findViewById(R.id.tvEmpty);

        // Tap an event => detail screen (event info + its sessions)
        adapter = new EventAdapter(event -> {
            Intent intent = new Intent(this, EventDetailActivity.class);
            intent.putExtra(Extras.EVENT_ID, event.getId());
            startActivity(intent);
        });
        RecyclerView rv = findViewById(R.id.rvEvents);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.fabAdd).setOnClickListener(v ->
                startActivity(new Intent(this, AddEditEventActivity.class)));
    }

    // Coming back to this screen => reload the data from the database
    @Override
    protected void onResume() {
        super.onResume();
        loadEvents();
        if (CloudSync.isDirty(this)) CloudSync.sync(this);
    }

    // Nothing typed => show everything; otherwise show the search result
    private void loadEvents() {
        List<Event> list = currentQuery.isEmpty() ? db.getAll() : db.searchEvents(currentQuery);
        adapter.submit(list, db.getSessionCounts());
        tvEmpty.setText(currentQuery.isEmpty() ? R.string.empty_events : R.string.no_search_results);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint(getString(R.string.search_events_hint));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false; // let the SearchView hide the keyboard itself
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText == null ? "" : newText.trim();
                loadEvents(); // update the list on every typed letter
                return true;
            }
        });
        // Closing the search box restores the full list
        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) {
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                currentQuery = "";
                loadEvents();
                return true;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_upload) {
            uploadToCloud();
            return true;
        } else if (id == R.id.action_advanced_search) {
            startActivity(new Intent(this, AdvancedSearchActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void uploadToCloud() {
        // 1) Check the network before sending
        if (!NetworkUtils.isOnline(this)) {
            Toast.makeText(this, R.string.no_network, Toast.LENGTH_LONG).show();
            return;
        }
        if (db.getAll().isEmpty()) {
            Toast.makeText(this, R.string.no_events_to_upload, Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, R.string.uploading, Toast.LENGTH_SHORT).show();

        // 2) Send all events + sessions; the result comes back on the UI thread
        CloudSync.sync(this, result -> {
            String msg;
            if (result.isSuccess()) {
                msg = getString(R.string.upload_success, result.getEvents(), result.getSessions());
            } else {
                String reason = result.getError().getMessage();
                msg = getString(R.string.upload_failed, reason != null ? reason : "unknown error");
            }
            Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show();
        });
    }
}

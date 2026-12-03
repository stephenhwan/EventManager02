package com.example.eventmanager;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/** Advanced search: events by date and/or organiser. */
public class AdvancedSearchActivity extends AppCompatActivity {

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.US);

    private EventDbHelper db;
    private EventAdapter adapter;
    private TextInputLayout tilOrganiser;
    private TextInputEditText edtDate, edtOrganiser;
    private TextView tvInfo, tvEmpty;
    private boolean hasSearched = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_advanced_search);

        dateFormat.setLenient(false);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
            bar.setTitle(R.string.title_advanced_search);
        }

        db = new EventDbHelper(this);
        tilOrganiser = findViewById(R.id.tilSearchOrganiser);
        edtDate = findViewById(R.id.edtSearchDate);
        edtOrganiser = findViewById(R.id.edtSearchOrganiser);
        tvInfo = findViewById(R.id.tvSearchInfo);
        tvEmpty = findViewById(R.id.tvSearchEmpty);

        // Tap a result => full details of the event
        adapter = new EventAdapter(event -> {
            Intent intent = new Intent(this, EventDetailActivity.class);
            intent.putExtra(Extras.EVENT_ID, event.getId());
            startActivity(intent);
        });
        RecyclerView rv = findViewById(R.id.rvSearchResults);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        edtDate.setOnClickListener(v -> showDatePicker());
        UiUtils.onTextChanged(edtDate, () -> tilOrganiser.setError(null));
        UiUtils.onTextChanged(edtOrganiser, () -> tilOrganiser.setError(null));
        edtOrganiser.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch();
                return true;
            }
            return false;
        });
        findViewById(R.id.btnRunSearch).setOnClickListener(v -> runSearch());
        findViewById(R.id.btnClearSearch).setOnClickListener(v -> clearSearch());
    }

    // Back from the detail screen (the event may have been edited or deleted) => search again
    @Override
    protected void onResume() {
        super.onResume();
        if (hasSearched) runSearch();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        try {
            cal.setTime(dateFormat.parse(String.valueOf(edtDate.getText())));
        } catch (ParseException ignored) {
            // empty or invalid text: the picker starts on today
        }
        new DatePickerDialog(this, (view, y, m, d) ->
                edtDate.setText(String.format(Locale.US, "%02d/%02d/%04d", d, m + 1, y)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                .show();
    }

    private void runSearch() {
        String date = String.valueOf(edtDate.getText()).trim();
        String organiser = String.valueOf(edtOrganiser.getText()).trim();

        // At least one criterion is required
        if (date.isEmpty() && organiser.isEmpty()) {
            tilOrganiser.setError(getString(R.string.error_enter_criteria));
            return;
        }

        hasSearched = true;
        List<Event> results = db.advancedSearch(date, organiser);
        adapter.submit(results, db.getSessionCounts());
        tvInfo.setText(getString(R.string.search_results_count, results.size()));
        tvEmpty.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void clearSearch() {
        hasSearched = false;
        edtDate.setText("");
        edtOrganiser.setText("");
        tilOrganiser.setError(null);
        adapter.submit(Collections.<Event>emptyList(), new HashMap<Long, Integer>());
        tvInfo.setText("");
        tvEmpty.setVisibility(View.GONE);
    }
}

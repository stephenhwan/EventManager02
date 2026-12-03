package com.example.eventmanager;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Add a new session to an event or edit/delete an existing session. */
public class AddEditSessionActivity extends AppCompatActivity {

    private static final List<String> TYPES = Arrays.asList(
            "Workshop", "Presentation", "Panel Discussion", "Networking", "Keynote", "Others");

    private EventDbHelper db;
    private long eventId = -1L;
    private long sessionId = -1L;

    private TextInputLayout tilName, tilTime;
    private TextInputEditText edtName, edtTime, edtSpeaker, edtRoom, edtDescription;
    private Spinner spType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_session);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
            bar.setTitle(R.string.title_add_session);
        }

        db = new EventDbHelper(this);
        eventId = getIntent().getLongExtra(Extras.EVENT_ID, -1L);
        sessionId = getIntent().getLongExtra(Extras.SESSION_ID, -1L);

        tilName = findViewById(R.id.tilSessionName);
        tilTime = findViewById(R.id.tilSessionTime);
        edtName = findViewById(R.id.edtSessionName);
        edtTime = findViewById(R.id.edtSessionTime);
        edtSpeaker = findViewById(R.id.edtSpeaker);
        edtRoom = findViewById(R.id.edtRoom);
        edtDescription = findViewById(R.id.edtSessionDescription);
        spType = findViewById(R.id.spSessionType);
        TextView tvId = findViewById(R.id.tvSessionId);
        Button btnSave = findViewById(R.id.btnSaveSession);
        Button btnDelete = findViewById(R.id.btnDeleteSession);

        spType.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, TYPES));
        tvId.setText(R.string.session_id_auto);

        // A session_id extra means edit mode
        if (sessionId != -1L) {
            Session s = db.getSessionById(sessionId);
            if (s == null) {
                finish();
                return;
            }
            eventId = s.getEventId();
            if (bar != null) bar.setTitle(R.string.title_edit_session);
            tvId.setText(getString(R.string.session_id_value, s.getId()));
            btnDelete.setVisibility(View.VISIBLE);
            edtName.setText(s.getName());
            edtTime.setText(s.getTime());
            edtSpeaker.setText(s.getSpeaker());
            edtRoom.setText(s.getRoom());
            edtDescription.setText(s.getDescription());
            spType.setSelection(Math.max(0, TYPES.indexOf(s.getType())));
        }

        // Without an event to attach the session to, nothing can be saved
        if (eventId == -1L) {
            finish();
            return;
        }

        UiUtils.onTextChanged(edtName, () -> tilName.setError(null));
        UiUtils.onTextChanged(edtTime, () -> tilTime.setError(null));
        edtTime.setOnClickListener(v -> showTimePicker());
        btnSave.setOnClickListener(v -> save());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private String text(TextInputEditText field) {
        return String.valueOf(field.getText()).trim();
    }

    private void showTimePicker() {
        int hour = 9;
        int minute = 0;
        String current = text(edtTime);
        if (Validators.isValidTime(current)) {
            hour = Integer.parseInt(current.substring(0, 2));
            minute = Integer.parseInt(current.substring(3, 5));
        }
        new TimePickerDialog(this,
                (view, h, m) -> edtTime.setText(String.format(Locale.US, "%02d:%02d", h, m)),
                hour, minute, true) // true = 24-hour format
                .show();
    }

    private void save() {
        String name = text(edtName);
        String time = text(edtTime);

        tilName.setError(name.isEmpty() ? getString(R.string.error_session_name_required) : null);
        tilTime.setError(time.isEmpty() ? getString(R.string.error_session_time_required) : null);
        if (tilName.getError() != null || tilTime.getError() != null) return;

        Session session = new Session(
                sessionId == -1L ? 0 : sessionId,
                eventId, name, time,
                text(edtSpeaker), text(edtRoom),
                (String) spType.getSelectedItem(),
                text(edtDescription));

        if (sessionId == -1L) {
            db.insertSession(session);
            Toast.makeText(this, R.string.toast_session_added, Toast.LENGTH_SHORT).show();
        } else {
            db.updateSession(session);
            Toast.makeText(this, R.string.toast_session_updated, Toast.LENGTH_SHORT).show();
        }
        CloudSync.sync(this);
        finish();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_session_title)
                .setMessage(R.string.delete_session_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    db.deleteSession(sessionId);
                    Toast.makeText(this, R.string.toast_session_deleted, Toast.LENGTH_SHORT).show();
                    CloudSync.sync(this);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}

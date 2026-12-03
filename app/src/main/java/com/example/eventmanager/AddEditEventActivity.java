package com.example.eventmanager;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Add a new event or edit an existing one (validation + confirmation dialog). */
public class AddEditEventActivity extends AppCompatActivity {

    private static final List<String> TYPES =
            Arrays.asList("Conference", "Workshop", "Seminar", "Social", "Other");
    private static final List<String> STATUSES =
            Arrays.asList("Upcoming", "Completed", "Cancelled");

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.US);

    private EventDbHelper db;
    private long eventId = -1L;

    private TextInputLayout tilName, tilDate, tilLocation, tilOrganiser, tilEmail, tilPhone;
    private TextInputEditText edtName, edtDate, edtLocation, edtOrganiser,
            edtDescription, edtEmail, edtPhone;
    private Spinner spType, spStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_event);

        dateFormat.setLenient(false);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
            bar.setTitle(R.string.title_add_event);
        }

        db = new EventDbHelper(this);

        tilName = findViewById(R.id.tilName);
        tilDate = findViewById(R.id.tilDate);
        tilLocation = findViewById(R.id.tilLocation);
        tilOrganiser = findViewById(R.id.tilOrganiser);
        tilEmail = findViewById(R.id.tilEmail);
        tilPhone = findViewById(R.id.tilPhone);
        edtName = findViewById(R.id.edtName);
        edtDate = findViewById(R.id.edtDate);
        edtLocation = findViewById(R.id.edtLocation);
        edtOrganiser = findViewById(R.id.edtOrganiser);
        edtDescription = findViewById(R.id.edtDescription);
        edtEmail = findViewById(R.id.edtEmail);
        edtPhone = findViewById(R.id.edtPhone);
        spType = findViewById(R.id.spType);
        spStatus = findViewById(R.id.spStatus);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnDelete = findViewById(R.id.btnDelete);

        spType.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, TYPES));
        spStatus.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, STATUSES));

        // An event_id extra means edit mode
        eventId = getIntent().getLongExtra(Extras.EVENT_ID, -1L);
        if (eventId != -1L) {
            if (bar != null) bar.setTitle(R.string.title_edit_event);
            btnDelete.setVisibility(View.VISIBLE);
            Event e = db.getById(eventId);
            if (e != null) {
                edtName.setText(e.getName());
                edtDescription.setText(e.getDescription());
                edtEmail.setText(e.getContactEmail());
                edtPhone.setText(e.getContactPhone());
                edtDate.setText(e.getDate());
                edtLocation.setText(e.getLocation());
                edtOrganiser.setText(e.getOrganiser());
                spType.setSelection(Math.max(0, TYPES.indexOf(e.getType())));
                spStatus.setSelection(Math.max(0, STATUSES.indexOf(e.getStatus())));
            }
        }
        setupClearErrorOnTyping(); // works in both add and edit mode

        edtDate.setOnClickListener(v -> showDatePicker());
        btnSave.setOnClickListener(v -> save());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // The red error disappears as soon as the user starts correcting the field
    private void setupClearErrorOnTyping() {
        UiUtils.onTextChanged(edtName, () -> tilName.setError(null));
        UiUtils.onTextChanged(edtLocation, () -> tilLocation.setError(null));
        UiUtils.onTextChanged(edtOrganiser, () -> tilOrganiser.setError(null));
        UiUtils.onTextChanged(edtEmail, () -> tilEmail.setError(null));
        UiUtils.onTextChanged(edtPhone, () -> tilPhone.setError(null));
        UiUtils.onTextChanged(edtDate, () -> {
            tilDate.setError(null);
            // Changing the date can solve a "same name + date" error shown on the name field
            CharSequence nameError = tilName.getError();
            if (nameError != null
                    && nameError.toString().equals(getString(R.string.error_event_duplicate))) {
                tilName.setError(null);
            }
        });
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        try {
            cal.setTime(dateFormat.parse(String.valueOf(edtDate.getText())));
        } catch (ParseException ignored) {
            // empty or invalid text: the picker starts on today
        }
        new DatePickerDialog(this, (view, y, m, d) -> {
            edtDate.setText(String.format(Locale.US, "%02d/%02d/%04d", d, m + 1, y));
            tilDate.setError(null);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private String text(TextInputEditText field) {
        return String.valueOf(field.getText()).trim();
    }

    private void save() {
        String name = text(edtName);
        String date = text(edtDate);
        String location = text(edtLocation);
        String organiser = text(edtOrganiser);
        String description = text(edtDescription);
        String email = text(edtEmail);
        String phone = text(edtPhone);

        // 1) Required fields
        tilName.setError(name.isEmpty() ? getString(R.string.error_name_required) : null);
        if (date.isEmpty()) {
            tilDate.setError(getString(R.string.error_date_required));
        } else if (!Validators.isValidDate(date)) {
            tilDate.setError(getString(R.string.error_date_invalid));
        } else {
            tilDate.setError(null);
        }
        tilLocation.setError(location.isEmpty() ? getString(R.string.error_location_required) : null);
        tilOrganiser.setError(organiser.isEmpty() ? getString(R.string.error_organiser_required) : null);

        // 2) Optional fields: check the format only when the user typed something
        tilEmail.setError(!email.isEmpty() && !Validators.isValidEmail(email)
                ? getString(R.string.error_email_invalid) : null);
        tilPhone.setError(!phone.isEmpty() && !Validators.isValidPhone(phone)
                ? getString(R.string.error_phone_invalid) : null);

        TextInputLayout[] fields = {tilName, tilDate, tilLocation, tilOrganiser, tilEmail, tilPhone};
        for (TextInputLayout field : fields) {
            if (field.getError() != null) return;
        }

        // 3) No two events with the same name and date (ignore the event being edited)
        if (db.existsByNameAndDate(name, date, eventId)) {
            tilName.setError(getString(R.string.error_event_duplicate));
            return;
        }

        Event event = new Event(
                eventId == -1L ? 0 : eventId,
                name, date, location, organiser,
                (String) spType.getSelectedItem(),
                (String) spStatus.getSelectedItem(),
                description, email, phone);

        // 4) Show the details back to the user to confirm (or go back and edit)
        showConfirmation(event);
    }

    private void showConfirmation(Event event) {
        String blank = getString(R.string.value_not_provided);
        String message = getString(R.string.confirm_message,
                event.getName(), event.getDate(), event.getLocation(), event.getOrganiser(),
                event.getType(), event.getStatus(),
                event.getDescription().isEmpty() ? blank : event.getDescription(),
                event.getContactEmail().isEmpty() ? blank : event.getContactEmail(),
                event.getContactPhone().isEmpty() ? blank : event.getContactPhone());

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_title)
                .setMessage(message)
                .setPositiveButton(R.string.confirm, (dialog, which) -> persist(event))
                .setNegativeButton(R.string.edit, null) // closing the dialog => back to the form
                .show();
    }

    private void persist(Event event) {
        if (eventId == -1L) {
            db.insert(event);
            Toast.makeText(this, R.string.toast_event_added, Toast.LENGTH_SHORT).show();
        } else {
            db.update(event);
            Toast.makeText(this, R.string.toast_event_updated, Toast.LENGTH_SHORT).show();
        }
        CloudSync.sync(this);
        finish();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    db.delete(eventId);
                    Toast.makeText(this, R.string.toast_event_deleted, Toast.LENGTH_SHORT).show();
                    CloudSync.sync(this);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}

package com.example.eventmanager;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

/** Small UI helpers shared by several activities. */
public final class UiUtils {

    private UiUtils() { }

    /** Runs the action every time the text of the field changes. */
    public static void onTextChanged(EditText field, Runnable action) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                action.run();
            }
        });
    }
}

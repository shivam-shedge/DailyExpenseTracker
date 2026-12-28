
package com.example.dailyexpensetracker;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.Locale;

public class ReminderSettingsActivity extends AppCompatActivity {

    private Switch switchReminder;
    private TextView txtReminderTime;

    private int selectedHour = 9;
    private int selectedMinute = 0;

    private SharedPreferences preferences;

    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reminder_settings);

        switchReminder = findViewById(R.id.switchReminder);
        txtReminderTime = findViewById(R.id.txtReminderTime);

        Button btnSelectTime = findViewById(R.id.btnSelectTime);
        Button btnSaveReminder = findViewById(R.id.btnSaveReminder);

        preferences = getSharedPreferences(
                "ReminderSettings",
                MODE_PRIVATE
        );

        selectedHour = preferences.getInt("hour", 9);
        selectedMinute = preferences.getInt("minute", 0);

        boolean enabled = preferences.getBoolean(
                "reminder_enabled",
                false
        );

        switchReminder.setChecked(enabled);
        updateReminderTime();

        notificationPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestPermission(),
                        isGranted -> {
                            if (isGranted) {
                                saveAndScheduleReminder();
                            } else {
                                switchReminder.setChecked(false);
                                Toast.makeText(
                                        this,
                                        "Notification permission is required.",
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }
                );

        btnSelectTime.setOnClickListener(v -> {
            TimePickerDialog timePicker =
                    new TimePickerDialog(
                            this,
                            (view, hourOfDay, minute) -> {
                                selectedHour = hourOfDay;
                                selectedMinute = minute;
                                updateReminderTime();
                            },
                            selectedHour,
                            selectedMinute,
                            false
                    );

            timePicker.show();
        });

        btnSaveReminder.setOnClickListener(v -> {

            if (!switchReminder.isChecked()) {
                saveAndScheduleReminder();

            } else if (
                    Build.VERSION.SDK_INT >= 33 &&
                            checkSelfPermission(
                                    Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                );

            } else {
                saveAndScheduleReminder();
            }
        });
    }

    private void updateReminderTime() {
        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.HOUR_OF_DAY, selectedHour);
        calendar.set(Calendar.MINUTE, selectedMinute);

        String time = new java.text.SimpleDateFormat(
                "hh:mm a",
                Locale.getDefault()
        ).format(calendar.getTime());

        txtReminderTime.setText(time);
    }

    private void saveAndScheduleReminder() {

        boolean enabled = switchReminder.isChecked();

        preferences.edit()
                .putBoolean("reminder_enabled", enabled)
                .putInt("hour", selectedHour)
                .putInt("minute", selectedMinute)
                .apply();

        if (enabled) {

            ReminderScheduler.scheduleReminder(
                    this,
                    selectedHour,
                    selectedMinute
            );

            Toast.makeText(
                    this,
                    "Daily reminder enabled!",
                    Toast.LENGTH_SHORT
            ).show();

        } else {

            ReminderScheduler.cancelReminder(this);

            Toast.makeText(
                    this,
                    "Daily reminder disabled!",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}

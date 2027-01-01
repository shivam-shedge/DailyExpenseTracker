package com.example.dailyexpensetracker;

import com.example.dailyexpensetracker.data.CategoryTotal;
import android.os.Bundle;
import android.os.Build;
import android.text.InputType;
import android.widget.*;
import android.content.Intent;
import android.widget.ProgressBar;
import android.content.SharedPreferences;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.pm.PackageManager;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;

import androidx.core.app.NotificationCompat;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dailyexpensetracker.data.Expense;
import com.example.dailyexpensetracker.data.ExpenseDao;
import com.example.dailyexpensetracker.data.ExpenseDatabase;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.ArrayList;


public class MainActivity extends AppCompatActivity {
    private boolean isDarkMode() {
        return getSharedPreferences("AppSettings", MODE_PRIVATE)
                .getBoolean("dark_mode", false);
    }
    private boolean eightyPercentAlertSent = false;
    private boolean hundredPercentAlertSent = false;

    private TextView txtTotal;
    private LinearLayout expenseContainer;
    private ExpenseDao expenseDao;

    private LinearLayout categorySummaryContainer;
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private TextView txtBudgetAmount;
    private TextView txtBudgetSpent;
    private TextView txtBudgetRemaining;
    private ProgressBar budgetProgress;
    private SharedPreferences budgetPreferences;
    private long monthlyBudgetPaise;
    private EditText etSearchExpense;
    private List<Expense> allExpenses = new ArrayList<>();


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        boolean darkMode = getSharedPreferences(
                "AppSettings", MODE_PRIVATE
        ).getBoolean("dark_mode", false);

        AppCompatDelegate.setDefaultNightMode(
                darkMode
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        etSearchExpense = findViewById(R.id.etSearchExpense);

        txtTotal = findViewById(R.id.txtTotal);
        txtBudgetAmount = findViewById(R.id.txtBudgetAmount);
        txtBudgetSpent = findViewById(R.id.txtBudgetSpent);
        txtBudgetRemaining = findViewById(R.id.txtBudgetRemaining);
        budgetProgress = findViewById(R.id.budgetProgress);
        expenseContainer = findViewById(R.id.expenseContainer);
        categorySummaryContainer =
                findViewById(R.id.categorySummaryContainer);

        Button btnAdd = findViewById(R.id.btnAddExpense);

        expenseDao = ExpenseDatabase.getDatabase(this).expenseDao();
        budgetPreferences = getSharedPreferences(
                "BudgetSettings",
                MODE_PRIVATE
        );

        monthlyBudgetPaise = budgetPreferences.getLong(
                "monthlyBudgetPaise",
                0
        );
        TextView btnDarkMode = findViewById(R.id.btnDarkMode);
        btnDarkMode.setOnClickListener(v -> {

            boolean currentMode = getSharedPreferences(
                    "AppSettings", MODE_PRIVATE
            ).getBoolean("dark_mode", false);

            boolean newMode = !currentMode;

            getSharedPreferences("AppSettings", MODE_PRIVATE)
                    .edit()
                    .putBoolean("dark_mode", newMode)
                    .apply();

            AppCompatDelegate.setDefaultNightMode(
                    newMode
                            ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_NO
            );
        });

        TextView btnMenu = findViewById(R.id.btnMenu);

        btnMenu.setOnClickListener(v -> {

            PopupMenu popupMenu = new PopupMenu(MainActivity.this, btnMenu);

            popupMenu.getMenu().add("📊  Monthly Report");
            popupMenu.getMenu().add("🔔  Daily Reminder Settings");
            popupMenu.getMenu().add("ℹ️  About App");

            popupMenu.setOnMenuItemClickListener(item -> {

                String selected = item.getTitle().toString();

                if (selected.contains("Monthly Report")) {

                    Intent intent = new Intent(
                            MainActivity.this, MonthlyReportActivity.class);
                    startActivity(intent);

                } else if (selected.contains("Daily Reminder Settings")) {

                    Intent intent = new Intent(
                            MainActivity.this, ReminderSettingsActivity.class);
                    startActivity(intent);

                } else if (selected.contains("About App")) {

                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Daily Expense Tracker")
                            .setMessage(
                                    "Version: 1.0\n\n" +
                                            "A simple application to manage daily expenses, " +
                                            "track monthly budgets and monitor spending.\n\n" +
                                            "Developer: Shivam Shedge\n\n" +
                                            "Built using Java, Android Studio and Room Database."
                            )
                            .setPositiveButton("OK", null)
                            .show();
                }

                return true;
            });

            popupMenu.show();
        });

        Button btnSetBudget = findViewById(R.id.btnSetBudget);
        btnSetBudget.setOnClickListener(v -> showSetBudgetDialog());

// Search Listener
        etSearchExpense.addTextChangedListener(
                new android.text.TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s, int start, int before, int count) {
                        filterExpenses(s.toString());
                    }

                    @Override
                    public void afterTextChanged(android.text.Editable s) {
                    }
                });

        loadExpenses();
    }

    private void showAddExpenseDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 20, 35, 10);

        EditText amountInput = new EditText(this);
        amountInput.setHint("Amount (₹)");
        amountInput.setInputType(
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        Spinner categorySpinner = new Spinner(this);

        String[] categories = {
                "Food", "Travel", "Supplies",
                "Shopping", "Bills", "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                categories
        );

        categorySpinner.setAdapter(adapter);

        EditText noteInput = new EditText(this);
        noteInput.setHint("Description (optional)");

        layout.addView(amountInput);
        layout.addView(categorySpinner);
        layout.addView(noteInput);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Add New Expense")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String amountText =
                            amountInput.getText().toString().trim();

                    try {
                        double amount = Double.parseDouble(amountText);

                        if (!Double.isFinite(amount) ||
                                amount <= 0 ||
                                amount > 1000000000) {
                            throw new NumberFormatException();
                        }

                        long paise = Math.round(amount * 100);

                        if (paise <= 0) {
                            throw new NumberFormatException();
                        }

                        Expense expense = new Expense(
                                paise,
                                categorySpinner.getSelectedItem().toString(),
                                noteInput.getText().toString().trim(),
                                System.currentTimeMillis()
                        );

                        executor.execute(() -> {
                            expenseDao.insert(expense);
                            runOnUiThread(this::loadExpenses);
                        });

                    } catch (NumberFormatException e) {
                        Toast.makeText(
                                this,
                                "Enter a valid amount",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showSetBudgetDialog() {

        EditText input = new EditText(this);

        input.setHint("Enter monthly budget (₹)");
        input.setInputType(InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL);

        new android.app.AlertDialog.Builder(this)
                .setTitle("Set Monthly Budget")
                .setMessage("Enter your monthly spending limit")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {

                    String value = input.getText().toString().trim();

                    if (value.isEmpty()) {
                        Toast.makeText(this,
                                "Please enter a budget",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        double amount = Double.parseDouble(value);

                        if (amount <= 0) {
                            Toast.makeText(this,
                                    "Enter an amount greater than zero",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }

                        monthlyBudgetPaise = Math.round(amount * 100);

                        budgetPreferences.edit()
                                .putLong("monthlyBudgetPaise",
                                        monthlyBudgetPaise)
                                .apply();

                        updateBudgetDisplay();

                    } catch (NumberFormatException e) {
                        Toast.makeText(this,
                                "Invalid budget amount",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateBudgetDisplay() {

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        long startDate = calendar.getTimeInMillis();

        calendar.add(Calendar.MONTH, 1);
        long endDate = calendar.getTimeInMillis();

        executor.execute(() -> {

            long spent = expenseDao.getMonthlyTotal(
                    startDate, endDate
            );

            long remaining = monthlyBudgetPaise - spent;
            runOnUiThread(() -> checkBudgetAlerts(spent));

            runOnUiThread(() -> {

                txtBudgetAmount.setText(String.format(
                        Locale.getDefault(),
                        "Budget: ₹%,.2f",
                        monthlyBudgetPaise / 100.0
                ));

                txtBudgetSpent.setText(String.format(
                        Locale.getDefault(),
                        "Spent: ₹%,.2f",
                        spent / 100.0
                ));

                txtBudgetRemaining.setText(String.format(
                        Locale.getDefault(),
                        "Remaining: ₹%,.2f",
                        remaining / 100.0
                ));

                int progress = monthlyBudgetPaise > 0
                        ? (int) Math.min(100,
                        (spent * 100.0) / monthlyBudgetPaise)
                        : 0;

                budgetProgress.setProgress(progress);

                if (spent > monthlyBudgetPaise &&
                        monthlyBudgetPaise > 0) {

                    txtBudgetRemaining.setTextColor(0xFFD32F2F);

                } else {
                    txtBudgetRemaining.setTextColor(0xFF15965B);
                }
            });
        });
    }

    private void loadExpenses() {
        executor.execute(() -> {

            List<Expense> expenses = expenseDao.getAllExpenses();

            List<CategoryTotal> categoryTotals =
                    expenseDao.getCategoryTotals();

            final long total = calculateMonthlyTotal(expenses);

            runOnUiThread(() -> {
                allExpenses.clear();
                allExpenses.addAll(expenses);

                txtTotal.setText(String.format(
                        Locale.getDefault(),
                        "₹%,.2f",
                        total / 100.0
                ));

                // Display category summary
                showCategorySummary(categoryTotals);
                updateBudgetDisplay();

                expenseContainer.removeAllViews();

                if (expenses.isEmpty()) {
                    TextView empty = new TextView(this);
                    empty.setText("No expenses yet. Add your first expense!");
                    empty.setTextSize(15);
                    empty.setPadding(5, 20, 5, 20);
                    expenseContainer.addView(empty);
                }

                for (Expense expense : expenses) {
                    addExpenseRow(expense);
                }
            });
        });
    }

    private void filterExpenses(String query) {

        expenseContainer.removeAllViews();

        String searchText = query.toLowerCase().trim();

        int matchCount = 0;

        for (Expense expense : allExpenses) {

            String category = expense.category.toLowerCase();
            String note = expense.note == null
                    ? ""
                    : expense.note.toLowerCase();

            if (category.contains(searchText) ||
                    note.contains(searchText)) {

                addExpenseRow(expense);
                matchCount++;
            }
        }

        if (matchCount == 0) {
            TextView empty = new TextView(this);
            empty.setText("No matching expenses found.");
            empty.setTextSize(15);
            empty.setPadding(5, 20, 5, 20);

            expenseContainer.addView(empty);
        }
    }

    private void showCategorySummary(List<CategoryTotal> totals) {

        categorySummaryContainer.removeAllViews();

        if (totals.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No category data available yet.");
            empty.setTextSize(14);
            empty.setTextColor(0xFF718078);

            categorySummaryContainer.addView(empty);
            return;
        }

        for (CategoryTotal item : totals) {

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(5, 12, 5, 12);

            TextView category = new TextView(this);
            category.setText(item.category);
            category.setTextSize(16);
            category.setTextColor(0xFF173B2B);

            category.setLayoutParams(new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1
            ));

            TextView amount = new TextView(this);
            amount.setText(String.format(
                    Locale.getDefault(),
                    "₹%,.2f",
                    item.total / 100.0
            ));

            amount.setTextSize(16);
            amount.setTextColor(0xFF15965B);
            amount.setTypeface(null, 1);

            row.addView(category);
            row.addView(amount);

            categorySummaryContainer.addView(row);
        }
    }
    private long calculateMonthlyTotal(List<Expense> expenses) {
        long monthlyTotal = 0;

        Calendar now = Calendar.getInstance();
        int month = now.get(Calendar.MONTH);
        int year = now.get(Calendar.YEAR);

        for (Expense expense : expenses) {
            Calendar date = Calendar.getInstance();
            date.setTimeInMillis(expense.dateMillis);

            if (date.get(Calendar.MONTH) == month &&
                    date.get(Calendar.YEAR) == year) {
                monthlyTotal += expense.amountPaise;
            }
        }

        return monthlyTotal;
    }



    private void addExpenseRow(Expense expense) {

        boolean darkMode = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;

        int cardColor = darkMode ? 0xFF1E2B24 : 0xFFFFFFFF;
        int titleColor = darkMode ? 0xFFFFFFFF : 0xFF173B2B;
        int secondaryColor = darkMode ? 0xFFB0BDB4 : 0xFF718078;
        int amountColor = 0xFF15965B;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(18, 16, 18, 16);
        row.setBackgroundColor(cardColor);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, 12);
        row.setLayoutParams(params);

        TextView title = new TextView(this);
        title.setText(expense.category);
        title.setTextSize(17);
        title.setTextColor(titleColor);
        title.setTypeface(null, 1);

        TextView amount = new TextView(this);
        amount.setText(String.format(
                Locale.getDefault(),
                "₹%,.2f",
                expense.amountPaise / 100.0
        ));
        amount.setTextSize(18);
        amount.setTextColor(amountColor);

        TextView note = new TextView(this);
        note.setText(expense.note == null ||
                expense.note.isEmpty()
                ? "No description" : expense.note);
        note.setTextSize(13);
        note.setTextColor(secondaryColor);

        TextView date = new TextView(this);
        date.setText(new SimpleDateFormat(
                "dd MMM yyyy",
                Locale.getDefault()
        ).format(new Date(expense.dateMillis)));
        date.setTextSize(12);
        date.setTextColor(secondaryColor);

        row.addView(title);
        row.addView(amount);
        row.addView(note);
        row.addView(date);

        // Tap to edit expense
        row.setOnClickListener(v -> showEditExpenseDialog(expense));

        // Long press to delete expense
        row.setOnLongClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Delete Expense?")
                    .setMessage("Do you want to delete this expense?")
                    .setPositiveButton("Delete", (d, w) -> {
                        executor.execute(() -> {
                            expenseDao.delete(expense);
                            runOnUiThread(this::loadExpenses);
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();

            return true;
        });

        expenseContainer.addView(row);
    }


    private void showEditExpenseDialog(Expense expense) {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 20, 35, 10);

        EditText amountInput = new EditText(this);
        amountInput.setHint("Amount (₹)");
        amountInput.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        amountInput.setText(String.valueOf(
                expense.amountPaise / 100.0
        ));

        Spinner categorySpinner = new Spinner(this);

        String[] categories = {
                "Food", "Travel", "Supplies",
                "Shopping", "Bills", "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                categories
        );

        categorySpinner.setAdapter(adapter);

        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equals(expense.category)) {
                categorySpinner.setSelection(i);
                break;
            }
        }

        EditText noteInput = new EditText(this);
        noteInput.setHint("Description");
        noteInput.setText(expense.note);

        layout.addView(amountInput);
        layout.addView(categorySpinner);
        layout.addView(noteInput);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Edit Expense")
                .setView(layout)
                .setPositiveButton("Update", (dialog, which) -> {

                    try {
                        double amount = Double.parseDouble(
                                amountInput.getText().toString().trim()
                        );

                        if (!Double.isFinite(amount) ||
                                amount <= 0 ||
                                amount > 1000000000) {
                            throw new NumberFormatException();
                        }

                        long paise = Math.round(amount * 100);

                        if (paise <= 0) {
                            throw new NumberFormatException();
                        }

                        expense.amountPaise = paise;
                        expense.category =
                                categorySpinner.getSelectedItem().toString();
                        expense.note =
                                noteInput.getText().toString().trim();

                        executor.execute(() -> {
                            expenseDao.update(expense);
                            runOnUiThread(this::loadExpenses);
                        });

                        Toast.makeText(
                                this,
                                "Expense updated successfully!",
                                Toast.LENGTH_SHORT
                        ).show();

                    } catch (NumberFormatException e) {
                        Toast.makeText(
                                this,
                                "Enter a valid amount",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    private void showBudgetAlert(String title, String message, int notificationId) {

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(
                        android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        String channelId = "budget_alerts";

        NotificationManager manager =
                (NotificationManager) getSystemService(
                        NOTIFICATION_SERVICE
                );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            channelId,
                            "Monthly Budget Alerts",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription("Monthly spending limit notifications");
            manager.createNotificationChannel(channel);
        }

        Intent openApp = new Intent(
                MainActivity.this,
                MainActivity.class
        );

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        this,
                        notificationId,
                        openApp,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, channelId)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(title)
                        .setContentText(message)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(pendingIntent);

        manager.notify(notificationId, builder.build());
    }

    private void checkBudgetAlerts(long spent) {

        if (monthlyBudgetPaise <= 0) {
            return;
        }

        Calendar calendar = Calendar.getInstance();

        String monthKey = String.format(
                Locale.US,
                "%04d%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1
        );

        SharedPreferences alertPrefs = getSharedPreferences(
                "BudgetAlertSettings",
                MODE_PRIVATE
        );

        String eightyKey = "eighty_" + monthKey;
        String hundredKey = "hundred_" + monthKey;

        boolean eightySent = alertPrefs.getBoolean(eightyKey, false);
        boolean hundredSent = alertPrefs.getBoolean(hundredKey, false);

        // 80% budget warning
        if (spent >= monthlyBudgetPaise * 0.80 && !eightySent) {

            alertPrefs.edit().putBoolean(eightyKey, true).apply();

            showBudgetAlert(
                    "Budget Warning!",
                    "You have used 80% of your monthly budget.",
                    801
            );
        }

        // 100% budget warning
        if (spent >= monthlyBudgetPaise && !hundredSent) {

            alertPrefs.edit().putBoolean(hundredKey, true).apply();

            showBudgetAlert(
                    "Monthly Budget Reached!",
                    "You have reached or exceeded your monthly budget.",
                    1001
            );
        }
    }


}
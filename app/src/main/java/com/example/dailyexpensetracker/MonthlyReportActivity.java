
package com.example.dailyexpensetracker;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dailyexpensetracker.data.CategoryTotal;
import com.example.dailyexpensetracker.data.ExpenseDao;
import com.example.dailyexpensetracker.data.ExpenseDatabase;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.net.Uri;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.content.ContentResolver;
import android.widget.Toast;

import com.example.dailyexpensetracker.data.Expense;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.IOException;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;

public class MonthlyReportActivity extends AppCompatActivity {

    private TextView txtReportMonth;
    private TextView txtMonthlyTotal;
    private TextView txtTransactionCount;
    private TextView txtDailyAverage;
    private Button btnMonthlyPDF;
    private Button btnMonthlyCSV;
    private Button btnAllPDF;
    private Button btnAllCSV;

    private LinearLayout monthlyCategoryContainer;
    private LinearLayout monthlyChartContainer;
    private LinearLayout monthlyComparisonContainer;

    private ExpenseDao expenseDao;
    // Export file launchers
    private androidx.activity.result.ActivityResultLauncher<String>
            pdfLauncher;

    private androidx.activity.result.ActivityResultLauncher<String>
            csvLauncher;

    // Data waiting to be exported
    private List<Expense> pendingExportExpenses = new ArrayList<>();

    private String pendingExportTitle = "";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monthly_report);
        // PDF file saver
        pdfLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.CreateDocument(
                        "application/pdf"
                ),
                uri -> {
                    if (uri != null) {
                        writePdfFile(
                                uri,
                                pendingExportExpenses,
                                pendingExportTitle
                        );
                    }
                }
        );

// CSV file saver
        csvLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.CreateDocument(
                        "text/csv"
                ),
                uri -> {
                    if (uri != null) {
                        writeCsvFile(
                                uri,
                                pendingExportExpenses
                        );
                    }
                }
        );

        txtReportMonth = findViewById(R.id.txtReportMonth);
        txtMonthlyTotal = findViewById(R.id.txtMonthlyTotal);
        txtTransactionCount = findViewById(R.id.txtTransactionCount);
        txtDailyAverage = findViewById(R.id.txtDailyAverage);

        monthlyCategoryContainer =
                findViewById(R.id.monthlyCategoryContainer);

        monthlyChartContainer =
                findViewById(R.id.monthlyChartContainer);

        monthlyComparisonContainer =
                findViewById(R.id.monthlyComparisonContainer);
        btnMonthlyPDF = findViewById(R.id.btnMonthlyPDF);
        btnMonthlyCSV = findViewById(R.id.btnMonthlyCSV);

        btnAllPDF = findViewById(R.id.btnAllPDF);
        btnAllCSV = findViewById(R.id.btnAllCSV);
        // Monthly PDF
        btnMonthlyPDF.setOnClickListener(v ->
                loadExpensesForExport(true, true));

// Monthly CSV
        btnMonthlyCSV.setOnClickListener(v ->
                loadExpensesForExport(true, false));

// All Expenses PDF
        btnAllPDF.setOnClickListener(v ->
                loadExpensesForExport(false, true));

// All Expenses CSV
        btnAllCSV.setOnClickListener(v ->
                loadExpensesForExport(false, false));

        expenseDao = ExpenseDatabase.getDatabase(this).expenseDao();

        loadMonthlyReport();
        loadMonthlyComparison();
    }

    private void loadMonthlyReport() {

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        long startDate = calendar.getTimeInMillis();

        calendar.add(Calendar.MONTH, 1);
        long endDate = calendar.getTimeInMillis();

        Calendar today = Calendar.getInstance();
        int daysElapsed = today.get(Calendar.DAY_OF_MONTH);

        String monthName = new SimpleDateFormat(
                "MMMM yyyy", Locale.getDefault()
        ).format(today.getTime());

        txtReportMonth.setText(monthName);

        executor.execute(() -> {

            long total = expenseDao.getMonthlyTotal(
                    startDate, endDate
            );

            int count = expenseDao.getMonthlyExpenseCount(
                    startDate, endDate
            );

            List<CategoryTotal> categories =
                    expenseDao.getMonthlyCategoryTotals(
                            startDate, endDate
                    );

            double average = daysElapsed > 0
                    ? (total / 100.0) / daysElapsed
                    : 0;

            runOnUiThread(() -> {

                txtMonthlyTotal.setText(String.format(
                        Locale.getDefault(),
                        "₹%,.2f",
                        total / 100.0
                ));

                txtTransactionCount.setText(
                        String.valueOf(count)
                );

                txtDailyAverage.setText(String.format(
                        Locale.getDefault(),
                        "₹%,.2f",
                        average
                ));

                showMonthlyCategories(categories);
            });
        });
    }

    private void loadMonthlyComparison() {

        executor.execute(() -> {

            List<Long> monthlyTotals =
                    new java.util.ArrayList<>();

            List<Calendar> months =
                    new java.util.ArrayList<>();

            Calendar calendar = Calendar.getInstance();

            calendar.set(Calendar.DAY_OF_MONTH, 1);
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            calendar.add(Calendar.MONTH, -5);

            for (int i = 0; i < 6; i++) {

                Calendar monthStart =
                        (Calendar) calendar.clone();

                Calendar monthEnd =
                        (Calendar) calendar.clone();

                monthEnd.add(Calendar.MONTH, 1);

                long total = expenseDao.getMonthlyTotal(
                        monthStart.getTimeInMillis(),
                        monthEnd.getTimeInMillis()
                );

                monthlyTotals.add(total);
                months.add(monthStart);

                calendar.add(Calendar.MONTH, 1);
            }

            runOnUiThread(() -> {

                monthlyComparisonContainer.removeAllViews();

                MonthlyComparisonChartView chart =
                        new MonthlyComparisonChartView(
                                this,
                                monthlyTotals,
                                months
                        );

                monthlyComparisonContainer.addView(chart);
            });
        });
    }

    private void showMonthlyCategories(
            List<CategoryTotal> categories) {

        monthlyCategoryContainer.removeAllViews();
        monthlyChartContainer.removeAllViews();

        CategoryChartView chart =
                new CategoryChartView(this, categories);

        monthlyChartContainer.addView(chart);

        if (categories.isEmpty()) {

            TextView empty = new TextView(this);
            empty.setText("No expenses recorded yet.");
            empty.setTextSize(14);

            monthlyCategoryContainer.addView(empty);
            return;
        }

        for (CategoryTotal item : categories) {

            TextView row = new TextView(this);

            row.setText(item.category + "     ₹" +
                    String.format(
                            Locale.getDefault(),
                            "%,.2f",
                            item.total / 100.0
                    ));

            row.setTextSize(16);
            row.setTextColor(0xFF173B2B);
            row.setPadding(5, 15, 5, 15);

            monthlyCategoryContainer.addView(row);
        }
    }
    private void loadExpensesForExport(
            boolean monthly,
            boolean pdf
    ) {
        executor.execute(() -> {

            List<Expense> expenses;
            String title;

            if (monthly) {

                Calendar calendar = Calendar.getInstance();

                calendar.set(Calendar.DAY_OF_MONTH, 1);
                calendar.set(Calendar.HOUR_OF_DAY, 0);
                calendar.set(Calendar.MINUTE, 0);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);

                long startDate = calendar.getTimeInMillis();

                String monthName = new SimpleDateFormat(
                        "MMMM_yyyy",
                        Locale.getDefault()
                ).format(calendar.getTime());

                calendar.add(Calendar.MONTH, 1);

                long endDate = calendar.getTimeInMillis();

                expenses = expenseDao.getExpensesBetweenDates(
                        startDate,
                        endDate
                );

                title = "Monthly_Expenses_" + monthName;

            } else {

                expenses = expenseDao.getAllExpenses();
                title = "All_Expenses";

            }

            pendingExportExpenses = new ArrayList<>(expenses);
            pendingExportTitle = title;

            runOnUiThread(() -> {

                if (pendingExportExpenses.isEmpty()) {
                    Toast.makeText(
                            this,
                            "No expenses available to export.",
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                if (pdf) {
                    pdfLauncher.launch(title + ".pdf");
                } else {
                    csvLauncher.launch(title + ".csv");
                }

            });

        });
    }
    private void writePdfFile(
            Uri uri,
            List<Expense> expenses,
            String title
    ) {
        PdfDocument document = new PdfDocument();

        Paint paint = new Paint();
        paint.setAntiAlias(true);

        long total = 0;

        for (Expense expense : expenses) {
            total += expense.amountPaise;
        }

        int pageNumber = 1;
        int rowsPerPage = 11;

        try {

            SimpleDateFormat dateFormat =
                    new SimpleDateFormat(
                            "dd-MM-yyyy HH:mm",
                            Locale.getDefault()
                    );

            for (int start = 0;
                 start < expenses.size();
                 start += rowsPerPage) {

                PdfDocument.PageInfo pageInfo =
                        new PdfDocument.PageInfo.Builder(
                                595, 842, pageNumber
                        ).create();

                PdfDocument.Page page =
                        document.startPage(pageInfo);

                Canvas canvas = page.getCanvas();

                // Report title
                paint.setTextSize(22);
                paint.setFakeBoldText(true);
                paint.setColor(0xFF173B2B);

                canvas.drawText(
                        "Daily Expense Tracker",
                        40, 50, paint
                );

                paint.setTextSize(16);

                canvas.drawText(
                        title.replace("_", " "),
                        40, 85, paint
                );

                // Total amount
                paint.setTextSize(15);

                canvas.drawText(
                        "Total: Rs. " +
                                String.format(
                                        Locale.getDefault(),
                                        "%,.2f",
                                        total / 100.0
                                ),
                        40, 120, paint
                );

                paint.setFakeBoldText(false);
                paint.setTextSize(11);

                canvas.drawText(
                        "Date / Category / Note / Amount",
                        40, 155, paint
                );

                int y = 190;

                int end = Math.min(
                        start + rowsPerPage,
                        expenses.size()
                );

                for (int i = start; i < end; i++) {

                    Expense expense = expenses.get(i);

                    String date = dateFormat.format(
                            new Date(expense.dateMillis)
                    );

                    String category = expense.category == null
                            ? ""
                            : expense.category;

                    String note = expense.note == null
                            ? ""
                            : expense.note;

                    paint.setTextSize(12);
                    paint.setFakeBoldText(true);

                    canvas.drawText(
                            date + " - " + category,
                            40, y, paint
                    );

                    paint.setFakeBoldText(false);
                    paint.setTextSize(10);

                    if (note.length() > 55) {
                        note = note.substring(0, 55) + "...";
                    }

                    canvas.drawText(
                            "Note: " + note,
                            40, y + 18, paint
                    );

                    paint.setTextSize(12);
                    paint.setFakeBoldText(true);
                    paint.setTextAlign(Paint.Align.RIGHT);

                    canvas.drawText(
                            "Rs. " + String.format(
                                    Locale.getDefault(),
                                    "%.2f",
                                    expense.amountPaise / 100.0
                            ),
                            555, y, paint
                    );

                    paint.setTextAlign(Paint.Align.LEFT);
                    paint.setFakeBoldText(false);

                    y += 55;
                }

                // Page number
                paint.setTextSize(10);

                canvas.drawText(
                        "Page " + pageNumber,
                        40, 815, paint
                );

                document.finishPage(page);

                pageNumber++;
            }

            OutputStream outputStream =
                    getContentResolver().openOutputStream(uri);

            if (outputStream == null) {
                throw new IOException("Unable to open file.");
            }

            try (OutputStream stream = outputStream) {
                document.writeTo(stream);
            }

            Toast.makeText(
                    this,
                    "PDF exported successfully!",
                    Toast.LENGTH_LONG
            ).show();

        } catch (IOException e) {

            Toast.makeText(
                    this,
                    "PDF export failed: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

        } finally {
            document.close();
        }
    }
    private void writeCsvFile(
            Uri uri,
            List<Expense> expenses
    ) {
        try {

            OutputStream outputStream =
                    getContentResolver().openOutputStream(uri);

            if (outputStream == null) {
                throw new IOException("Unable to open file.");
            }

            try (OutputStreamWriter writer =
                         new OutputStreamWriter(
                                 outputStream,
                                 java.nio.charset.StandardCharsets.UTF_8
                         )) {

                // CSV headings
                writer.write("Date,Category,Note,Amount (INR)\n");

                SimpleDateFormat dateFormat =
                        new SimpleDateFormat(
                                "dd-MM-yyyy HH:mm",
                                Locale.getDefault()
                        );

                for (Expense expense : expenses) {

                    String date = dateFormat.format(
                            new Date(expense.dateMillis)
                    );

                    String category = expense.category == null
                            ? ""
                            : expense.category;

                    String note = expense.note == null
                            ? ""
                            : expense.note;

                    String amount = String.format(
                            Locale.US,
                            "%.2f",
                            expense.amountPaise / 100.0
                    );

                    writer.write(
                            csvEscape(date) + "," +
                                    csvEscape(category) + "," +
                                    csvEscape(note) + "," +
                                    csvEscape(amount) + "\n"
                    );
                }

            }

            Toast.makeText(
                    this,
                    "CSV exported successfully!",
                    Toast.LENGTH_LONG
            ).show();

        } catch (IOException e) {

            Toast.makeText(
                    this,
                    "CSV export failed: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

        }
    }
    private String csvEscape(String value) {

        if (value == null) {
            value = "";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}

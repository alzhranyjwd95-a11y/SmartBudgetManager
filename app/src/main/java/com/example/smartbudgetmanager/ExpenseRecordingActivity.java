package com.example.smartbudgetmanager;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DateFormat;
import java.util.Calendar;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
import java.math.BigDecimal;
import android.database.sqlite.SQLiteException;
import androidx.appcompat.app.AlertDialog;

public class ExpenseRecordingActivity extends AppCompatActivity {
    private final Calendar expenseDate = Calendar.getInstance();
    private Button dateButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_expense_recording);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.expenseScreen), (view, insets) -> {
            Insets padding = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(padding.left, padding.top, padding.right, padding.bottom);
            return insets;
        });

        if (savedInstanceState != null) {
            expenseDate.setTimeInMillis(savedInstanceState.getLong("expenseDate"));
        }

        dateButton = findViewById(R.id.expenseDate);
        updateDateLabel();
        dateButton.setOnClickListener(view -> showDatePicker());
        findViewById(R.id.expenseBack).setOnClickListener(view -> finish());

        Spinner category = findViewById(R.id.expenseCategory);
        List<BudgetCategory> categories;
        try (ExpenseStore store = new ExpenseStore(this)) {
            categories = store.getAllCategories();
        }
        String[] names = {"Food", "Transportation", "Shopping", "Bills", "Entertainment", "Health"};
        String[] icons = {"🍔", "🚗", "🛍️", "🏠", "🎮", "💊"};
        int[] colors = {R.color.category_food, R.color.category_transportation,
                R.color.category_shopping, R.color.category_bills,
                R.color.category_entertainment, R.color.category_health};
        for (int i = 0; i < names.length; i++) {
            final String name = names[i];
            if (categories.stream().noneMatch(item -> name.equalsIgnoreCase(item.getName()))) {
                categories.add(new BudgetCategory(name, 0, 0, icons[i],
                        String.format(java.util.Locale.ROOT, "#%08X", getColor(colors[i]))));
            }
        }
        List<String> labels = new ArrayList<>();
        for (BudgetCategory item : categories) {
            String icon = item.getIcon();
            labels.add(icon == null || icon.isEmpty() ? item.getName() : icon + "  " + item.getName());
        }
        category.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, labels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                return styleCategory(super.getView(position, convertView, parent), position);
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                return styleCategory(super.getDropDownView(position, convertView, parent), position);
            }

            private View styleCategory(View view, int position) {
                TextView label = (TextView) view;
                int padding = getResources().getDimensionPixelSize(R.dimen.spacing_md);
                label.setMinHeight(getResources().getDimensionPixelSize(R.dimen.button_height));
                label.setPaddingRelative(padding, 0, padding, 0);
                label.setGravity(android.view.Gravity.CENTER_VERTICAL);
                label.setTextColor(getColor(R.color.text_primary));
                String color = categories.get(position).getColor();
                int background = getColor(R.color.primary_light);
                if (color != null && !color.trim().isEmpty()) {
                    try {
                        background = android.graphics.Color.parseColor(color.trim());
                    } catch (IllegalArgumentException ignored) {
                        // Some saved categories do not have a valid custom color.
                    }
                }
                label.setBackgroundColor(background);
                return label;
            }
        });

        EditText amount = findViewById(R.id.expenseAmount);
        findViewById(R.id.expenseSave).setOnClickListener(view -> save(amount, categories.get(category.getSelectedItemPosition())));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong("expenseDate", expenseDate.getTimeInMillis());
    }

    private void showDatePicker() {
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, day) -> {
            expenseDate.set(year, month, day);
            updateDateLabel();
        }, expenseDate.get(Calendar.YEAR), expenseDate.get(Calendar.MONTH),
                expenseDate.get(Calendar.DAY_OF_MONTH));
        picker.show();
    }

    private void updateDateLabel() {
        dateButton.setText(DateFormat.getDateInstance(DateFormat.MEDIUM).format(expenseDate.getTime()));
    }

    private void save(EditText amount, BudgetCategory category) {
        String value = amount.getText().toString().trim().replace(',', '.').replace('٫', '.');
        if (!value.matches("\\p{Nd}+(?:\\.\\p{Nd}{1,2})?")
                || new java.math.BigDecimal(value).signum() <= 0) {
            amount.setError(getString(R.string.expense_invalid_amount));
            amount.requestFocus();
            return;
        }

        long minor;
        try {
            minor = new BigDecimal(value).movePointRight(2).longValueExact();
            if (minor > 100_000_000_000L) {
                throw new ArithmeticException();
            }
        } catch (ArithmeticException exception) {
            amount.setError("Enter an amount up to SAR 1,000,000,000.");
            return;
        }
        String date = LocalDate.of(expenseDate.get(Calendar.YEAR),
                expenseDate.get(Calendar.MONTH) + 1, expenseDate.get(Calendar.DAY_OF_MONTH)).toString();
        EditText description = findViewById(R.id.expenseDescription);
        EditText location = findViewById(R.id.expenseLocation);
        String warning;
        try (ExpenseStore store = new ExpenseStore(this)) {
            warning = store.save(category, minor, date, description.getText().toString().trim(),
                    location.getText().toString().trim());
        } catch (SQLiteException exception) {
            Toast.makeText(this, "Could not save the expense.", Toast.LENGTH_LONG).show();
            return;
        }
        if (warning == null) {
            Toast.makeText(this, "Expense saved", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            findViewById(R.id.expenseSave).setEnabled(false);
            AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Expense saved")
                    .setMessage(warning).setPositiveButton(android.R.string.ok, null).create();
            dialog.setOnDismissListener(ignored -> finish());
            dialog.show();
        }
    }
}

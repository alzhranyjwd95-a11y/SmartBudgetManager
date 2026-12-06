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
        category.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item,
                new String[]{"🍔  Food", "🚗  Transportation", "🛍️  Shopping",
                        "🏠  Bills", "🎮  Entertainment", "💊  Health"}) {
            private final int[] colors = {R.color.category_food, R.color.category_transportation,
                    R.color.category_shopping, R.color.category_bills,
                    R.color.category_entertainment, R.color.category_health};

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
                label.setBackgroundColor(getColor(colors[position]));
                return label;
            }
        });

        EditText amount = findViewById(R.id.expenseAmount);
        findViewById(R.id.expenseSave).setOnClickListener(view -> validate(amount));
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

    private void validate(EditText amount) {
        String value = amount.getText().toString().trim().replace(',', '.').replace('٫', '.');
        if (!value.matches("\\p{Nd}+(?:\\.\\p{Nd}{1,2})?")
                || new java.math.BigDecimal(value).signum() <= 0) {
            amount.setError(getString(R.string.expense_invalid_amount));
            amount.requestFocus();
            return;
        }

        Toast.makeText(this, R.string.expense_preview, Toast.LENGTH_SHORT).show();
    }
}

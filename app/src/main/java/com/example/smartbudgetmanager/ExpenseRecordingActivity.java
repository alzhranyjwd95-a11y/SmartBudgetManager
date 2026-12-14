package com.example.smartbudgetmanager;
import android.Manifest;
import android.app.DatePickerDialog;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import android.graphics.Color;

public class ExpenseRecordingActivity extends AppCompatActivity {

    private final Calendar expenseDate = Calendar.getInstance();

    private Button dateButton;
    private EditText amount;
    private EditText description;
    private EditText location;
    private Spinner category;

    private DatabaseHelper databaseHelper;

    // GPS variables
    private LocationManager locationManager;
    private LocationListener locationListener;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    private final List<String> selectableCategoryNames = new ArrayList<>();

    private final String[] categoryNames = {
            "Food",
            "Transportation",
            "Shopping",
            "Bills",
            "Entertainment",
            "Health"
    };

    private final int[] categoryColors = {
            R.color.category_food,
            R.color.category_transportation,
            R.color.category_shopping,
            R.color.category_bills,
            R.color.category_entertainment,
            R.color.category_health
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_expense_recording);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.expenseScreen), (view, insets) -> {

                    Insets padding = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.ime());

                    view.setPadding(
                            padding.left,
                            padding.top,
                            padding.right,
                            padding.bottom);

                    return insets;
                });

        databaseHelper = new DatabaseHelper(this);

        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        if (savedInstanceState != null) {
            expenseDate.setTimeInMillis(
                    savedInstanceState.getLong(
                            "expenseDate",
                            System.currentTimeMillis()));
        }

        dateButton = findViewById(R.id.expenseDate);
        amount = findViewById(R.id.expenseAmount);
        description = findViewById(R.id.expenseDescription);
        location = findViewById(R.id.expenseLocation);
        category = findViewById(R.id.expenseCategory);

        updateDateLabel();

        dateButton.setOnClickListener(view -> showDatePicker());

        findViewById(R.id.expenseBack).setOnClickListener(
                view -> finish());

        setupCategorySpinner();

        findViewById(R.id.expenseSave).setOnClickListener(
                view -> saveExpense());

        setupLocationPermission();
    }

    // ================= GPS =================

    private void setupLocationPermission() {

        locationPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestMultiplePermissions(),
                        permissions -> {

                            boolean fineGranted =
                                    Boolean.TRUE.equals(
                                            permissions.get(
                                                    Manifest.permission.ACCESS_FINE_LOCATION));

                            boolean coarseGranted =
                                    Boolean.TRUE.equals(
                                            permissions.get(
                                                    Manifest.permission.ACCESS_COARSE_LOCATION));

                            if (fineGranted || coarseGranted) {
                                getCurrentLocation();
                            } else {
                                Toast.makeText(
                                        this,
                                        "Location permission denied. You can enter the location manually.",
                                        Toast.LENGTH_LONG).show();
                            }
                        });

        checkLocationPermission();
    }

    private void checkLocationPermission() {

        boolean fineGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        if (fineGranted || coarseGranted) {
            getCurrentLocation();
        } else {
            locationPermissionLauncher.launch(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    });
        }
    }

    private void getCurrentLocation() {

        if (locationManager == null) {
            Toast.makeText(
                    this,
                    "Location service is unavailable",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        boolean fineGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        boolean coarseGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            return;
        }

        try {

            String provider;

            if (fineGranted &&
                    locationManager.isProviderEnabled(
                            LocationManager.GPS_PROVIDER)) {

                provider = LocationManager.GPS_PROVIDER;

            } else if (locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER)) {

                provider = LocationManager.NETWORK_PROVIDER;

            } else if (fineGranted) {

                provider = LocationManager.GPS_PROVIDER;

            } else {

                Toast.makeText(
                        this,
                        "Please enable Location on your device",
                        Toast.LENGTH_LONG).show();
                return;
            }

            Location lastLocation =
                    locationManager.getLastKnownLocation(provider);

            if (lastLocation != null) {
                updateLocationField(lastLocation);
            }

            locationListener = new LocationListener() {

                @Override
                public void onLocationChanged(Location newLocation) {

                    updateLocationField(newLocation);

                    locationManager.removeUpdates(this);
                }

                @Override
                public void onProviderEnabled(String provider) {
                }

                @Override
                public void onProviderDisabled(String provider) {
                }

                @Override
                public void onStatusChanged(
                        String provider,
                        int status,
                        Bundle extras) {
                }
            };

            locationManager.requestLocationUpdates(
                    provider,
                    1000,
                    0,
                    locationListener,
                    Looper.getMainLooper());

        } catch (SecurityException e) {

            Toast.makeText(
                    this,
                    "Location permission is required",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to get current location",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void updateLocationField(Location currentLocation) {

        if (currentLocation == null) {
            return;
        }

        String coordinates = String.format(
                Locale.US,
                "%.6f, %.6f",
                currentLocation.getLatitude(),
                currentLocation.getLongitude());

        location.setText(coordinates);
    }

    // ================= CATEGORY =================

    private void setupCategorySpinner() {

        String[] defaultIcons = {"🍔", "🚗", "🛍️", "🏠", "🎮", "💊"};
        List<String> displayCategories = new ArrayList<>();
        List<Integer> rowColors = new ArrayList<>();
        selectableCategoryNames.clear();

        for (int i = 0; i < categoryNames.length; i++) {
            selectableCategoryNames.add(categoryNames[i]);
            displayCategories.add(defaultIcons[i] + "  " + categoryNames[i]);
            rowColors.add(getColor(categoryColors[i]));
        }

        for (BudgetCategory saved : databaseHelper.getAllCategories()) {
            String name = saved.getName();
            if (name == null || name.trim().isEmpty()) continue;
            int position = 0;
            while (position < selectableCategoryNames.size()
                    && !name.equalsIgnoreCase(selectableCategoryNames.get(position))) {
                position++;
            }

            String icon = saved.getIcon();
            String label = (icon == null || icon.trim().isEmpty() ? "🗂️" : icon) + "  " + name;
            int background = getColor(R.color.surface);
            String color = saved.getColor();
            if (color != null && !color.trim().isEmpty()) {
                try {
                    background = Color.parseColor(color.trim()) | 0xFF000000;
                } catch (IllegalArgumentException ignored) {
                    // Use the current theme surface for invalid saved colors.
                }
            }

            if (position == selectableCategoryNames.size()) {
                selectableCategoryNames.add(name);
                displayCategories.add(label);
                rowColors.add(background);
            } else {
                selectableCategoryNames.set(position, name);
                displayCategories.set(position, label);
                rowColors.set(position, background);
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                displayCategories) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent) {

                return styleCategory(
                        super.getView(position, convertView, parent),
                        position);
            }

            @Override
            public View getDropDownView(
                    int position,
                    View convertView,
                    ViewGroup parent) {

                return styleCategory(
                        super.getDropDownView(position, convertView, parent),
                        position);
            }

            private View styleCategory(View view, int position) {

                TextView label = (TextView) view;

                int padding = getResources()
                        .getDimensionPixelSize(R.dimen.spacing_md);

                label.setMinHeight(
                        getResources().getDimensionPixelSize(
                                R.dimen.button_height));

                label.setPaddingRelative(padding, 0, padding, 0);

                label.setGravity(
                        android.view.Gravity.CENTER_VERTICAL);

                int background = rowColors.get(position);
                label.setTextColor(Color.luminance(background) > 0.179f ? Color.BLACK : Color.WHITE);
                label.setBackgroundColor(background);

                return label;
            }
        };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        category.setAdapter(adapter);
    }

    // ================= DATE =================

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putLong(
                "expenseDate",
                expenseDate.getTimeInMillis());
    }

    private void showDatePicker() {

        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, year, month, day) -> {

                    expenseDate.set(
                            year, month, day, 12, 0, 0);

                    updateDateLabel();
                },
                expenseDate.get(Calendar.YEAR),
                expenseDate.get(Calendar.MONTH),
                expenseDate.get(Calendar.DAY_OF_MONTH));

        picker.show();
    }

    private void updateDateLabel() {

        dateButton.setText(
                DateFormat.getDateInstance(DateFormat.MEDIUM)
                        .format(expenseDate.getTime()));
    }

    // ================= SAVE EXPENSE =================

    private void saveExpense() {

        String value = amount.getText()
                .toString()
                .trim()
                .replace(',', '.')
                .replace('٫', '.');

        if (!value.matches("\\p{Nd}+(?:\\.\\p{Nd}{1,2})?")) {
            amount.setError(
                    getString(R.string.expense_invalid_amount));
            amount.requestFocus();
            return;
        }

        double expenseAmount;

        try {
            expenseAmount = new BigDecimal(value).doubleValue();
        } catch (NumberFormatException e) {
            amount.setError(
                    getString(R.string.expense_invalid_amount));
            amount.requestFocus();
            return;
        }

        if (!Double.isFinite(expenseAmount) || expenseAmount <= 0) {
            amount.setError(
                    getString(R.string.expense_invalid_amount));
            amount.requestFocus();
            return;
        }

        int selectedPosition = category.getSelectedItemPosition();

        if (selectedPosition < 0
                || selectedPosition >= selectableCategoryNames.size()) {

            Toast.makeText(
                    this,
                    "Please select a category",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String selectedCategory = selectableCategoryNames.get(selectedPosition);

        String expenseDescription =
                description.getText().toString().trim();

        String expenseLocation =
                location.getText().toString().trim();

        String expenseDateString = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US).format(expenseDate.getTime());

        long insertedId = databaseHelper.addExpense(
                expenseAmount,
                selectedCategory,
                expenseDateString,
                expenseDescription,
                expenseLocation);

        if (insertedId == -1) {
            Toast.makeText(
                    this,
                    "Unable to save expense",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String status = databaseHelper.getCategorySpendingStatus(selectedCategory, expenseDateString);
        if (status != null) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Expense saved")
                    .setMessage(status)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        } else {
            Toast.makeText(this, checkBudget(selectedCategory, expenseDate), Toast.LENGTH_LONG).show();
        }

        amount.setText("");
        description.setText("");
        location.setText("");
    }

    // ================= BUDGET CHECK =================

    private String checkBudget(
            String selectedCategory,
            Calendar selectedDate) {

        try {
            android.content.SharedPreferences preferences =
                    getSharedPreferences("BudgetData", MODE_PRIVATE);

            String savedData =
                    preferences.getString("budgets", "[]");

            JSONArray budgets = new JSONArray(savedData);

            boolean matchingBudgetFound = false;
            double highestExceeded = 0;
            double lowestRemaining = Double.MAX_VALUE;

            for (int i = 0; i < budgets.length(); i++) {

                JSONObject budget = budgets.getJSONObject(i);

                String budgetCategory =
                        budget.optString("category", "");

                if (!budgetCategory.equalsIgnoreCase(
                        selectedCategory)) {
                    continue;
                }

                double budgetAmount =
                        budget.optDouble("amount", 0);

                if (budgetAmount <= 0) {
                    continue;
                }

                String period =
                        budget.optString("period", "Monthly");

                // New budgets carry a month/year. Preserve old undated records,
                // but do not apply a budget for a different selected period.
                int budgetMonth = budget.optInt("month", 0);
                int budgetYear = budget.optInt("year", 0);
                if (budgetYear > 0 && budgetYear != selectedDate.get(Calendar.YEAR)) continue;
                if (!"Yearly".equalsIgnoreCase(period) && budgetMonth >= 1 && budgetMonth <= 12
                        && budgetMonth != selectedDate.get(Calendar.MONTH) + 1) continue;

                Calendar start =
                        (Calendar) selectedDate.clone();

                Calendar end =
                        (Calendar) selectedDate.clone();

                setPeriodRange(start, end, period);

                SimpleDateFormat formatter =
                        new SimpleDateFormat(
                                "yyyy-MM-dd",
                                Locale.US);

                String startDate = formatter.format(start.getTime());
                String endDate = formatter.format(end.getTime());

                double totalSpent =
                        databaseHelper.getTotalExpenses(
                                selectedCategory,
                                startDate,
                                endDate);

                android.util.Log.d(
                        "EXPENSE_CHECK",
                        "Category: " + selectedCategory
                                + ", Total spent: " + totalSpent
                                + ", Budget: " + budgetAmount
                                + ", Start: " + startDate
                                + ", End: " + endDate
                );

                double remaining = budgetAmount - totalSpent;

                matchingBudgetFound = true;

                if (remaining < 0) {
                    highestExceeded = Math.max(
                            highestExceeded,
                            Math.abs(remaining));
                } else {
                    lowestRemaining = Math.min(
                            lowestRemaining,
                            remaining);
                }
            }

            if (!matchingBudgetFound) {
                return "Expense saved successfully! No budget found for this category.";
            }

            if (highestExceeded > 0) {
                return String.format(
                        Locale.US,
                        "Warning! Budget exceeded by %.2f SAR",
                        highestExceeded);
            }

            if (lowestRemaining != Double.MAX_VALUE) {
                return String.format(
                        Locale.US,
                        "Expense saved! Remaining budget: %.2f SAR",
                        lowestRemaining);
            }

            return "Expense saved successfully!";

        } catch (Exception e) {
            return "Expense saved, but budget check failed.";
        }
    }

    private void setPeriodRange(
            Calendar start,
            Calendar end,
            String period) {

        if ("Weekly".equalsIgnoreCase(period)) {

            start.setFirstDayOfWeek(Calendar.MONDAY);

            int dayOfWeek =
                    start.get(Calendar.DAY_OF_WEEK);

            int difference =
                    (dayOfWeek - Calendar.MONDAY + 7) % 7;

            start.add(Calendar.DAY_OF_MONTH, -difference);

            end.setTimeInMillis(start.getTimeInMillis());
            end.add(Calendar.DAY_OF_MONTH, 6);

        } else if ("Yearly".equalsIgnoreCase(period)) {

            start.set(Calendar.DAY_OF_YEAR, 1);

            end.set(Calendar.MONTH, Calendar.DECEMBER);
            end.set(Calendar.DAY_OF_MONTH, 31);

        } else {

            start.set(Calendar.DAY_OF_MONTH, 1);

            end.set(
                    Calendar.DAY_OF_MONTH,
                    end.getActualMaximum(Calendar.DAY_OF_MONTH));
        }

        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);

        end.set(Calendar.HOUR_OF_DAY, 23);
        end.set(Calendar.MINUTE, 59);
        end.set(Calendar.SECOND, 59);
    }

    // ================= CLEANUP =================

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
        }

        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}

package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SalaryDistributionActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    private TextView tvMonthlyIncome;
    private TextView tvAllocated;
    // These controls are TextViews in XML; View avoids any Button cast at runtime.
    private View btnManual;
    private View btnAutomatic;
    private View btnSaveDistribution;

    private final String[] categoryNames = {
            "Food", "Transportation", "Shopping", "Bills", "Entertainment", "Health"
    };

    private final int[] categoryIds = new int[6];
    private final double[] amounts = new double[6];
    private final TextView[] amountViews = new TextView[6];

    private double monthlyIncome = 0;
    // لا يوجد جدول مستخدمين في قاعدة البيانات الحالية؛ لذلك نستخدم 1 كمعرّف افتراضي
    // عندما لا توجد سجلات دخل بعد.
    private int userId = 1;
    private int currentMonth;
    private int currentYear;
    private boolean manualMode = true;

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_salary_distribution);

        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);

        databaseHelper = new DatabaseHelper(this);

        Calendar calendar = Calendar.getInstance();
        currentMonth = calendar.get(Calendar.MONTH) + 1; // قاعدة البيانات تحفظ الشهر من 1 إلى 12
        currentYear = calendar.get(Calendar.YEAR);

        initializeViews();
        loadIncome();

        // شاشة التوزيع تحتاج هذه الفئات الست. تتم إضافة الناقص فقط دون حذف فئات المستخدم.
        databaseHelper.ensureSalaryCategories();
        loadCategoryIds();
        loadSavedDistribution();

        updateAmounts();
        updateAllocated();
        updateModeButtons();

        btnManual.setOnClickListener(v -> {
            manualMode = true;
            updateModeButtons();
            Toast.makeText(this, "Manual mode: tap a category amount to edit it", Toast.LENGTH_SHORT).show();
        });

        btnAutomatic.setOnClickListener(v -> distributeAutomatically());
        btnSaveDistribution.setOnClickListener(v -> saveDistribution());

        // الضغط على مبلغ الراتب يسمح بإدخاله أو تعديله مباشرة من هذه الشاشة.
        tvMonthlyIncome.setOnClickListener(v -> showMonthlySalaryDialog());
        tvMonthlyIncome.setOnLongClickListener(v -> {
            showMonthlySalaryDialog();
            return true;
        });
    }

    private void initializeViews() {
        tvMonthlyIncome = findViewById(R.id.tvMonthlyIncome);
        tvAllocated = findViewById(R.id.tvAllocated);
        btnManual = findViewById(R.id.btnManual);
        btnAutomatic = findViewById(R.id.btnAutomatic);
        btnSaveDistribution = findViewById(R.id.btnSaveDistribution);

        // يربط زر القائمة إذا كان موجوداً في ملف XML، دون فرض وجوده حتى لا يتعطل البناء.
        int menuButtonId = getResources().getIdentifier("btnMenu", "id", getPackageName());
        if (menuButtonId != 0) {
            View menuButton = findViewById(menuButtonId);
            if (menuButton != null) {
                menuButton.setOnClickListener(v -> NavigationMenu.show(this, v));
            }
        }

        amountViews[0] = findViewById(R.id.tvFoodAmount);
        amountViews[1] = findViewById(R.id.tvTransportationAmount);
        amountViews[2] = findViewById(R.id.tvShoppingAmount);
        amountViews[3] = findViewById(R.id.tvBillsAmount);
        amountViews[4] = findViewById(R.id.tvEntertainmentAmount);
        amountViews[5] = findViewById(R.id.tvHealthAmount);

        for (int i = 0; i < amountViews.length; i++) {
            final int position = i;
            amountViews[i].setOnClickListener(v -> {
                if (manualMode) {
                    showAmountDialog(position);
                } else {
                    Toast.makeText(this, "Switch to Manual to edit amounts", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void loadIncome() {
        List<Income> incomes = databaseHelper.getAllIncome();
        if (incomes != null && !incomes.isEmpty()) {
            userId = incomes.get(0).getUserId();
        }

        // الراتب الذي أدخله المستخدم لهذه الشاشة له أولوية.
        double savedSalary = databaseHelper.getMonthlySalary(userId, currentMonth, currentYear);
        if (savedSalary > 0) {
            monthlyIncome = savedSalary;
        } else {
            // توافق مع سجلات الدخل القديمة في قاعدة البيانات.
            monthlyIncome = databaseHelper.getTotalIncome(userId);
        }

        tvMonthlyIncome.setText("SAR " + formatAmount(monthlyIncome));
        tvMonthlyIncome.setClickable(true);
        tvMonthlyIncome.setFocusable(true);
    }

    private void showMonthlySalaryDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setSingleLine(true);
        input.setHint("Enter monthly salary in SAR");
        if (monthlyIncome > 0) {
            input.setText(String.valueOf(monthlyIncome));
            input.setSelection(input.getText().length());
        }

        new AlertDialog.Builder(this)
                .setTitle("Monthly Income")
                .setMessage("Enter your monthly salary. It will be saved for this month.")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    Double value = parseAmount(input.getText().toString());
                    if (value == null || value <= 0) {
                        Toast.makeText(this, "Enter a valid salary greater than zero", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (getAllocatedTotal() - value > 0.009) {
                        Toast.makeText(this,
                                "Your salary cannot be lower than the amount already allocated. Reduce category amounts first.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    boolean saved = databaseHelper.saveMonthlySalary(userId, currentMonth, currentYear, value);
                    if (saved) {
                        monthlyIncome = value;
                        tvMonthlyIncome.setText("SAR " + formatAmount(monthlyIncome));
                        updateAllocated();
                        Toast.makeText(this, "Monthly salary saved", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Could not save the salary", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadCategoryIds() {
        List<BudgetCategory> categories = databaseHelper.getAllCategories();
        Map<String, Integer> idsByName = new HashMap<>();

        for (BudgetCategory category : categories) {
            if (category.getName() != null) {
                idsByName.put(category.getName().trim().toLowerCase(Locale.ROOT), category.getId());
            }
        }

        for (int i = 0; i < categoryNames.length; i++) {
            Integer id = idsByName.get(categoryNames[i].toLowerCase(Locale.ROOT));
            categoryIds[i] = id == null ? -1 : id;
        }
    }

    private void loadSavedDistribution() {
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = 0;
        }

        List<SalaryDistribution> saved = databaseHelper.getDistributions(
                currentMonth, currentYear, userId);

        for (SalaryDistribution distribution : saved) {
            for (int i = 0; i < categoryIds.length; i++) {
                if (distribution.getCategoryId() == categoryIds[i]) {
                    amounts[i] = distribution.getAmount();
                    break;
                }
            }
        }
    }

    private void showAmountDialog(int index) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setSingleLine(true);
        input.setHint("Enter amount in SAR");
        input.setText(String.valueOf(amounts[index]));
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(this)
                .setTitle(categoryNames[index] + " Amount")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    Double newAmount = parseAmount(input.getText().toString());
                    if (newAmount == null || newAmount < 0) {
                        Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double totalWithoutCurrent = getAllocatedTotal() - amounts[index];
                    if (totalWithoutCurrent + newAmount > monthlyIncome + 0.009) {
                        Toast.makeText(this,
                                "The total allocation cannot exceed your monthly income",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    amounts[index] = newAmount;
                    updateAmounts();
                    updateAllocated();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void distributeAutomatically() {
        if (monthlyIncome <= 0) {
            Toast.makeText(this, "Enter your monthly salary first", Toast.LENGTH_SHORT).show();
            showMonthlySalaryDialog();
            return;
        }

        long totalHalalas = Math.round(monthlyIncome * 100.0);
        long each = totalHalalas / amounts.length;
        long remainder = totalHalalas - (each * amounts.length);

        for (int i = 0; i < amounts.length; i++) {
            long amountInHalalas = each + (i == amounts.length - 1 ? remainder : 0);
            amounts[i] = amountInHalalas / 100.0;
        }

        manualMode = false;
        updateModeButtons();
        updateAmounts();
        updateAllocated();
    }

    private void updateAmounts() {
        for (int i = 0; i < amountViews.length; i++) {
            amountViews[i].setText("SAR " + formatAmount(amounts[i]));
        }
    }

    private void updateAllocated() {
        double allocated = getAllocatedTotal();
        tvAllocated.setText("SAR " + formatAmount(allocated));

        if (allocated > monthlyIncome + 0.009) {
            tvAllocated.setText("SAR " + formatAmount(allocated) + " (Over budget)");
        }
    }

    private double getAllocatedTotal() {
        double total = 0;
        for (double amount : amounts) {
            total += amount;
        }
        return total;
    }

    private void updateModeButtons() {
        btnManual.setAlpha(manualMode ? 1.0f : 0.55f);
        btnAutomatic.setAlpha(manualMode ? 0.55f : 1.0f);
    }

    private void saveDistribution() {
        if (monthlyIncome <= 0) {
            Toast.makeText(this, "Enter your monthly salary first", Toast.LENGTH_LONG).show();
            showMonthlySalaryDialog();
            return;
        }

        for (int id : categoryIds) {
            if (id <= 0) {
                Toast.makeText(this, "Some budget categories are missing. Reopen this screen and try again.",
                        Toast.LENGTH_LONG).show();
                return;
            }
        }

        double allocated = getAllocatedTotal();
        if (allocated > monthlyIncome + 0.009) {
            Toast.makeText(this, "Allocated amount exceeds monthly income", Toast.LENGTH_LONG).show();
            return;
        }

        databaseHelper.deleteDistributions(currentMonth, currentYear, userId);

        for (int i = 0; i < amounts.length; i++) {
            double percentage = monthlyIncome == 0 ? 0 : (amounts[i] / monthlyIncome) * 100.0;
            SalaryDistribution distribution = new SalaryDistribution(
                    userId, categoryIds[i], percentage, amounts[i], currentMonth, currentYear);
            databaseHelper.addDistribution(distribution);
        }

        Toast.makeText(this, "Salary distribution saved successfully", Toast.LENGTH_SHORT).show();
        loadSavedDistribution();
        updateAmounts();
        updateAllocated();
    }

    private Double parseAmount(String rawValue) {
        if (rawValue == null) return null;
        String value = rawValue.trim().replace(',', '.').replace('٫', '.');
        if (value.isEmpty()) return null;
        try {
            double parsed = Double.parseDouble(value);
            if (Double.isNaN(parsed) || Double.isInfinite(parsed)) return null;
            return parsed;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String formatAmount(double amount) {
        return currencyFormat.format(amount);
    }
}

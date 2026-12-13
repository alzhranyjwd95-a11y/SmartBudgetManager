package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

public class CategoriesActivity extends AppCompatActivity {

    DatabaseHelper db;
    EditText etCategoryName, etPlannedAmount, etSpendingLimit;
    Button btnSaveCategory;
    TextView tvFormTitle, tvNoCategories;
    LinearLayout categoriesContainer;

    // رقم الفئة اللي نعدلها (-1 يعني إضافة فئة جديدة)
    int editingId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_categories);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // ربط العناصر بالتصميم
        etCategoryName = findViewById(R.id.etCategoryName);
        etPlannedAmount = findViewById(R.id.etPlannedAmount);
        etSpendingLimit = findViewById(R.id.etSpendingLimit);
        btnSaveCategory = findViewById(R.id.btnSaveCategory);
        tvFormTitle = findViewById(R.id.tvFormTitle);
        tvNoCategories = findViewById(R.id.tvNoCategories);
        categoriesContainer = findViewById(R.id.categoriesContainer);

        // القائمة الجانبية + قائمة الخيارات
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));
        findViewById(R.id.btnMoreMenu).setOnClickListener(v ->
                AppBarMenu.show(this, v));

        // قاعدة البيانات
        db = new DatabaseHelper(this);

        // زر الحفظ
        btnSaveCategory.setOnClickListener(v -> saveCategory());

        // عرض الفئات المحفوظة
        showCategories();
    }

    // حفظ فئة جديدة أو تعديل فئة
    private void saveCategory() {
        String name = etCategoryName.getText().toString().trim();
        String plannedText = etPlannedAmount.getText().toString().trim();
        String limitText = etSpendingLimit.getText().toString().trim();

        if (name.isEmpty() || plannedText.isEmpty()) {
            Toast.makeText(this, "Please enter name and planned amount", Toast.LENGTH_SHORT).show();
            return;
        }

        double planned;
        double limit;
        try {
            planned = Double.parseDouble(plannedText);
            // إذا ما كتب حد الصرف، نخليه نفس المبلغ المخطط
            limit = limitText.isEmpty() ? planned : Double.parseDouble(limitText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter a valid number", Toast.LENGTH_SHORT).show();
            return;
        }

        BudgetCategory category = new BudgetCategory(name, planned, limit, "", "");

        if (editingId == -1) {
            db.addCategory(category);
            Toast.makeText(this, "Category added", Toast.LENGTH_SHORT).show();
        } else {
            category.setId(editingId);
            db.updateCategory(category);
            Toast.makeText(this, "Category updated", Toast.LENGTH_SHORT).show();
        }

        clearForm();
        showCategories();
    }

    // عرض كل الفئات من SQLite
    private void showCategories() {
        categoriesContainer.removeAllViews();

        List<BudgetCategory> categories = db.getAllCategories();

        if (categories.isEmpty()) {
            tvNoCategories.setVisibility(View.VISIBLE);
        } else {
            tvNoCategories.setVisibility(View.GONE);
        }

        for (BudgetCategory category : categories) {
            // صف فيه: بيانات الفئة + زر Edit + زر Delete
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 16, 0, 16);

            // بيانات الفئة
            TextView info = new TextView(this);
            info.setText(category.getName()
                    + "\nPlanned: " + category.getPlannedAmount() + " SAR"
                    + "\nLimit: " + category.getSpendingLimit() + " SAR");
            info.setTextColor(getColor(R.color.text_primary));
            info.setTextSize(15);
            row.addView(info, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            // زر Edit
            TextView btnEdit = createRowButton("Edit", R.color.primary);
            btnEdit.setOnClickListener(v -> startEdit(category));
            row.addView(btnEdit);

            // زر Delete
            TextView btnDelete = createRowButton("Delete", R.color.expense_red);
            btnDelete.setOnClickListener(v -> confirmDelete(category));
            row.addView(btnDelete);

            categoriesContainer.addView(row);
        }
    }

    // زر صغير داخل صف الفئة
    private TextView createRowButton(String text, int colorRes) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextColor(getColor(colorRes));
        button.setTextSize(15);
        button.setTypeface(null, android.graphics.Typeface.BOLD);
        button.setPadding(24, 16, 24, 16);
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    // نعبي الخانات ببيانات الفئة عشان نعدلها
    private void startEdit(BudgetCategory category) {
        editingId = category.getId();
        etCategoryName.setText(category.getName());
        etPlannedAmount.setText(String.valueOf(category.getPlannedAmount()));
        etSpendingLimit.setText(String.valueOf(category.getSpendingLimit()));
        tvFormTitle.setText("Edit Category");
        btnSaveCategory.setText("Update Category");
    }

    // نافذة تأكيد قبل الحذف
    private void confirmDelete(BudgetCategory category) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Category")
                .setMessage("Delete \"" + category.getName() + "\"?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.deleteCategory(category.getId());
                    if (editingId == category.getId()) {
                        clearForm();
                    }
                    showCategories();
                    Toast.makeText(this, "Category deleted", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    // نرجع الخانات فاضية
    private void clearForm() {
        editingId = -1;
        etCategoryName.setText("");
        etPlannedAmount.setText("");
        etSpendingLimit.setText("");
        tvFormTitle.setText("Add Category");
        btnSaveCategory.setText("Save Category");
    }
}

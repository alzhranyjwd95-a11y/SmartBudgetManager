package com.example.smartbudgetmanager;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    LinearLayout categoriesContainer, iconsContainer, colorsContainer;

    // رقم الفئة اللي نعدلها (-1 يعني إضافة فئة جديدة)
    int editingId = -1;

    // ميزة مجموعة 12: الأيقونات والألوان اللي يختار منها المستخدم
    final String[] ICONS = {"🍔", "🚗", "🛍️", "💡", "🎮", "💊", "🎓", "🏠", "✈️", "💰"};
    final String[] COLORS = {"#F4A261", "#4A90E2", "#E76F93", "#43A66B",
            "#9B6BD3", "#E5534B", "#3BB3B3", "#8D6E63"};

    // الأيقونة واللون المختارين حاليًا
    String selectedIcon = ICONS[0];
    String selectedColor = COLORS[0];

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
        iconsContainer = findViewById(R.id.iconsContainer);
        colorsContainer = findViewById(R.id.colorsContainer);

        // القائمة الجانبية + قائمة الخيارات
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));
        findViewById(R.id.btnMoreMenu).setOnClickListener(v ->
                AppBarMenu.show(this, v));

        // قاعدة البيانات
        db = new DatabaseHelper(this);

        // زر الحفظ
        btnSaveCategory.setOnClickListener(v -> saveCategory());

        // نعرض الأيقونات والألوان للاختيار
        showIconChoices();
        showColorChoices();

        // عرض الفئات المحفوظة
        showCategories();
    }

    // ===== ميزة مجموعة 12: اختيار الأيقونة =====
    private void showIconChoices() {
        iconsContainer.removeAllViews();

        for (String icon : ICONS) {
            TextView iconView = new TextView(this);
            iconView.setText(icon);
            iconView.setTextSize(24);
            iconView.setGravity(Gravity.CENTER);

            // الأيقونة المختارة يطلع حولها إطار بلون التطبيق
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            if (icon.equals(selectedIcon)) {
                bg.setColor(getColor(R.color.primary_light));
                bg.setStroke(dp(2), getColor(R.color.primary));
            } else {
                bg.setColor(Color.TRANSPARENT);
            }
            iconView.setBackground(bg);

            iconView.setOnClickListener(v -> {
                selectedIcon = icon;
                showIconChoices();
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(48), dp(48));
            params.setMarginEnd(dp(8));
            iconsContainer.addView(iconView, params);
        }
    }

    // ===== ميزة مجموعة 12: اختيار اللون =====
    private void showColorChoices() {
        colorsContainer.removeAllViews();

        for (String color : COLORS) {
            View circle = new View(this);

            // دائرة باللون، والمختارة يطلع حولها إطار
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(Color.parseColor(color));
            if (color.equals(selectedColor)) {
                bg.setStroke(dp(3), getColor(R.color.text_primary));
            }
            circle.setBackground(bg);

            circle.setOnClickListener(v -> {
                selectedColor = color;
                showColorChoices();
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(38), dp(38));
            params.setMarginEnd(dp(10));
            colorsContainer.addView(circle, params);
        }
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

        // نحفظ الأيقونة واللون المختارين مع الفئة
        BudgetCategory category = new BudgetCategory(name, planned, limit, selectedIcon, selectedColor);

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
            int color = categoryColor(category);

            // صف فيه: أيقونة ملونة + بيانات الفئة + زر Edit + زر Delete
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 16, 0, 16);

            // الأيقونة داخل دائرة بلون الفئة
            TextView iconView = new TextView(this);
            iconView.setText(categoryIcon(category));
            iconView.setTextSize(22);
            iconView.setGravity(Gravity.CENTER);
            GradientDrawable iconBg = new GradientDrawable();
            iconBg.setShape(GradientDrawable.OVAL);
            iconBg.setColor(color);
            iconView.setBackground(iconBg);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(46), dp(46));
            iconParams.setMarginEnd(dp(12));
            row.addView(iconView, iconParams);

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

    // أيقونة الفئة (لو الفئة قديمة وما لها أيقونة نحط 🗂️)
    private String categoryIcon(BudgetCategory category) {
        String icon = category.getIcon();
        if (icon == null || icon.isEmpty()) {
            return "🗂️";
        }
        return icon;
    }

    // لون الفئة (لو ما لها لون، أو اللون غلط، نحط لون التطبيق الفاتح)
    private int categoryColor(BudgetCategory category) {
        try {
            return Color.parseColor(category.getColor());
        } catch (Exception e) {
            return getColor(R.color.primary_light);
        }
    }

    // نحول dp لـ pixels عشان المقاسات تطلع نفسها في كل الجوالات
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    // زر صغير داخل صف الفئة
    private TextView createRowButton(String text, int colorRes) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextColor(getColor(colorRes));
        button.setTextSize(15);
        button.setTypeface(null, Typeface.BOLD);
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

        // نختار أيقونة ولون الفئة اللي نعدلها
        if (category.getIcon() != null && !category.getIcon().isEmpty()) {
            selectedIcon = category.getIcon();
        }
        if (category.getColor() != null && !category.getColor().isEmpty()) {
            selectedColor = category.getColor();
        }
        showIconChoices();
        showColorChoices();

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

        // نرجع الأيقونة واللون للأول
        selectedIcon = ICONS[0];
        selectedColor = COLORS[0];
        showIconChoices();
        showColorChoices();

        tvFormTitle.setText("Add Category");
        btnSaveCategory.setText("Save Category");
    }
}
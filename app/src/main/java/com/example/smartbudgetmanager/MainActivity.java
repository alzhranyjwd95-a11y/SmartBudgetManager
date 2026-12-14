
package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.content.Intent;
import android.widget.ScrollView;
import android.widget.Toast;
import android.hardware.Sensor;
import android.widget.TextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private ScrollView homeScrollView;

    // Accelerometer
    private SensorManager sensorManager;
    private Sensor accelerometer;

    private float lastX, lastY, lastZ;
    private boolean firstReading = true;
    private long lastShakeTime = 0;

    private static final float SHAKE_THRESHOLD = 12.0f;
    private static final long SHAKE_COOLDOWN = 1500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                getSharedPreferences("AppSettings", MODE_PRIVATE).getBoolean("darkMode", false)
                        ? androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
                        : androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
// Display Firebase user name
        TextView tvWelcomeUser = findViewById(R.id.tvWelcomeUser);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser != null) {

            String userName = currentUser.getDisplayName();

            if (userName != null && !userName.trim().isEmpty()) {
                tvWelcomeUser.setText("Welcome back, " + userName + "!");
            } else {
                tvWelcomeUser.setText("Welcome back!");
            }
        }
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                });

        homeScrollView = findViewById(R.id.homeScrollView);

        setupClickListeners();

        // Initialize Accelerometer
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(
                    Sensor.TYPE_ACCELEROMETER);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        // نحدث اسم المستخدم كل ما نرجع للصفحة
        TextView tvWelcomeUser = findViewById(R.id.tvWelcomeUser);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String userName = currentUser.getDisplayName();
            if (userName != null && !userName.trim().isEmpty()) {
                tvWelcomeUser.setText("Welcome back, " + userName + "!");
            } else {
                tvWelcomeUser.setText("Welcome back!");
            }
        }

        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(
                    this,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        if (firstReading) {
            lastX = x;
            lastY = y;
            lastZ = z;
            firstReading = false;
            return;
        }

        float deltaX = Math.abs(x - lastX);
        float deltaY = Math.abs(y - lastY);
        float deltaZ = Math.abs(z - lastZ);

        lastX = x;
        lastY = y;
        lastZ = z;

        float acceleration = deltaX + deltaY + deltaZ;

        long currentTime = System.currentTimeMillis();

        if (acceleration > SHAKE_THRESHOLD
                && currentTime - lastShakeTime > SHAKE_COOLDOWN) {

            lastShakeTime = currentTime;

            startActivity(new Intent(
                    MainActivity.this,
                    ExpenseRecordingActivity.class
            ));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No action needed
    }

    private void setupClickListeners() {

        // Side Menu
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));

        findViewById(R.id.btnMoreMenu).setOnClickListener(v -> AppBarMenu.show(this, v));

        // Notifications
        findViewById(R.id.btnNotifications).setOnClickListener(v ->
                showMessage("No new notifications"));

        // Create Budget
        findViewById(R.id.btnCreateBudget).setOnClickListener(v ->
                NavigationMenu.open(this, BudgetCreationActivity.class));

        // My Budgets
        findViewById(R.id.btnMyBudgets).setOnClickListener(v ->
                NavigationMenu.open(this, MyBudgetsActivity.class));

        // Distribute Salary
        findViewById(R.id.btnDistributeSalary).setOnClickListener(v ->
                NavigationMenu.open(this, SalaryDistributionActivity.class));

        // Add Expense
        findViewById(R.id.btnAddExpense).setOnClickListener(v ->
                NavigationMenu.open(this, ExpenseRecordingActivity.class));

        // Dashboard
        findViewById(R.id.btnDashboard).setOnClickListener(v ->
                NavigationMenu.open(this, DashboardActivity.class));

        // Financial Tips
        findViewById(R.id.btnExploreTips).setOnClickListener(v ->
                showTips());

        // Bottom Navigation - Home
        findViewById(R.id.navHome).setOnClickListener(v ->
                homeScrollView.smoothScrollTo(0, 0));

        // Bottom Navigation - Dashboard
        findViewById(R.id.navDashboard).setOnClickListener(v ->
                NavigationMenu.open(this, DashboardActivity.class));

        // Bottom Navigation - Tips
        findViewById(R.id.navTips).setOnClickListener(v ->
                showTips());

        // Bottom Navigation - Settings
        findViewById(R.id.navSettings).setOnClickListener(v ->
                NavigationMenu.open(this, SettingsActivity.class));
    }

    private void showTips() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Financial Tips")
                .setMessage("Set a monthly spending limit for each category. Review your dashboard "
                        + "regularly and adjust planned amounts when your spending changes.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}

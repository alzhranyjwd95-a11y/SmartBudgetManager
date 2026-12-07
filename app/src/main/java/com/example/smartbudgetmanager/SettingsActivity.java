package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SettingsActivity extends AppCompatActivity {

    EditText etName, etEmail;
    Spinner spCurrency;
    Switch swNotifications, swSensors;
    Button btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // ربط العناصر بالتصميم
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        spCurrency = findViewById(R.id.spCurrency);
        swNotifications = findViewById(R.id.swNotifications);
        swSensors = findViewById(R.id.swSensors);
        btnSave = findViewById(R.id.btnSave);

        // القائمة الجانبية
        findViewById(R.id.btnMenu).setOnClickListener(v ->
                NavigationMenu.show(this, v));

        // قائمة الخيارات (App Bar Menu)
        findViewById(R.id.btnMoreMenu).setOnClickListener(v ->
                AppBarMenu.show(this, v));

        // سويتش التنبيهات
        swNotifications.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    Toast.makeText(SettingsActivity.this, "Notifications ON", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(SettingsActivity.this, "Notifications OFF", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // سويتش الحساسات
        swSensors.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    Toast.makeText(SettingsActivity.this, "Sensors ON", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(SettingsActivity.this, "Sensors OFF", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // زر الحفظ
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim();
                String email = etEmail.getText().toString().trim();
                String currency = spCurrency.getSelectedItem().toString();

                if (name.isEmpty() || email.isEmpty()) {
                    Toast.makeText(SettingsActivity.this, "Please enter name and email", Toast.LENGTH_SHORT).show();
                    return;
                }

                Toast.makeText(SettingsActivity.this, "Saved: " + name + " (" + currency + ")", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
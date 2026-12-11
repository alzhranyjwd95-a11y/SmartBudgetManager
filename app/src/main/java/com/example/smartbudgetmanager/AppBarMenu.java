package com.example.smartbudgetmanager;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.MenuItem;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;

public class AppBarMenu {

    // يفتح القائمة تحت زر ⋮
    public static void show(Activity activity, View anchor) {

        PopupMenu popup = new PopupMenu(activity, anchor);
        popup.getMenuInflater().inflate(R.menu.app_bar_menu, popup.getMenu());

        // نقرأ الإعدادات المحفوظة
        SharedPreferences prefs =
                activity.getSharedPreferences("AppSettings", Activity.MODE_PRIVATE);

        boolean notificationsOn = prefs.getBoolean("notifications", true);
        boolean darkModeOn = prefs.getBoolean("darkMode", false);

        popup.getMenu().findItem(R.id.menuNotifications).setChecked(notificationsOn);
        popup.getMenu().findItem(R.id.menuDarkMode).setChecked(darkModeOn);

        // لما المستخدم يضغط خيار
        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {

                int id = item.getItemId();

                // 1. Settings
                if (id == R.id.menuSettings) {
                    if (!(activity instanceof SettingsActivity)) {
                        Intent intent = new Intent(activity, SettingsActivity.class);
                        activity.startActivity(intent);
                    } else {
                        Toast.makeText(activity, "You are already in Settings",
                                Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }

                // 2. About
                else if (id == R.id.menuAbout) {
                    new AlertDialog.Builder(activity)
                            .setTitle("About")
                            .setMessage("Smart Budget Manager\nVersion 1.0\n\n"
                                    + "An app to manage your budget, expenses and savings.")
                            .setPositiveButton("OK", null)
                            .show();
                    return true;
                }

                // 3. Reports
                else if (id == R.id.menuReports) {
                    Toast.makeText(activity, "Reports: coming soon",
                            Toast.LENGTH_SHORT).show();
                    return true;
                }

                // 4. Notifications
                else if (id == R.id.menuNotifications) {
                    boolean newValue = !item.isChecked();
                    item.setChecked(newValue);
                    prefs.edit().putBoolean("notifications", newValue).apply();

                    if (newValue) {
                        Toast.makeText(activity, "Notifications ON",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(activity, "Notifications OFF",
                                Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }

                // 5. Dark Mode
                else if (id == R.id.menuDarkMode) {
                    boolean newValue = !item.isChecked();
                    item.setChecked(newValue);
                    prefs.edit().putBoolean("darkMode", newValue).apply();

                    if (newValue) {
                        AppCompatDelegate.setDefaultNightMode(
                                AppCompatDelegate.MODE_NIGHT_YES);
                    } else {
                        AppCompatDelegate.setDefaultNightMode(
                                AppCompatDelegate.MODE_NIGHT_NO);
                    }
                    return true;
                }

                return false;
            }
        });

        popup.show();
    }
}
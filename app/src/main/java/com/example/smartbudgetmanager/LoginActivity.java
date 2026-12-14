package com.example.smartbudgetmanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class LoginActivity extends AppCompatActivity {

    private EditText etName, etEmail, etPassword;
    private Button btnLogin, btnRegister;
    private TextView tvTitle, tvSubtitle;

    private FirebaseAuth mAuth;
    private boolean isRegisterMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();

        // Check if user is already logged in
        if (mAuth.getCurrentUser() != null) {
            openMainActivity();
            return;
        }

        // Initialize views
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        tvTitle = findViewById(R.id.tvTitle);
        tvSubtitle = findViewById(R.id.tvSubtitle);

        // Login button
        btnLogin.setOnClickListener(v -> loginUser());

        // Register button
        btnRegister.setOnClickListener(v -> toggleMode());
    }

    private void toggleMode() {

        isRegisterMode = !isRegisterMode;

        if (isRegisterMode) {

            tvTitle.setText("Create Account");
            tvSubtitle.setText("Create your Smart Budget account");

            etName.setVisibility(View.VISIBLE);

            btnLogin.setText("Create Account");
            btnRegister.setText("Already have an account? Login");

        } else {

            tvTitle.setText("Welcome Back");
            tvSubtitle.setText("Login to manage your budget");

            etName.setVisibility(View.GONE);

            btnLogin.setText("Login");
            btnRegister.setText("Create New Account");
        }
    }

    private void loginUser() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Enter your email");
            etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Enter your password");
            etPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            return;
        }

        btnLogin.setEnabled(false);

        if (isRegisterMode) {
            createAccount(email, password);
        } else {
            signIn(email, password);
        }
    }

    private void createAccount(String email, String password) {

        String name = etName.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            etName.setError("Enter your name");
            etName.requestFocus();
            btnLogin.setEnabled(true);
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        FirebaseUser user = mAuth.getCurrentUser();

                        if (user != null) {

                            UserProfileChangeRequest profileUpdates =
                                    new UserProfileChangeRequest.Builder()
                                            .setDisplayName(name)
                                            .build();

                            user.updateProfile(profileUpdates)
                                    .addOnCompleteListener(profileTask -> {

                                        if (profileTask.isSuccessful()) {
                                            Toast.makeText(this,
                                                    "Account created successfully!",
                                                    Toast.LENGTH_SHORT).show();

                                            openMainActivity();
                                        } else {
                                            btnLogin.setEnabled(true);
                                            Toast.makeText(this,
                                                    "Account created, but name could not be saved.",
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    });
                        }

                    } else {

                        btnLogin.setEnabled(true);

                        Toast.makeText(this,
                                "Registration failed: " +
                                        task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void signIn(String email, String password) {

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    btnLogin.setEnabled(true);

                    if (task.isSuccessful()) {

                        Toast.makeText(this,
                                "Login successful!",
                                Toast.LENGTH_SHORT).show();

                        openMainActivity();

                    } else {

                        Toast.makeText(this,
                                "Login failed: " +
                                        task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void openMainActivity() {

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}

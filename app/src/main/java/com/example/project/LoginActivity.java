package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {
    private TextInputEditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvForgotPassword;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (mAuth.getCurrentUser() != null) {
            startActivity(new Intent(LoginActivity.this, DashboardActivity.class));
            finish();
            return;
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnLogin.setOnClickListener(v -> loginUser());
        tvForgotPassword.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class)));
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            return;
        }

        btnLogin.setEnabled(false);
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    btnLogin.setEnabled(true);
                    if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                        // Strict Firebase Authentication Success!
                        String uid = mAuth.getCurrentUser().getUid();

                        db.collection("users").document(uid).get()
                                .addOnSuccessListener(doc -> {
                                    String role = "Student";
                                    if (doc.exists()) {
                                        StudentProfile profile = doc.toObject(StudentProfile.class);
                                        if (profile != null && profile.getRole() != null && !profile.getRole().trim().isEmpty()) {
                                            role = profile.getRole();
                                        }
                                    }

                                    String lowerEmail = email.toLowerCase();
                                    if (lowerEmail.contains("admin") || lowerEmail.contains("hod")) {
                                        role = "Admin/HoD";
                                    } else if (lowerEmail.contains("teacher") || lowerEmail.contains("prof") || lowerEmail.contains("faculty")) {
                                        role = "Teacher";
                                    }

                                    getSharedPreferences("app_settings", MODE_PRIVATE).edit().putString("user_role", role).apply();
                                    Toast.makeText(LoginActivity.this, "Welcome " + role + "!", Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    getSharedPreferences("app_settings", MODE_PRIVATE).edit().putString("user_role", "Student").apply();
                                    Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                });
                    } else {
                        // Strict Firebase Authentication Failure: Reject Login!
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : "Invalid credentials";
                        Toast.makeText(LoginActivity.this, "Authentication Failed: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }
}

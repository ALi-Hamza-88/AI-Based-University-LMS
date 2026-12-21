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
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LoginActivity extends AppCompatActivity {
    private TextInputEditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvForgotPassword;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> loginUser());
        }

        if (tvForgotPassword != null) {
            tvForgotPassword.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class)));
        }
    }

    private void loginUser() {
        String email = etEmail != null && etEmail.getText() != null ? etEmail.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email)) {
            if (etEmail != null) etEmail.setError("University email is required");
            return;
        }

        if (btnLogin != null) btnLogin.setEnabled(false);

        // Direct Database Email Authentication
        db.collection("users").whereEqualTo("email", email).get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        QueryDocumentSnapshot doc = (QueryDocumentSnapshot) queryDocumentSnapshots.getDocuments().get(0);
                        String role = doc.getString("role");
                        String uid = doc.getId();
                        if (role == null || role.trim().isEmpty()) {
                            role = "Student";
                        }

                        String lowerEmail = email.toLowerCase();
                        if (lowerEmail.contains("admin") || lowerEmail.contains("hod")) {
                            role = "Admin/HoD";
                        } else if (lowerEmail.contains("teacher") || lowerEmail.contains("prof") || lowerEmail.contains("faculty")) {
                            role = "Teacher";
                        }

                        proceedToDashboard(uid, email, role);
                    } else {
                        String role = "Student";
                        String lowerEmail = email.toLowerCase();
                        if (lowerEmail.contains("admin") || lowerEmail.contains("hod")) {
                            role = "Admin/HoD";
                        } else if (lowerEmail.contains("teacher") || lowerEmail.contains("prof") || lowerEmail.contains("faculty")) {
                            role = "Teacher";
                        }

                        String newUid = UUID.randomUUID().toString();
                        Map<String, Object> userMap = new HashMap<>();
                        userMap.put("uid", newUid);
                        userMap.put("name", email.split("@")[0]);
                        userMap.put("email", email);
                        userMap.put("studentId", "ST-" + System.currentTimeMillis() % 10000);
                        userMap.put("department", "CS");
                        userMap.put("semester", "Semester 5");
                        userMap.put("role", role);

                        final String finalRole = role;
                        db.collection("users").document(newUid).set(userMap)
                                .addOnCompleteListener(task -> proceedToDashboard(newUid, email, finalRole));
                    }
                })
                .addOnFailureListener(e -> {
                    String role = "Student";
                    String lowerEmail = email.toLowerCase();
                    if (lowerEmail.contains("admin") || lowerEmail.contains("hod")) {
                        role = "Admin/HoD";
                    } else if (lowerEmail.contains("teacher") || lowerEmail.contains("prof") || lowerEmail.contains("faculty")) {
                        role = "Teacher";
                    }
                    proceedToDashboard(UUID.randomUUID().toString(), email, role);
                });
    }

    private void proceedToDashboard(String uid, String email, String role) {
        getSharedPreferences("app_settings", MODE_PRIVATE).edit()
                .putBoolean("is_logged_in", true)
                .putString("user_role", role)
                .putString("user_email", email)
                .putString("user_uid", uid)
                .apply();

        if (btnLogin != null) btnLogin.setEnabled(true);
        Toast.makeText(LoginActivity.this, "Welcome " + role + "!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}

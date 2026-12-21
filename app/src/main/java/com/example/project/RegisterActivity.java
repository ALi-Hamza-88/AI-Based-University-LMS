package com.example.project;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {
    private TextInputEditText etName, etEmail, etRoleInput, etDeptInput, etStudentId, etSemester, etPassword, etConfirmPassword;
    private Button btnRegister;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private static final String[] DEPARTMENTS = new String[]{"CS", "CE", "BBA", "SE"};
    private static final String[] ROLES = new String[]{"Student", "Teacher", "Admin"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        try {
            mAuth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();

            etName = findViewById(R.id.etName);
            etEmail = findViewById(R.id.etEmail);
            etRoleInput = findViewById(R.id.etRoleInput);
            etDeptInput = findViewById(R.id.etDeptInput);
            etStudentId = findViewById(R.id.etStudentId);
            etSemester = findViewById(R.id.etSemester);
            etPassword = findViewById(R.id.etPassword);
            etConfirmPassword = findViewById(R.id.etConfirmPassword);
            btnRegister = findViewById(R.id.btnRegister);

            if (etRoleInput != null) {
                etRoleInput.setOnClickListener(v -> showRolePicker());
            }

            if (etDeptInput != null) {
                etDeptInput.setOnClickListener(v -> showDeptPicker());
            }

            if (btnRegister != null) btnRegister.setOnClickListener(v -> registerUser());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showRolePicker() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Account Role");
        builder.setItems(ROLES, (dialog, which) -> {
            if (etRoleInput != null) etRoleInput.setText(ROLES[which]);
        });
        builder.show();
    }

    private void showDeptPicker() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Department");
        builder.setItems(DEPARTMENTS, (dialog, which) -> {
            if (etDeptInput != null) etDeptInput.setText(DEPARTMENTS[which]);
        });
        builder.show();
    }

    private void registerUser() {
        try {
            String name = etName != null && etName.getText() != null ? etName.getText().toString().trim() : "";
            String email = etEmail != null && etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
            String selectedRole = etRoleInput != null && etRoleInput.getText() != null ? etRoleInput.getText().toString().trim() : "";
            String department = etDeptInput != null && etDeptInput.getText() != null ? etDeptInput.getText().toString().trim() : "";
            String studentId = etStudentId != null && etStudentId.getText() != null ? etStudentId.getText().toString().trim() : "";
            String semester = etSemester != null && etSemester.getText() != null ? etSemester.getText().toString().trim() : "";
            String password = etPassword != null && etPassword.getText() != null ? etPassword.getText().toString().trim() : "";
            String confirmPassword = etConfirmPassword != null && etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString().trim() : "";

            if (TextUtils.isEmpty(name)) { if (etName != null) etName.setError("Full name required"); return; }
            if (TextUtils.isEmpty(email)) { if (etEmail != null) etEmail.setError("University email required"); return; }
            if (TextUtils.isEmpty(selectedRole)) { if (etRoleInput != null) etRoleInput.setError("Select account role"); return; }
            if (TextUtils.isEmpty(department)) { if (etDeptInput != null) etDeptInput.setError("Select department"); return; }
            if (TextUtils.isEmpty(studentId)) { if (etStudentId != null) etStudentId.setError("Registration number required"); return; }
            if (TextUtils.isEmpty(password) || password.length() < 6) { if (etPassword != null) etPassword.setError("Password must be at least 6 chars"); return; }
            if (!password.equals(confirmPassword)) { if (etConfirmPassword != null) etConfirmPassword.setError("Passwords do not match"); return; }

            if (btnRegister != null) btnRegister.setEnabled(false);

            String finalRole = "Admin".equalsIgnoreCase(selectedRole) ? "Admin/HoD" : selectedRole;
            if (email.toLowerCase().contains("admin") || email.toLowerCase().contains("hod")) {
                finalRole = "Admin/HoD";
            } else if (email.toLowerCase().contains("teacher") || email.toLowerCase().contains("prof") || email.toLowerCase().contains("faculty")) {
                finalRole = "Teacher";
            }
            final String activeRole = finalRole;

            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (btnRegister != null) btnRegister.setEnabled(true);
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();

                            Map<String, Object> userMap = new HashMap<>();
                            userMap.put("uid", uid);
                            userMap.put("name", name);
                            userMap.put("email", email);
                            userMap.put("studentId", studentId);
                            userMap.put("department", department);
                            userMap.put("semester", semester.isEmpty() ? "Semester 5" : semester);
                            userMap.put("role", activeRole);

                            db.collection("users").document(uid).set(userMap)
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(RegisterActivity.this, "Account (" + activeRole + ") Created Successfully!", Toast.LENGTH_SHORT).show();
                                        finish();
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(RegisterActivity.this, "Account Registered: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                        finish();
                                    });
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Registration Error";
                            if (err != null && err.contains("already in use")) {
                                err = "This email is already registered. Please log in with your email & password.";
                            }
                            Toast.makeText(RegisterActivity.this, err, Toast.LENGTH_LONG).show();
                        }
                    });
        } catch (Exception e) {
            if (btnRegister != null) btnRegister.setEnabled(true);
            Toast.makeText(this, "Registration Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}

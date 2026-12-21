package com.example.project;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {
    private MaterialCardView cardReadOnlyProfile;
    private View layoutEditProfile;
    private TextView tvKvName, tvKvRole, tvKvId, tvKvDept, tvKvEmail, tvKvSemester;

    private TextInputEditText etName, etStudentId, etDepartment, etEmail;
    private AutoCompleteTextView spinnerRole;
    private SwitchMaterial switchDarkMode;
    private Button btnUpdate, btnLogout;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String currentSemester = "Semester 5";
    private String currentUserRole = "Student";

    private static final String[] ROLES = new String[]{"Student", "Teacher", "Admin/HoD"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
        currentUserRole = prefs.getString("user_role", "Student");

        cardReadOnlyProfile = findViewById(R.id.cardReadOnlyProfile);
        layoutEditProfile = findViewById(R.id.layoutEditProfile);

        tvKvName = findViewById(R.id.tvKvName);
        tvKvRole = findViewById(R.id.tvKvRole);
        tvKvId = findViewById(R.id.tvKvId);
        tvKvDept = findViewById(R.id.tvKvDept);
        tvKvEmail = findViewById(R.id.tvKvEmail);
        tvKvSemester = findViewById(R.id.tvKvSemester);

        etName = findViewById(R.id.etProfileName);
        etStudentId = findViewById(R.id.etProfileStudentId);
        etDepartment = findViewById(R.id.etProfileDepartment);
        etEmail = findViewById(R.id.etProfileEmail);
        spinnerRole = findViewById(R.id.spinnerProfileRole);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        btnUpdate = findViewById(R.id.btnUpdateProfile);
        btnLogout = findViewById(R.id.btnLogout);

        boolean isDark = prefs.getBoolean("dark_mode", false);
        switchDarkMode.setChecked(isDark);

        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("dark_mode", isChecked).apply();
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, ROLES);
        spinnerRole.setAdapter(roleAdapter);

        applyRolePermissionsUI();
        loadProfile();

        btnUpdate.setOnClickListener(v -> updateProfile());
        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            getSharedPreferences("app_settings", MODE_PRIVATE).edit().remove("user_role").apply();
            Intent intent = new Intent(ProfileActivity.this, WelcomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void applyRolePermissionsUI() {
        boolean isAdmin = "Admin/HoD".equalsIgnoreCase(currentUserRole) || "Admin".equalsIgnoreCase(currentUserRole);

        if (isAdmin) {
            if (cardReadOnlyProfile != null) cardReadOnlyProfile.setVisibility(View.GONE);
            if (layoutEditProfile != null) layoutEditProfile.setVisibility(View.VISIBLE);
            if (btnUpdate != null) btnUpdate.setVisibility(View.VISIBLE);
        } else {
            if (cardReadOnlyProfile != null) cardReadOnlyProfile.setVisibility(View.VISIBLE);
            if (layoutEditProfile != null) layoutEditProfile.setVisibility(View.GONE);
            if (btnUpdate != null) btnUpdate.setVisibility(View.GONE);
        }
    }

    private void loadProfile() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        String userEmail = mAuth.getCurrentUser().getEmail();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        StudentProfile profile = documentSnapshot.toObject(StudentProfile.class);
                        if (profile != null) {
                            String name = profile.getName() != null ? profile.getName() : "User";
                            String email = profile.getEmail() != null ? profile.getEmail() : (userEmail != null ? userEmail : "");
                            String id = profile.getStudentId() != null ? profile.getStudentId() : "N/A";
                            String dept = profile.getDepartment() != null ? profile.getDepartment() : "N/A";
                            String sem = profile.getSemester() != null ? profile.getSemester() : "Semester 5";
                            String role = profile.getRole() != null ? profile.getRole() : currentUserRole;

                            if (userEmail != null) {
                                String lower = userEmail.toLowerCase();
                                if (lower.contains("teacher") || lower.contains("prof") || lower.contains("faculty")) {
                                    role = "Teacher";
                                } else if (lower.contains("admin") || lower.contains("hod")) {
                                    role = "Admin/HoD";
                                }
                            }

                            currentSemester = sem;
                            currentUserRole = role;
                            getSharedPreferences("app_settings", MODE_PRIVATE).edit().putString("user_role", currentUserRole).apply();

                            // Student & Teacher Key-Value Display
                            if (tvKvName != null) tvKvName.setText(name);
                            if (tvKvRole != null) tvKvRole.setText(role.toUpperCase());
                            if (tvKvId != null) tvKvId.setText(id);
                            if (tvKvDept != null) tvKvDept.setText(dept);
                            if (tvKvEmail != null) tvKvEmail.setText(email);
                            if (tvKvSemester != null) tvKvSemester.setText(sem);

                            if (tvKvRole != null) {
                                if ("Teacher".equalsIgnoreCase(role)) {
                                    tvKvRole.setBackgroundColor(ContextCompat.getColor(this, R.color.role_teacher));
                                } else if ("Admin/HoD".equalsIgnoreCase(role) || "Admin".equalsIgnoreCase(role)) {
                                    tvKvRole.setBackgroundColor(ContextCompat.getColor(this, R.color.role_admin));
                                } else {
                                    tvKvRole.setBackgroundColor(ContextCompat.getColor(this, R.color.role_student));
                                }
                            }

                            // Admin Form Text Fields
                            if (etName != null) etName.setText(name);
                            if (etStudentId != null) etStudentId.setText(id);
                            if (etDepartment != null) etDepartment.setText(dept);
                            if (etEmail != null) etEmail.setText(email);
                            if (spinnerRole != null) spinnerRole.setText(role, false);

                            applyRolePermissionsUI();
                        }
                    }
                });
    }

    private void updateProfile() {
        if (!("Admin/HoD".equalsIgnoreCase(currentUserRole) || "Admin".equalsIgnoreCase(currentUserRole))) {
            Toast.makeText(this, "Only Administrators are authorized to update profiles.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        String name = etName.getText().toString().trim();
        String studentId = etStudentId.getText().toString().trim();
        String department = etDepartment.getText().toString().trim();
        String selectedRole = spinnerRole.getText().toString().trim();

        if (selectedRole.isEmpty()) selectedRole = "Student";

        btnUpdate.setEnabled(false);

        StudentProfile profile = new StudentProfile(uid, name, etEmail.getText().toString(), studentId, department, currentSemester, selectedRole);

        db.collection("users").document(uid).set(profile)
                .addOnSuccessListener(aVoid -> {
                    btnUpdate.setEnabled(true);
                    Toast.makeText(ProfileActivity.this, "Profile & Role updated in Firebase: " + profile.getRole(), Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(ProfileActivity.this, DashboardActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnUpdate.setEnabled(true);
                    Toast.makeText(ProfileActivity.this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}

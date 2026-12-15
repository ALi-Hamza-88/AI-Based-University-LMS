package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {
    private TextInputEditText etName, etStudentId, etDepartment, etEmail, etGeminiApiKey;
    private AutoCompleteTextView spinnerRole;
    private SwitchMaterial switchDarkMode;
    private Button btnUpdate, btnLogout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String currentSemester = "Semester 5";

    private static final String[] ROLES = new String[]{"Student", "Teacher", "Admin/HoD"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.etProfileName);
        etStudentId = findViewById(R.id.etProfileStudentId);
        etDepartment = findViewById(R.id.etProfileDepartment);
        etEmail = findViewById(R.id.etProfileEmail);
        spinnerRole = findViewById(R.id.spinnerProfileRole);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        etGeminiApiKey = findViewById(R.id.etGeminiApiKey);
        btnUpdate = findViewById(R.id.btnUpdateProfile);
        btnLogout = findViewById(R.id.btnLogout);

        int nightMode = AppCompatDelegate.getDefaultNightMode();
        switchDarkMode.setChecked(nightMode == AppCompatDelegate.MODE_NIGHT_YES);

        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, ROLES);
        spinnerRole.setAdapter(roleAdapter);

        loadProfile();

        btnUpdate.setOnClickListener(v -> updateProfile());
        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(ProfileActivity.this, WelcomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void loadProfile() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        StudentProfile profile = documentSnapshot.toObject(StudentProfile.class);
                        if (profile != null) {
                            etName.setText(profile.getName());
                            etStudentId.setText(profile.getStudentId());
                            etDepartment.setText(profile.getDepartment());
                            etEmail.setText(profile.getEmail());
                            spinnerRole.setText(profile.getRole(), false);
                            currentSemester = profile.getSemester();
                        }
                    }
                });
    }

    private void updateProfile() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        String name = etName.getText().toString().trim();
        String studentId = etStudentId.getText().toString().trim();
        String department = etDepartment.getText().toString().trim();
        String selectedRole = spinnerRole.getText().toString().trim();
        String apiKey = etGeminiApiKey.getText().toString().trim();

        if (selectedRole.isEmpty()) selectedRole = "Student";

        if (!apiKey.isEmpty()) {
            GeminiApiClient.setApiKey(apiKey);
            Toast.makeText(this, "Gemini API key updated successfully!", Toast.LENGTH_SHORT).show();
        }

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

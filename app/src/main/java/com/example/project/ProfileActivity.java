package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {
    private TextInputEditText etName, etStudentId, etDepartment, etEmail, etGeminiApiKey;
    private Button btnUpdate, btnLogout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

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
        etGeminiApiKey = findViewById(R.id.etGeminiApiKey);
        btnUpdate = findViewById(R.id.btnUpdateProfile);
        btnLogout = findViewById(R.id.btnLogout);

        loadProfile();

        btnUpdate.setOnClickListener(v -> updateProfile());
        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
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
        String apiKey = etGeminiApiKey.getText().toString().trim();

        if (!apiKey.isEmpty()) {
            GeminiApiClient.setApiKey(apiKey);
            Toast.makeText(this, "Gemini API key updated successfully!", Toast.LENGTH_SHORT).show();
        }

        StudentProfile profile = new StudentProfile(uid, name, etEmail.getText().toString(), studentId, department);
        db.collection("users").document(uid).set(profile)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}

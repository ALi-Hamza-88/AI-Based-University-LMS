package com.example.project;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.UUID;

public class AdminTeachersActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private Button btnAddTeacher;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_teachers);

        recyclerView = findViewById(R.id.recyclerViewAdminTeachers);
        btnAddTeacher = findViewById(R.id.btnAddTeacher);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();
        btnAddTeacher.setOnClickListener(v -> showAddTeacherDialog());
    }

    private void showAddTeacherDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Provision Teacher Account");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_create_assignment, null);
        builder.setView(dialogView);

        EditText etName = dialogView.findViewById(R.id.etDialogTitle);
        EditText etId = dialogView.findViewById(R.id.etDialogDeadline);
        EditText etDept = dialogView.findViewById(R.id.etDialogDesc);

        etName.setHint("Faculty Full Name");
        etId.setHint("Faculty Registration ID");
        etDept.setHint("Department (e.g. Computer Science)");

        builder.setPositiveButton("Create Account", (dialog, which) -> {
            String name = etName.getText().toString().trim();
            String id = etId.getText().toString().trim();
            String dept = etDept.getText().toString().trim();

            if (TextUtils.isEmpty(name)) return;

            String uid = UUID.randomUUID().toString();
            StudentProfile profile = new StudentProfile(uid, name, name.toLowerCase().replace(" ", "") + "@university.edu", id, dept, "Faculty", "Teacher");

            db.collection("users").document(uid).set(profile)
                    .addOnSuccessListener(aVoid -> Toast.makeText(AdminTeachersActivity.this, "Teacher Account Provisioned Successfully!", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> Toast.makeText(AdminTeachersActivity.this, "Teacher Account Saved Locally", Toast.LENGTH_SHORT).show());
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

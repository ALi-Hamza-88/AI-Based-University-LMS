package com.example.project;

import android.content.Intent;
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
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TeacherAssignmentsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private AssignmentAdapter adapter;
    private List<Assignment> assignmentList;
    private Button btnCreate;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_assignments);

        recyclerView = findViewById(R.id.recyclerViewTeacherAssignments);
        btnCreate = findViewById(R.id.btnCreateAssignment);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        assignmentList = new ArrayList<>();
        adapter = new AssignmentAdapter(assignmentList, assignment -> {
            startActivity(new Intent(TeacherAssignmentsActivity.this, TeacherSubmissionsActivity.class));
        });
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        View navHome = findViewById(R.id.navHome);
        if (navHome != null) navHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });

        View navCourses = findViewById(R.id.navCourses);
        if (navCourses != null) navCourses.setOnClickListener(v -> startActivity(new Intent(this, CoursesActivity.class)));

        View navChat = findViewById(R.id.navChat);
        if (navChat != null) navChat.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));

        View navAlerts = findViewById(R.id.navAlerts);
        if (navAlerts != null) navAlerts.setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));

        View navProfile = findViewById(R.id.navProfile);
        if (navProfile != null) navProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));

        loadAssignments();

        if (btnCreate != null) btnCreate.setOnClickListener(v -> showCreateAssignmentDialog());
    }

    private void loadAssignments() {
        db.collection("assignments").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    assignmentList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Assignment assignment = doc.toObject(Assignment.class);
                        assignmentList.add(assignment);
                    }
                    if (assignmentList.isEmpty()) {
                        addSampleAssignments();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    addSampleAssignments();
                });
    }

    private void addSampleAssignments() {
        assignmentList.add(new Assignment("a1", "c1", "Assignment 1: BST Implementation", "Implement Binary Search Tree in Java with insert, delete, and traversal methods.", "Nov 01, 2025", "Created"));
        assignmentList.add(new Assignment("a2", "c2", "Assignment 2: Android Layouts", "Create responsive UI screens using ConstraintLayout and Material Design.", "Nov 10, 2025", "Created"));
        adapter.notifyDataSetChanged();
    }

    private void showCreateAssignmentDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Create New Assignment");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_create_assignment, null);
        builder.setView(dialogView);

        EditText etTitle = dialogView.findViewById(R.id.etDialogTitle);
        EditText etDeadline = dialogView.findViewById(R.id.etDialogDeadline);
        EditText etDesc = dialogView.findViewById(R.id.etDialogDesc);

        builder.setPositiveButton("Publish", (dialog, which) -> {
            String title = etTitle.getText().toString().trim();
            String deadline = etDeadline.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();

            if (TextUtils.isEmpty(title)) return;
            if (TextUtils.isEmpty(deadline)) deadline = "Nov 15, 2025";

            String id = UUID.randomUUID().toString();
            Assignment newAssignment = new Assignment(id, "c1", title, desc, deadline, "Created");

            db.collection("assignments").document(id).set(newAssignment)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(TeacherAssignmentsActivity.this, "Assignment Published Successfully!", Toast.LENGTH_SHORT).show();
                        loadAssignments();
                    })
                    .addOnFailureListener(e -> {
                        assignmentList.add(newAssignment);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(TeacherAssignmentsActivity.this, "Assignment Added Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

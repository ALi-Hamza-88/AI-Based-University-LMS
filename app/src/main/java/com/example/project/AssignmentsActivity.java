package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AssignmentsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private AssignmentAdapter adapter;
    private List<Assignment> assignmentList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assignments);

        recyclerView = findViewById(R.id.recyclerViewAssignments);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        assignmentList = new ArrayList<>();
        adapter = new AssignmentAdapter(assignmentList, assignment -> {
            Intent intent = new Intent(AssignmentsActivity.this, AssignmentDetailActivity.class);
            intent.putExtra("assignment_id", assignment.getId());
            intent.putExtra("title", assignment.getTitle());
            intent.putExtra("deadline", assignment.getDeadline());
            intent.putExtra("description", assignment.getDescription());
            intent.putExtra("status", assignment.getStatus());
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        loadAssignments();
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
                    Toast.makeText(this, "Error loading assignments", Toast.LENGTH_SHORT).show();
                    addSampleAssignments();
                });
    }

    private void addSampleAssignments() {
        assignmentList.add(new Assignment("a1", "c1", "Assignment 1: BST Implementation", "Implement Binary Search Tree in Java with insert, delete, and traversal methods.", "Nov 01, 2025", "Pending"));
        assignmentList.add(new Assignment("a2", "c2", "Assignment 2: Android Layouts", "Create responsive UI screens using ConstraintLayout and Material Design.", "Nov 10, 2025", "Submitted"));
        assignmentList.add(new Assignment("a3", "c3", "Assignment 3: Gemini Prompt Engineering", "Build a chatbot interface integrating the Gemini API.", "Nov 20, 2025", "Pending"));
        adapter.notifyDataSetChanged();
    }
}

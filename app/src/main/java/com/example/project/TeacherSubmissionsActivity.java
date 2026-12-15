package com.example.project;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

public class TeacherSubmissionsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_submissions);

        recyclerView = findViewById(R.id.recyclerViewTeacherSubmissions);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();
        loadSubmissions();
    }

    private void loadSubmissions() {
        Toast.makeText(this, "Loaded Student Submissions for Review", Toast.LENGTH_SHORT).show();
    }
}

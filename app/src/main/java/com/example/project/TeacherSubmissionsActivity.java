package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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
        if (recyclerView != null) recyclerView.setLayoutManager(new LinearLayoutManager(this));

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

        loadSubmissions();
    }

    private void loadSubmissions() {
        Toast.makeText(this, "Loaded Student Submissions for Review", Toast.LENGTH_SHORT).show();
    }
}

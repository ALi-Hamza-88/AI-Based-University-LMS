package com.example.project;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AttendanceActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private AttendanceAdapter adapter;
    private List<AttendanceRecord> attendanceList;
    private TextView tvTitle, tvSubTitle;
    private Button btnMarkAttendance;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
        userRole = prefs.getString("user_role", "Student");

        tvTitle = findViewById(R.id.tvAttendanceTitle);
        tvSubTitle = findViewById(R.id.tvAttendanceSubTitle);
        btnMarkAttendance = findViewById(R.id.btnMarkAttendance);

        recyclerView = findViewById(R.id.recyclerViewAttendance);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        attendanceList = new ArrayList<>();
        adapter = new AttendanceAdapter(attendanceList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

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

        if (btnMarkAttendance != null) {
            btnMarkAttendance.setOnClickListener(v -> startActivity(new Intent(this, TeacherAttendanceActivity.class)));
        }

        updateRoleHeaderAndLoadData();
    }

    private void updateRoleHeaderAndLoadData() {
        if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
            if (btnMarkAttendance != null) btnMarkAttendance.setVisibility(View.VISIBLE);
            tvTitle.setText("Department Attendance Audit");
            tvSubTitle.setText("System-wide Course Registers, Class Averages & Defaulters");
        } else if ("Teacher".equalsIgnoreCase(userRole)) {
            if (btnMarkAttendance != null) btnMarkAttendance.setVisibility(View.VISIBLE);
            tvTitle.setText("Mark Class Attendance");
            tvSubTitle.setText("Select Course & Update Class Register");
        } else {
            if (btnMarkAttendance != null) btnMarkAttendance.setVisibility(View.GONE);
            tvTitle.setText("My Attendance Records");
            tvSubTitle.setText("Personal Subject-wise Attendance Percentage");
        }
        loadAttendance();
    }

    private void loadAttendance() {
        db.collection("attendance").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    attendanceList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        AttendanceRecord record = doc.toObject(AttendanceRecord.class);
                        attendanceList.add(record);
                    }
                    if (attendanceList.isEmpty()) {
                        addSampleAttendance();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    addSampleAttendance();
                });
    }

    private void addSampleAttendance() {
        if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
            attendanceList.add(new AttendanceRecord("1", "CS101: Data Structures (Avg: 88% | 45 Students)", 40, 45));
            attendanceList.add(new AttendanceRecord("2", "CS102: Mobile App Dev (Avg: 92% | 42 Students)", 39, 42));
            attendanceList.add(new AttendanceRecord("3", "CS103: Artificial Intelligence (Avg: 81% | 38 Students)", 31, 38));
        } else {
            attendanceList.add(new AttendanceRecord("1", "Data Structures and Algorithms", 18, 20));
            attendanceList.add(new AttendanceRecord("2", "Mobile Application Development", 19, 20));
            attendanceList.add(new AttendanceRecord("3", "Artificial Intelligence", 15, 18));
        }
        adapter.notifyDataSetChanged();
    }
}

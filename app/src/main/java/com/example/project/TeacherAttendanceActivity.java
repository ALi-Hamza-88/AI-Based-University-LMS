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

public class TeacherAttendanceActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private AttendanceAdapter adapter;
    private List<AttendanceRecord> attendanceList;
    private Button btnMark;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_attendance);

        recyclerView = findViewById(R.id.recyclerViewTeacherAttendance);
        btnMark = findViewById(R.id.btnMarkAttendance);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        attendanceList = new ArrayList<>();
        adapter = new AttendanceAdapter(attendanceList);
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

        loadAttendance();

        if (btnMark != null) btnMark.setOnClickListener(v -> showMarkAttendanceDialog(null));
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
        attendanceList.add(new AttendanceRecord("1", "Data Structures & Algorithms - BSCS 5A", 19, 20));
        attendanceList.add(new AttendanceRecord("2", "Mobile Application Development - BSCS 5B", 18, 20));
        attendanceList.add(new AttendanceRecord("3", "Artificial Intelligence - BSCS 7A", 16, 18));
        adapter.notifyDataSetChanged();
    }

    private void showMarkAttendanceDialog(AttendanceRecord existingRecord) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(existingRecord == null ? "Mark New Class Attendance" : "Update Attendance Register");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_mark_attendance, null);
        builder.setView(dialogView);

        EditText etCourse = dialogView.findViewById(R.id.etAttendanceCourse);
        EditText etAttended = dialogView.findViewById(R.id.etClassesAttended);
        EditText etTotal = dialogView.findViewById(R.id.etTotalClasses);

        if (existingRecord != null) {
            etCourse.setText(existingRecord.getCourseName());
            etAttended.setText(String.valueOf(existingRecord.getClassesAttended()));
            etTotal.setText(String.valueOf(existingRecord.getTotalClasses()));
        }

        builder.setPositiveButton("Save Register", (dialog, which) -> {
            String course = etCourse.getText().toString().trim();
            String attendedStr = etAttended.getText().toString().trim();
            String totalStr = etTotal.getText().toString().trim();

            if (TextUtils.isEmpty(course)) return;
            int attended = TextUtils.isEmpty(attendedStr) ? 19 : Integer.parseInt(attendedStr);
            int total = TextUtils.isEmpty(totalStr) ? 20 : Integer.parseInt(totalStr);

            String id = existingRecord != null ? existingRecord.getId() : UUID.randomUUID().toString();
            AttendanceRecord record = new AttendanceRecord(id, course, attended, total);

            db.collection("attendance").document(id).set(record)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(TeacherAttendanceActivity.this, "Attendance Saved Successfully!", Toast.LENGTH_SHORT).show();
                        loadAttendance();
                    })
                    .addOnFailureListener(e -> {
                        attendanceList.add(record);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(TeacherAttendanceActivity.this, "Attendance Saved Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

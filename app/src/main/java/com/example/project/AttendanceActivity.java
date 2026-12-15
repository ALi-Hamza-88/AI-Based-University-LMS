package com.example.project;

import android.os.Bundle;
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
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        tvTitle = findViewById(R.id.tvAttendanceTitle);
        tvSubTitle = findViewById(R.id.tvAttendanceSubTitle);

        recyclerView = findViewById(R.id.recyclerViewAttendance);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        attendanceList = new ArrayList<>();
        adapter = new AttendanceAdapter(attendanceList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        checkRoleAndLoad();
    }

    private void checkRoleAndLoad() {
        if (mAuth.getCurrentUser() != null) {
            db.collection("users").document(mAuth.getCurrentUser().getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            StudentProfile profile = doc.toObject(StudentProfile.class);
                            if (profile != null) {
                                userRole = profile.getRole();
                            }
                        }
                        updateRoleHeaderAndLoadData();
                    })
                    .addOnFailureListener(e -> updateRoleHeaderAndLoadData());
        } else {
            updateRoleHeaderAndLoadData();
        }
    }

    private void updateRoleHeaderAndLoadData() {
        if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
            tvTitle.setText("Department Attendance Audit");
            tvSubTitle.setText("System-wide Course Registers, Class Averages & Defaulters");
        } else {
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
                    Toast.makeText(this, "Error loading attendance", Toast.LENGTH_SHORT).show();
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

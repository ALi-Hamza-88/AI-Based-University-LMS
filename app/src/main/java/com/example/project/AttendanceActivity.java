package com.example.project;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AttendanceActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private AttendanceAdapter adapter;
    private List<AttendanceRecord> attendanceList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        recyclerView = findViewById(R.id.recyclerViewAttendance);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        attendanceList = new ArrayList<>();
        adapter = new AttendanceAdapter(attendanceList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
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
        attendanceList.add(new AttendanceRecord("1", "Data Structures and Algorithms", 18, 20));
        attendanceList.add(new AttendanceRecord("2", "Mobile Application Development", 19, 20));
        attendanceList.add(new AttendanceRecord("3", "Artificial Intelligence", 15, 18));
        adapter.notifyDataSetChanged();
    }
}

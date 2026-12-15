package com.example.project;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TimetableActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private TimetableAdapter adapter;
    private List<TimetableEntry> timetableList;
    private TextView tvTitle, tvSubTitle;
    private Button btnAdd;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timetable);

        tvTitle = findViewById(R.id.tvTimetableTitle);
        tvSubTitle = findViewById(R.id.tvTimetableSubTitle);
        btnAdd = findViewById(R.id.btnAddTimetable);

        recyclerView = findViewById(R.id.recyclerViewTimetable);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        timetableList = new ArrayList<>();
        adapter = new TimetableAdapter(timetableList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        checkRoleAndLoad();
        btnAdd.setOnClickListener(v -> showAddTimetableDialog());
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
                        updateRoleUIAndLoadData();
                    })
                    .addOnFailureListener(e -> updateRoleUIAndLoadData());
        } else {
            updateRoleUIAndLoadData();
        }
    }

    private void updateRoleUIAndLoadData() {
        if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole) || "Teacher".equalsIgnoreCase(userRole)) {
            btnAdd.setVisibility(View.VISIBLE);
            tvTitle.setText("Master Class Schedule Management");
            tvSubTitle.setText("Add, Update & Manage Department Timetable");
        } else {
            btnAdd.setVisibility(View.GONE);
            tvTitle.setText("BSCS Fall 2026 Class Schedule");
            tvSubTitle.setText("w.e.f. 14-09-2026 | BSCS V.1.0");
        }
        loadTimetable();
    }

    private void loadTimetable() {
        db.collection("timetable").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    timetableList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        TimetableEntry entry = doc.toObject(TimetableEntry.class);
                        timetableList.add(entry);
                    }
                    if (timetableList.isEmpty()) {
                        addSampleTimetable();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading timetable", Toast.LENGTH_SHORT).show();
                    addSampleTimetable();
                });
    }

    private void addSampleTimetable() {
        timetableList.add(new TimetableEntry("1", "Monday", "Period 1", "09:15--10:05", "BSCS V-A", "Op. Sys (Operating Systems)", "AC Block-II R# 4", "UZH"));
        timetableList.add(new TimetableEntry("2", "Monday", "Period 2", "10:05--10:55", "BSCS V-A", "HCI (Human Computer Interaction)", "AC Block-II R# 2", "ZIK"));
        timetableList.add(new TimetableEntry("3", "Monday", "Period 3", "10:55--11:45", "BSCS V-A", "Web Tech (Web Technologies)", "AC Block-II CL# 4", "SHG"));
        timetableList.add(new TimetableEntry("4", "Monday", "Period 4", "11:45--12:35", "BSCS V-A", "E-Comm (E-Commerce)", "AC Block-II R# 2", "UAF"));
        timetableList.add(new TimetableEntry("5", "Monday", "Period 5", "12:45--13:35", "BSCS V-A", "Op. Sys (Operating Systems) Lab", "AC Block-II CL# 5", "MCD"));
        
        timetableList.add(new TimetableEntry("6", "Tuesday", "Period 1", "09:15--10:05", "BSCS V-A", "Web Tech (Web Technologies)", "AC Block-II CL# 4", "SHG"));
        timetableList.add(new TimetableEntry("7", "Tuesday", "Period 2", "10:05--10:55", "BSCS V-A", "HCI (Human Computer Interaction)", "AC Block-II CL# 1", "AYM"));
        timetableList.add(new TimetableEntry("8", "Tuesday", "Period 3", "10:55--11:45", "BSCS V-A", "Mobile App Dvp (Mobile App Development)", "AC Block-II CL# 4", "UZH"));
        timetableList.add(new TimetableEntry("9", "Tuesday", "Period 4", "11:45--12:35", "BSCS V-A", "Intro to Mkt (Introduction to Marketing)", "AC Block-II R# 2", "MFD"));
        timetableList.add(new TimetableEntry("10", "Tuesday", "Period 5", "12:45--13:35", "BSCS V-A", "Mobile App Dvp (Mobile App Development) Lab", "AC Block-II CL# 4", "UZH"));

        timetableList.add(new TimetableEntry("11", "Wednesday", "Period 1", "09:15--10:05", "BSCS V-A", "HCI (Human Computer Interaction)", "AC Block-II R# 2", "AYM"));
        timetableList.add(new TimetableEntry("12", "Wednesday", "Period 2", "10:05--10:55", "BSCS V-A", "Intro to Mkt (Introduction to Marketing)", "AC Block-II R# 2", "MFD"));
        timetableList.add(new TimetableEntry("13", "Wednesday", "Period 3", "10:55--11:45", "BSCS V-A", "Mob App Dvp (Mobile App Dev)", "AC Block-II R# 1", "UZH"));
        timetableList.add(new TimetableEntry("14", "Wednesday", "Period 4", "11:45--12:35", "BSCS V-A", "Op. Sys (Operating Systems)", "AC Block-II R# 2", "MCD"));

        timetableList.add(new TimetableEntry("15", "Thursday", "Period 1", "09:15--10:05", "BSCS V-A", "Comp. Arch (Computer Architecture)", "AC Block-II CL# 1", "MNB"));
        timetableList.add(new TimetableEntry("16", "Thursday", "Period 2", "10:05--10:55", "BSCS V-A", "Comp. Arch (Computer Architecture)", "AC Block-II CL# 1", "MNB"));

        timetableList.add(new TimetableEntry("17", "Friday", "Period 1", "09:15--10:05", "BSCS V-A", "Mob App Dvp (Mobile App Dev)", "AC Block-II R# 4", "UZH"));
        timetableList.add(new TimetableEntry("18", "Friday", "Period 2", "10:05--10:55", "BSCS V-A", "Mob App Dvp (Mobile App Dev)", "AC Block-II CL# 4", "UZH"));

        adapter.notifyDataSetChanged();
    }

    private void showAddTimetableDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add / Update Class Schedule Entry");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_timetable, null);
        builder.setView(dialogView);

        EditText etDay = dialogView.findViewById(R.id.etTtDay);
        EditText etPeriod = dialogView.findViewById(R.id.etTtPeriod);
        EditText etCourse = dialogView.findViewById(R.id.etTtCourse);
        EditText etSection = dialogView.findViewById(R.id.etTtSection);
        EditText etRoom = dialogView.findViewById(R.id.etTtRoom);
        EditText etInstructor = dialogView.findViewById(R.id.etTtInstructor);

        builder.setPositiveButton("Save Entry", (dialog, which) -> {
            String day = etDay.getText().toString().trim();
            String periodStr = etPeriod.getText().toString().trim();
            String course = etCourse.getText().toString().trim();
            String section = etSection.getText().toString().trim();
            String room = etRoom.getText().toString().trim();
            String instructor = etInstructor.getText().toString().trim();

            if (TextUtils.isEmpty(day)) day = "Monday";
            if (TextUtils.isEmpty(course)) return;
            if (TextUtils.isEmpty(section)) section = "BSCS V-A";
            if (TextUtils.isEmpty(room)) room = "AC Block-II R# 4";
            if (TextUtils.isEmpty(instructor)) instructor = "Prof. UZH";

            String id = UUID.randomUUID().toString();
            TimetableEntry entry = new TimetableEntry(id, day, "Period 1", periodStr.isEmpty() ? "09:15--10:05" : periodStr, section, course, room, instructor);

            db.collection("timetable").document(id).set(entry)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(TimetableActivity.this, "Class Schedule Added Successfully!", Toast.LENGTH_SHORT).show();
                        loadTimetable();
                    })
                    .addOnFailureListener(e -> {
                        timetableList.add(0, entry);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(TimetableActivity.this, "Schedule Entry Added Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

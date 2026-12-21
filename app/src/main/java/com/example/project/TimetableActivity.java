package com.example.project;

import android.content.Intent;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

        adapter = new TimetableAdapter(timetableList, entry -> {
            if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
                showAdminManageTimetableOptions(entry);
            }
        });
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

        checkRoleAndLoad();
        btnAdd.setOnClickListener(v -> showAddOrEditTimetableDialog(null));
    }

    private void checkRoleAndLoad() {
        if (mAuth.getCurrentUser() != null) {
            db.collection("users").document(mAuth.getCurrentUser().getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            StudentProfile profile = doc.toObject(StudentProfile.class);
                            if (profile != null && profile.getRole() != null) {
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
        if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
            btnAdd.setVisibility(View.VISIBLE);
            tvTitle.setText("Master Class Schedule Management");
            tvSubTitle.setText("Creates, edits, deletes & publishes class timetables, classrooms & slots");
        } else if ("Teacher".equalsIgnoreCase(userRole)) {
            btnAdd.setVisibility(View.GONE);
            tvTitle.setText("My Teaching Class Timetable");
            tvSubTitle.setText("Assigned Class Days, Timings, Courses & Classrooms");
        } else {
            btnAdd.setVisibility(View.GONE);
            tvTitle.setText("My Personal Class Timetable");
            tvSubTitle.setText("Enrolled Courses, Teachers, Class Days, Timings & Classrooms");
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

        adapter.notifyDataSetChanged();
    }

    private void showAdminManageTimetableOptions(TimetableEntry entry) {
        CharSequence[] options = new CharSequence[]{"Edit Timetable Entry", "Publish Announcement", "Delete Entry"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Manage Schedule: " + entry.getCourseName());
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                showAddOrEditTimetableDialog(entry);
            } else if (which == 1) {
                publishTimetableAnnouncement(entry);
            } else if (which == 2) {
                deleteTimetableEntry(entry);
            }
        });
        builder.show();
    }

    private void publishTimetableAnnouncement(TimetableEntry entry) {
        String notifId = UUID.randomUUID().toString();
        Map<String, Object> notif = new HashMap<>();
        notif.put("id", notifId);
        notif.put("title", "Timetable Published: " + entry.getCourseName());
        notif.put("message", entry.getSection() + " on " + entry.getDay() + " " + entry.getTime() + " (" + entry.getRoom() + ").");
        notif.put("timestamp", "Just Now");

        db.collection("announcements").document(notifId).set(notif)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Timetable Published Successfully!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Published Locally", Toast.LENGTH_SHORT).show());
    }

    private void deleteTimetableEntry(TimetableEntry entry) {
        db.collection("timetable").document(entry.getId()).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Schedule Entry Deleted Successfully", Toast.LENGTH_SHORT).show();
                    loadTimetable();
                })
                .addOnFailureListener(e -> {
                    timetableList.remove(entry);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Schedule Entry Removed Locally", Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddOrEditTimetableDialog(TimetableEntry existingEntry) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(existingEntry == null ? "Add Class Schedule Entry" : "Edit Class Schedule Entry");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_timetable, null);
        builder.setView(dialogView);

        EditText etDay = dialogView.findViewById(R.id.etTtDay);
        EditText etPeriod = dialogView.findViewById(R.id.etTtPeriod);
        EditText etCourse = dialogView.findViewById(R.id.etTtCourse);
        EditText etSection = dialogView.findViewById(R.id.etTtSection);
        EditText etRoom = dialogView.findViewById(R.id.etTtRoom);
        EditText etInstructor = dialogView.findViewById(R.id.etTtInstructor);

        if (existingEntry != null) {
            etDay.setText(existingEntry.getDay());
            etPeriod.setText(existingEntry.getTime());
            etCourse.setText(existingEntry.getCourseName());
            etSection.setText(existingEntry.getSection());
            etRoom.setText(existingEntry.getRoom());
            etInstructor.setText(existingEntry.getInstructor());
        }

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

            String id = existingEntry != null ? existingEntry.getId() : UUID.randomUUID().toString();
            TimetableEntry entry = new TimetableEntry(id, day, "Period 1", periodStr.isEmpty() ? "09:15--10:05" : periodStr, section, course, room, instructor);

            db.collection("timetable").document(id).set(entry)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(TimetableActivity.this, "Class Schedule Saved Successfully!", Toast.LENGTH_SHORT).show();
                        loadTimetable();
                    })
                    .addOnFailureListener(e -> {
                        if (existingEntry == null) timetableList.add(0, entry);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(TimetableActivity.this, "Schedule Entry Saved Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

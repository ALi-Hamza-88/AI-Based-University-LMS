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

public class ExamsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ExamAdapter adapter;
    private List<Exam> examList;
    private TextView tvTitle, tvSubTitle;
    private Button btnAddExam;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_exams);

        tvTitle = findViewById(R.id.tvExamsHeaderTitle);
        tvSubTitle = findViewById(R.id.tvExamsHeaderSubTitle);
        btnAddExam = findViewById(R.id.btnAddExam);

        recyclerView = findViewById(R.id.recyclerViewExams);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        examList = new ArrayList<>();

        adapter = new ExamAdapter(examList, exam -> {
            if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
                showAdminManageExamOptions(exam);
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
        btnAddExam.setOnClickListener(v -> showAddOrEditExamDialog(null));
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
            btnAddExam.setVisibility(View.VISIBLE);
            tvTitle.setText("Master Examination Management");
            tvSubTitle.setText("Create, Edit, Publish & Delete Exam Schedules");
        } else if ("Teacher".equalsIgnoreCase(userRole)) {
            btnAddExam.setVisibility(View.GONE);
            tvTitle.setText("Assigned Exam Schedules");
            tvSubTitle.setText("Invigilation, Venues & Exam Coordination");
        } else {
            btnAddExam.setVisibility(View.GONE);
            tvTitle.setText("My Examination Schedule");
            tvSubTitle.setText("View Exam Dates, Times & Room Allocations");
        }
        loadExams();
    }

    private void loadExams() {
        db.collection("exams").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    examList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Exam exam = doc.toObject(Exam.class);
                        examList.add(exam);
                    }
                    if (examList.isEmpty()) {
                        addSampleExams();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading exams", Toast.LENGTH_SHORT).show();
                    addSampleExams();
                });
    }

    private void addSampleExams() {
        examList.add(new Exam("1", "Data Structures & Algorithms", "Midterm Examination", "Nov 15, 2025", "10:00 AM", "Hall A - Room 302"));
        examList.add(new Exam("2", "Mobile Application Development", "Practical Examination", "Nov 18, 2025", "02:00 PM", "Lab 4 - CS Building"));
        examList.add(new Exam("3", "Artificial Intelligence", "Final Examination", "Dec 10, 2025", "09:00 AM", "Main Auditorium"));
        adapter.notifyDataSetChanged();
    }

    private void showAdminManageExamOptions(Exam exam) {
        CharSequence[] options = new CharSequence[]{"Edit Exam Details", "Publish Announcement", "Delete Exam"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Manage Exam: " + exam.getExamTitle());
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                showAddOrEditExamDialog(exam);
            } else if (which == 1) {
                publishExamAnnouncement(exam);
            } else if (which == 2) {
                deleteExam(exam);
            }
        });
        builder.show();
    }

    private void publishExamAnnouncement(Exam exam) {
        String notifId = UUID.randomUUID().toString();
        Map<String, Object> notif = new HashMap<>();
        notif.put("id", notifId);
        notif.put("title", "Exam Published: " + exam.getExamTitle());
        notif.put("message", exam.getCourseName() + " on " + exam.getDate() + " at " + exam.getTime() + " (" + exam.getLocation() + ").");
        notif.put("timestamp", "Just Now");

        db.collection("announcements").document(notifId).set(notif)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Exam Announcement Published Successfully!", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Published Locally", Toast.LENGTH_SHORT).show());
    }

    private void deleteExam(Exam exam) {
        db.collection("exams").document(exam.getId()).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Exam Deleted Successfully", Toast.LENGTH_SHORT).show();
                    loadExams();
                })
                .addOnFailureListener(e -> {
                    examList.remove(exam);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Exam Removed Locally", Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddOrEditExamDialog(Exam existingExam) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(existingExam == null ? "Create New Examination Schedule" : "Edit Examination Schedule");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_exam, null);
        builder.setView(dialogView);

        EditText etTitle = dialogView.findViewById(R.id.etExamTitleInput);
        EditText etCourse = dialogView.findViewById(R.id.etExamCourseInput);
        EditText etDate = dialogView.findViewById(R.id.etExamDateInput);
        EditText etTime = dialogView.findViewById(R.id.etExamTimeInput);
        EditText etLocation = dialogView.findViewById(R.id.etExamLocationInput);

        if (existingExam != null) {
            etTitle.setText(existingExam.getExamTitle());
            etCourse.setText(existingExam.getCourseName());
            etDate.setText(existingExam.getDate());
            etTime.setText(existingExam.getTime());
            etLocation.setText(existingExam.getLocation());
        }

        builder.setPositiveButton("Save Exam", (dialog, which) -> {
            String titleStr = etTitle.getText().toString().trim();
            String courseStr = etCourse.getText().toString().trim();
            String dateStr = etDate.getText().toString().trim();
            String timeStr = etTime.getText().toString().trim();
            String locationStr = etLocation.getText().toString().trim();

            if (TextUtils.isEmpty(titleStr)) titleStr = "Midterm Examination";
            if (TextUtils.isEmpty(courseStr)) return;
            if (TextUtils.isEmpty(dateStr)) dateStr = "Nov 20, 2025";
            if (TextUtils.isEmpty(timeStr)) timeStr = "10:00 AM";
            if (TextUtils.isEmpty(locationStr)) locationStr = "Hall A - Room 302";

            String id = existingExam != null ? existingExam.getId() : UUID.randomUUID().toString();
            Exam exam = new Exam(id, courseStr, titleStr, dateStr, timeStr, locationStr);

            db.collection("exams").document(id).set(exam)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(ExamsActivity.this, "Exam Saved Successfully!", Toast.LENGTH_SHORT).show();
                        loadExams();
                    })
                    .addOnFailureListener(e -> {
                        if (existingExam == null) examList.add(exam);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(ExamsActivity.this, "Exam Saved Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

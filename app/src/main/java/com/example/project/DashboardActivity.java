package com.example.project;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class DashboardActivity extends AppCompatActivity {
    private TextView tvWelcome, tvStudentMeta, tvRoleBadge;
    private TextView tvTitleAssignments, tvSubCourses, tvSubTimetable, tvSubAssignments, tvSubAttendance, tvSubExams;
    private MaterialCardView cardAiAssistant, cardCourses, cardTimetable, cardAssignments, cardAttendance, cardExams, cardFaq;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean("is_logged_in", false);

        if (mAuth.getCurrentUser() == null && !isLoggedIn) {
            startActivity(new Intent(DashboardActivity.this, WelcomeActivity.class));
            finish();
            return;
        }

        userRole = prefs.getString("user_role", "Student");

        tvWelcome = findViewById(R.id.tvWelcome);
        tvStudentMeta = findViewById(R.id.tvStudentMeta);
        tvRoleBadge = findViewById(R.id.tvRoleBadge);

        tvTitleAssignments = findViewById(R.id.tvTitleAssignments);
        tvSubCourses = findViewById(R.id.tvSubCourses);
        tvSubTimetable = findViewById(R.id.tvSubTimetable);
        tvSubAssignments = findViewById(R.id.tvSubAssignments);
        tvSubAttendance = findViewById(R.id.tvSubAttendance);
        tvSubExams = findViewById(R.id.tvSubExams);

        cardAiAssistant = findViewById(R.id.cardAiAssistant);
        cardCourses = findViewById(R.id.cardCourses);
        cardTimetable = findViewById(R.id.cardTimetable);
        cardAssignments = findViewById(R.id.cardAssignments);
        cardAttendance = findViewById(R.id.cardAttendance);
        cardExams = findViewById(R.id.cardExams);
        cardFaq = findViewById(R.id.cardFaq);

        renderDashboardUI(null);
        loadStudentProfile();

        findViewById(R.id.btnNotifBell).setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));
        findViewById(R.id.btnOpenChat).setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
        if (cardAiAssistant != null) cardAiAssistant.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
        if (cardCourses != null) cardCourses.setOnClickListener(v -> startActivity(new Intent(this, CoursesActivity.class)));
        if (cardTimetable != null) cardTimetable.setOnClickListener(v -> startActivity(new Intent(this, TimetableActivity.class)));
        
        if (cardAssignments != null) {
            cardAssignments.setOnClickListener(v -> {
                if ("Teacher".equalsIgnoreCase(userRole)) {
                    startActivity(new Intent(this, TeacherAssignmentsActivity.class));
                } else if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
                    startActivity(new Intent(this, AdminTeachersActivity.class));
                } else {
                    startActivity(new Intent(this, AssignmentsActivity.class));
                }
            });
        }

        if (cardAttendance != null) {
            cardAttendance.setOnClickListener(v -> {
                if ("Teacher".equalsIgnoreCase(userRole)) {
                    startActivity(new Intent(this, TeacherAttendanceActivity.class));
                } else if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
                    Toast.makeText(this, "Opening Departmental Attendance Audit & Reports", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, AttendanceActivity.class));
                } else {
                    startActivity(new Intent(this, AttendanceActivity.class));
                }
            });
        }

        if (cardExams != null) cardExams.setOnClickListener(v -> startActivity(new Intent(this, ExamsActivity.class)));
        if (cardFaq != null) cardFaq.setOnClickListener(v -> startActivity(new Intent(this, FaqActivity.class)));

        findViewById(R.id.navHome).setOnClickListener(v -> Toast.makeText(this, "You are on Home Dashboard", Toast.LENGTH_SHORT).show());
        findViewById(R.id.navCourses).setOnClickListener(v -> startActivity(new Intent(this, CoursesActivity.class)));
        findViewById(R.id.navChat).setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
        findViewById(R.id.navAlerts).setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));
        findViewById(R.id.navProfile).setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void loadStudentProfile() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        String email = mAuth.getCurrentUser().getEmail();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    StudentProfile profile = null;
                    if (documentSnapshot.exists()) {
                        profile = documentSnapshot.toObject(StudentProfile.class);
                        if (profile != null && profile.getRole() != null && !profile.getRole().trim().isEmpty()) {
                            userRole = profile.getRole();
                        }
                    }

                    if (email != null) {
                        String lower = email.toLowerCase();
                        if (lower.contains("admin") || lower.contains("hod")) {
                            userRole = "Admin/HoD";
                            if (documentSnapshot.exists()) {
                                db.collection("users").document(uid).update("role", "Admin/HoD");
                            }
                        } else if (lower.contains("teacher") || lower.contains("prof")) {
                            userRole = "Teacher";
                            if (documentSnapshot.exists()) {
                                db.collection("users").document(uid).update("role", "Teacher");
                            }
                        }
                    }

                    getSharedPreferences("app_settings", MODE_PRIVATE).edit().putString("user_role", userRole).apply();
                    renderDashboardUI(profile);
                })
                .addOnFailureListener(e -> {
                    if (email != null) {
                        String lower = email.toLowerCase();
                        if (lower.contains("admin") || lower.contains("hod")) {
                            userRole = "Admin/HoD";
                        } else if (lower.contains("teacher") || lower.contains("prof")) {
                            userRole = "Teacher";
                        }
                    }
                    getSharedPreferences("app_settings", MODE_PRIVATE).edit().putString("user_role", userRole).apply();
                    renderDashboardUI(null);
                });
    }

    private void renderDashboardUI(StudentProfile profile) {
        String name = profile != null && profile.getName() != null ? profile.getName() : "User";
        String id = profile != null && profile.getStudentId() != null ? profile.getStudentId() : "ID: 2026-001";
        String dept = profile != null && profile.getDepartment() != null ? profile.getDepartment() : "Computer Science";
        String sem = profile != null && profile.getSemester() != null ? profile.getSemester() : "Semester 5";

        tvRoleBadge.setText(userRole.toUpperCase());

        if ("Teacher".equalsIgnoreCase(userRole)) {
            tvWelcome.setText("Welcome, Prof. " + name);
            tvStudentMeta.setText("Faculty ID: " + id + " | " + dept);
            tvRoleBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.role_teacher));

            tvTitleAssignments.setText("Assignments");
            tvSubCourses.setText("Assigned Classes");
            tvSubAssignments.setText("Create & Grade");
            tvSubAttendance.setText("Mark Registers");
            tvSubTimetable.setText("Teaching Schedule");
            tvSubExams.setText("Invigilation & Venues");

        } else if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
            tvWelcome.setText("Welcome, " + name + " (HoD)");
            tvStudentMeta.setText("Department: " + dept + " | Head of Department");
            tvRoleBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.role_admin));

            tvTitleAssignments.setText("Create Account");
            tvSubCourses.setText("Course Catalog & Faculty");
            tvSubAssignments.setText("Provision Faculty & Students");
            tvSubAttendance.setText("Dept. Attendance Audit");
            tvSubTimetable.setText("Master Schedule");
            tvSubExams.setText("Manage Exam Schedules");

        } else {
            tvWelcome.setText("Welcome, " + name);
            tvStudentMeta.setText("ID: " + id + " | " + sem);
            tvRoleBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.role_student));

            tvTitleAssignments.setText("Assignments");
            tvSubCourses.setText("View Enrolled");
            tvSubAssignments.setText("Deadlines & Submissions");
            tvSubAttendance.setText("Monitor Records");
            tvSubTimetable.setText("Fall 2026 Schedule");
            tvSubExams.setText("Schedules & Venues");
        }
    }
}

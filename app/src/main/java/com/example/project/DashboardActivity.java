package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class DashboardActivity extends AppCompatActivity {
    private TextView tvWelcome, tvStudentMeta, tvRoleBadge;
    private MaterialCardView cardAiAssistant, cardCourses, cardTimetable, cardAssignments, cardAttendance, cardExams, cardFaq, cardNotifications, cardProfile;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(DashboardActivity.this, LoginActivity.class));
            finish();
            return;
        }

        tvWelcome = findViewById(R.id.tvWelcome);
        tvStudentMeta = findViewById(R.id.tvStudentMeta);
        tvRoleBadge = findViewById(R.id.tvRoleBadge);

        cardAiAssistant = findViewById(R.id.cardAiAssistant);
        cardCourses = findViewById(R.id.cardCourses);
        cardTimetable = findViewById(R.id.cardTimetable);
        cardAssignments = findViewById(R.id.cardAssignments);
        cardAttendance = findViewById(R.id.cardAttendance);
        cardExams = findViewById(R.id.cardExams);
        cardFaq = findViewById(R.id.cardFaq);
        cardNotifications = findViewById(R.id.cardNotifications);
        cardProfile = findViewById(R.id.cardProfile);

        loadStudentProfile();

        findViewById(R.id.btnOpenChat).setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
        cardAiAssistant.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
        cardCourses.setOnClickListener(v -> startActivity(new Intent(this, CoursesActivity.class)));
        cardTimetable.setOnClickListener(v -> startActivity(new Intent(this, TimetableActivity.class)));
        cardAssignments.setOnClickListener(v -> startActivity(new Intent(this, AssignmentsActivity.class)));
        cardAttendance.setOnClickListener(v -> startActivity(new Intent(this, AttendanceActivity.class)));
        cardExams.setOnClickListener(v -> startActivity(new Intent(this, ExamsActivity.class)));
        cardFaq.setOnClickListener(v -> startActivity(new Intent(this, FaqActivity.class)));
        cardNotifications.setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));
        cardProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void loadStudentProfile() {
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        StudentProfile profile = documentSnapshot.toObject(StudentProfile.class);
                        if (profile != null) {
                            tvWelcome.setText("Welcome, " + profile.getName());
                            tvStudentMeta.setText("ID: " + profile.getStudentId() + " | " + profile.getDepartment());
                            
                            String role = profile.getRole();
                            tvRoleBadge.setText(role.toUpperCase());

                            if ("Teacher".equalsIgnoreCase(role)) {
                                tvRoleBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.role_teacher));
                            } else if ("Admin/HoD".equalsIgnoreCase(role) || "Admin".equalsIgnoreCase(role)) {
                                tvRoleBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.role_admin));
                            } else {
                                tvRoleBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.role_student));
                            }
                        }
                    }
                });
    }
}

package com.example.project;

import android.content.Intent;
import android.content.SharedPreferences;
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

public class CoursesActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private CourseAdapter adapter;
    private List<Course> courseList;
    private TextView tvTitle, tvSubTitle;
    private Button btnAddCourse;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_courses);

        SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
        userRole = prefs.getString("user_role", "Student");

        tvTitle = findViewById(R.id.tvCoursesTitle);
        tvSubTitle = findViewById(R.id.tvCoursesSubTitle);
        btnAddCourse = findViewById(R.id.btnAddCourse);

        recyclerView = findViewById(R.id.recyclerViewCourses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        courseList = new ArrayList<>();

        adapter = new CourseAdapter(courseList, userRole, course -> {
            if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
                showAdminManageCourseOptions(course);
            } else if ("Teacher".equalsIgnoreCase(userRole)) {
                showTeacherCourseOptions(course);
            } else {
                showStudentCourseDetails(course);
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

        View navChat = findViewById(R.id.navChat);
        if (navChat != null) navChat.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));

        View navAlerts = findViewById(R.id.navAlerts);
        if (navAlerts != null) navAlerts.setOnClickListener(v -> startActivity(new Intent(this, NotificationsActivity.class)));

        View navProfile = findViewById(R.id.navProfile);
        if (navProfile != null) navProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));

        updateRoleHeaderAndLoadData();
        btnAddCourse.setOnClickListener(v -> showAddOrEditCourseDialog(null));
    }

    private void updateRoleHeaderAndLoadData() {
        adapter.setUserRole(userRole);

        if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
            btnAddCourse.setVisibility(View.VISIBLE);
            tvTitle.setText("Master Course Catalog & Curriculum");
            tvSubTitle.setText("Creates, edits and deletes courses, assigns teachers, manages student enrollment");
        } else if ("Teacher".equalsIgnoreCase(userRole)) {
            btnAddCourse.setVisibility(View.GONE);
            tvTitle.setText("My Assigned Teaching Classes");
            tvSubTitle.setText("Uploads notes & presentations, creates assignments, views enrolled students");
        } else {
            btnAddCourse.setVisibility(View.GONE);
            tvTitle.setText("My Enrolled Courses");
            tvSubTitle.setText("Views enrolled courses, learning materials, assignments and deadlines");
        }
        loadCourses();
    }

    private void loadCourses() {
        db.collection("courses").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    courseList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Course course = doc.toObject(Course.class);
                        courseList.add(course);
                    }
                    if (courseList.isEmpty()) {
                        addSampleCourses();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    addSampleCourses();
                });
    }

    private void addSampleCourses() {
        courseList.add(new Course("1", "CS101", "Data Structures & Algorithms", "Advanced linear and non-linear data structures.", "Dr. Alan Turing", "Mon, Wed 10:00 AM"));
        courseList.add(new Course("2", "CS102", "Mobile Application Development", "Android & iOS native and cross-platform architecture.", "Dr. Grace Hopper", "Tue, Thu 2:00 PM"));
        courseList.add(new Course("3", "CS103", "Artificial Intelligence", "Machine learning, neural networks, and generative AI.", "Dr. John McCarthy", "Fri 9:00 AM"));
        adapter.notifyDataSetChanged();
    }

    private void showAdminManageCourseOptions(Course course) {
        CharSequence[] options = new CharSequence[]{"Edit Course Details", "Assign Faculty Instructor", "Delete Course"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Manage Course: " + course.getName());
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                showAddOrEditCourseDialog(course);
            } else if (which == 1) {
                showAssignTeacherDialog(course);
            } else if (which == 2) {
                deleteCourse(course);
            }
        });
        builder.show();
    }

    private void showTeacherCourseOptions(Course course) {
        CharSequence[] options = new CharSequence[]{"Upload Notes & Presentations", "Create Course Assignment", "View Enrolled Student Roster"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Teacher Class: " + course.getName());
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                Toast.makeText(this, "Upload Notes Portal Opened for " + course.getName(), Toast.LENGTH_SHORT).show();
            } else if (which == 1) {
                startActivity(new Intent(this, TeacherAssignmentsActivity.class));
            } else if (which == 2) {
                Toast.makeText(this, "Enrolled Roster: 45 Students in " + course.getName(), Toast.LENGTH_SHORT).show();
            }
        });
        builder.show();
    }

    private void showStudentCourseDetails(Course course) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(course.getCode() + ": " + course.getName());
        builder.setMessage("Instructor: " + course.getInstructor() + "\nSchedule: " + course.getSchedule() + "\n\nDescription:\n" + course.getDescription());
        builder.setPositiveButton("Close", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void showAssignTeacherDialog(Course course) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Assign Instructor to " + course.getCode());

        EditText etInstructor = new EditText(this);
        etInstructor.setHint("Faculty Full Name (e.g. Dr. Alan Turing)");
        etInstructor.setText(course.getInstructor());
        builder.setView(etInstructor);

        builder.setPositiveButton("Assign Teacher", (dialog, which) -> {
            String newTeacher = etInstructor.getText().toString().trim();
            if (TextUtils.isEmpty(newTeacher)) return;

            course.setInstructor(newTeacher);
            db.collection("courses").document(course.getId()).set(course)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(CoursesActivity.this, "Instructor Assigned Successfully!", Toast.LENGTH_SHORT).show();
                        loadCourses();
                    })
                    .addOnFailureListener(e -> Toast.makeText(CoursesActivity.this, "Teacher Assigned Locally", Toast.LENGTH_SHORT).show());
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void deleteCourse(Course course) {
        db.collection("courses").document(course.getId()).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Course Deleted Successfully", Toast.LENGTH_SHORT).show();
                    loadCourses();
                })
                .addOnFailureListener(e -> {
                    courseList.remove(course);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Course Removed Locally", Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddOrEditCourseDialog(Course existingCourse) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(existingCourse == null ? "Add New University Course" : "Edit Course Details");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_course, null);
        builder.setView(dialogView);

        EditText etCode = dialogView.findViewById(R.id.etCourseCode);
        EditText etName = dialogView.findViewById(R.id.etCourseName);
        EditText etInstructor = dialogView.findViewById(R.id.etCourseInstructor);
        EditText etSchedule = dialogView.findViewById(R.id.etCourseSchedule);
        EditText etDesc = dialogView.findViewById(R.id.etCourseDesc);

        if (existingCourse != null) {
            etCode.setText(existingCourse.getCode());
            etName.setText(existingCourse.getName());
            etInstructor.setText(existingCourse.getInstructor());
            etSchedule.setText(existingCourse.getSchedule());
            etDesc.setText(existingCourse.getDescription());
        }

        builder.setPositiveButton("Save Course", (dialog, which) -> {
            String code = etCode.getText().toString().trim();
            String name = etName.getText().toString().trim();
            String instructor = etInstructor.getText().toString().trim();
            String schedule = etSchedule.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();

            if (TextUtils.isEmpty(code)) code = "CS104";
            if (TextUtils.isEmpty(name)) return;
            if (TextUtils.isEmpty(instructor)) instructor = "Dr. Faculty";
            if (TextUtils.isEmpty(schedule)) schedule = "Mon, Wed 11:00 AM";

            String id = existingCourse != null ? existingCourse.getId() : UUID.randomUUID().toString();
            Course course = new Course(id, code, name, desc, instructor, schedule);

            db.collection("courses").document(id).set(course)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(CoursesActivity.this, "Course Saved Successfully!", Toast.LENGTH_SHORT).show();
                        loadCourses();
                    })
                    .addOnFailureListener(e -> {
                        if (existingCourse == null) courseList.add(course);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(CoursesActivity.this, "Course Saved Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

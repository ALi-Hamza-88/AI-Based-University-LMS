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

public class CoursesActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private CourseAdapter adapter;
    private List<Course> courseList;
    private TextView tvTitle, tvSubTitle;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_courses);

        tvTitle = findViewById(R.id.tvCoursesTitle);
        tvSubTitle = findViewById(R.id.tvCoursesSubTitle);

        recyclerView = findViewById(R.id.recyclerViewCourses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        courseList = new ArrayList<>();
        adapter = new CourseAdapter(courseList);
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
            tvTitle.setText("Course Catalog & Curriculum");
            tvSubTitle.setText("Manage Departmental Offerings, Course Codes & Faculty Assignments");
        } else if ("Teacher".equalsIgnoreCase(userRole)) {
            tvTitle.setText("My Assigned Teaching Classes");
            tvSubTitle.setText("Subjects & Classes Assigned for Fall 2026");
        } else {
            tvTitle.setText("My Enrolled Courses");
            tvSubTitle.setText("Your Enrolled Subjects & Class Schedules");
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
                    Toast.makeText(this, "Error loading courses: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    addSampleCourses();
                });
    }

    private void addSampleCourses() {
        courseList.add(new Course("1", "CS101", "Data Structures & Algorithms", "Advanced linear and non-linear data structures.", "Dr. Alan Turing", "Mon, Wed 10:00 AM"));
        courseList.add(new Course("2", "CS102", "Mobile Application Development", "Android & iOS native and cross-platform architecture.", "Dr. Grace Hopper", "Tue, Thu 2:00 PM"));
        courseList.add(new Course("3", "CS103", "Artificial Intelligence", "Machine learning, neural networks, and generative AI.", "Dr. John McCarthy", "Fri 9:00 AM"));
        adapter.notifyDataSetChanged();
    }
}

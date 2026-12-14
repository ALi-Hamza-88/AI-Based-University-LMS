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

public class ExamsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ExamAdapter adapter;
    private List<Exam> examList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_exams);

        recyclerView = findViewById(R.id.recyclerViewExams);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        examList = new ArrayList<>();
        adapter = new ExamAdapter(examList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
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
}

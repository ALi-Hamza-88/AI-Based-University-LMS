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

public class FaqActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private FaqAdapter adapter;
    private List<Faq> faqList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faq);

        recyclerView = findViewById(R.id.recyclerViewFaq);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        faqList = new ArrayList<>();
        adapter = new FaqAdapter(faqList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        loadFaqs();
    }

    private void loadFaqs() {
        db.collection("faqs").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    faqList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Faq faq = doc.toObject(Faq.class);
                        faqList.add(faq);
                    }
                    if (faqList.isEmpty()) {
                        addSampleFaqs();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading FAQs", Toast.LENGTH_SHORT).show();
                    addSampleFaqs();
                });
    }

    private void addSampleFaqs() {
        faqList.add(new Faq("f1", "Registration & Enrollment", "How do I register for courses for next semester?", "Course registration opens 2 weeks before the start of each semester via the student portal or department office."));
        faqList.add(new Faq("f2", "Attendance Policy", "What is the minimum attendance requirement?", "Students are required to maintain a minimum of 75% attendance in each subject to be eligible to sit for final examinations."));
        faqList.add(new Faq("f3", "Assignment Submissions", "Can I update or resubmit an assignment before the deadline?", "Yes, you can update your assignment submission notes anytime before the posted deadline."));
        faqList.add(new Faq("f4", "Examinations", "Where can I view my exam hall allocation?", "Exam locations and seating hall numbers are published in the Examination Schedule section 1 week prior to exams."));
        adapter.notifyDataSetChanged();
    }
}

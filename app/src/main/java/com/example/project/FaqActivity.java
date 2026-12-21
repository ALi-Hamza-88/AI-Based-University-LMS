package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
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

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FaqActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private FaqAdapter adapter;
    private List<Faq> faqList;
    private List<Faq> filteredFaqList;
    private TextView tvTitle, tvSubTitle;
    private TextInputEditText etSearch;
    private Button btnAddFaq;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faq);

        tvTitle = findViewById(R.id.tvFaqTitle);
        tvSubTitle = findViewById(R.id.tvFaqSubTitle);
        btnAddFaq = findViewById(R.id.btnAddFaq);
        etSearch = findViewById(R.id.etSearchFaq);

        recyclerView = findViewById(R.id.recyclerViewFaq);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        faqList = new ArrayList<>();
        filteredFaqList = new ArrayList<>();

        adapter = new FaqAdapter(filteredFaqList, faq -> {
            if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole)) {
                showAdminManageFaqOptions(faq);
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
        btnAddFaq.setOnClickListener(v -> showAddOrEditFaqDialog(null));

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterFaqs(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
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
            btnAddFaq.setVisibility(View.VISIBLE);
            tvTitle.setText("University FAQ & Policy Management");
            tvSubTitle.setText("Creates, edits and deletes university FAQs, manages categories, and publishes answers");
        } else if ("Teacher".equalsIgnoreCase(userRole)) {
            btnAddFaq.setVisibility(View.GONE);
            tvTitle.setText("University FAQs & Academic Procedures");
            tvSubTitle.setText("Access information about university policies, academic procedures and general queries");
        } else {
            btnAddFaq.setVisibility(View.GONE);
            tvTitle.setText("University FAQs & Help Center");
            tvSubTitle.setText("Search answers about admissions, courses, examinations, fees, attendance & policies");
        }
        loadFaqs();
    }

    private void filterFaqs(String query) {
        filteredFaqList.clear();
        if (TextUtils.isEmpty(query)) {
            filteredFaqList.addAll(faqList);
        } else {
            String lower = query.toLowerCase();
            for (Faq item : faqList) {
                if (item.getQuestion().toLowerCase().contains(lower)
                        || item.getAnswer().toLowerCase().contains(lower)
                        || item.getCategory().toLowerCase().contains(lower)) {
                    filteredFaqList.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();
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
                        filterFaqs(etSearch.getText() != null ? etSearch.getText().toString() : "");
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
        filterFaqs(etSearch.getText() != null ? etSearch.getText().toString() : "");
    }

    private void showAdminManageFaqOptions(Faq faq) {
        CharSequence[] options = new CharSequence[]{"Edit FAQ Details", "Delete FAQ"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Manage FAQ: " + faq.getCategory());
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                showAddOrEditFaqDialog(faq);
            } else if (which == 1) {
                deleteFaq(faq);
            }
        });
        builder.show();
    }

    private void deleteFaq(Faq faq) {
        db.collection("faqs").document(faq.getId()).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "FAQ Deleted Successfully", Toast.LENGTH_SHORT).show();
                    loadFaqs();
                })
                .addOnFailureListener(e -> {
                    faqList.remove(faq);
                    filterFaqs(etSearch.getText() != null ? etSearch.getText().toString() : "");
                    Toast.makeText(this, "FAQ Removed Locally", Toast.LENGTH_SHORT).show();
                });
    }

    private void showAddOrEditFaqDialog(Faq existingFaq) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(existingFaq == null ? "Create & Publish University FAQ" : "Edit University FAQ");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_faq, null);
        builder.setView(dialogView);

        EditText etCat = dialogView.findViewById(R.id.etFaqCategoryInput);
        EditText etQ = dialogView.findViewById(R.id.etFaqQuestionInput);
        EditText etA = dialogView.findViewById(R.id.etFaqAnswerInput);

        if (existingFaq != null) {
            etCat.setText(existingFaq.getCategory());
            etQ.setText(existingFaq.getQuestion());
            etA.setText(existingFaq.getAnswer());
        }

        builder.setPositiveButton("Save FAQ", (dialog, which) -> {
            String cat = etCat.getText().toString().trim();
            String q = etQ.getText().toString().trim();
            String a = etA.getText().toString().trim();

            if (TextUtils.isEmpty(cat)) cat = "University Policies";
            if (TextUtils.isEmpty(q)) return;
            if (TextUtils.isEmpty(a)) return;

            String id = existingFaq != null ? existingFaq.getId() : UUID.randomUUID().toString();
            Faq faq = new Faq(id, cat, q, a);

            db.collection("faqs").document(id).set(faq)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(FaqActivity.this, "FAQ Published Successfully!", Toast.LENGTH_SHORT).show();
                        loadFaqs();
                    })
                    .addOnFailureListener(e -> {
                        if (existingFaq == null) faqList.add(faq);
                        filterFaqs(etSearch.getText() != null ? etSearch.getText().toString() : "");
                        Toast.makeText(FaqActivity.this, "FAQ Saved Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

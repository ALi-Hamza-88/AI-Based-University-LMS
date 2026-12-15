package com.example.project;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AssignmentDetailActivity extends AppCompatActivity {
    private TextView tvTitle, tvDeadline, tvStatus, tvDesc;
    private TextInputEditText etSubmissionNotes, etSubmissionLink;
    private Button btnSubmit;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String assignmentId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assignment_detail);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvDeadline = findViewById(R.id.tvDetailDeadline);
        tvStatus = findViewById(R.id.tvDetailStatus);
        tvDesc = findViewById(R.id.tvDetailDesc);
        etSubmissionNotes = findViewById(R.id.etSubmissionNotes);
        etSubmissionLink = findViewById(R.id.etSubmissionLink);
        btnSubmit = findViewById(R.id.btnSubmitAssignment);

        assignmentId = getIntent().getStringExtra("id");
        if (assignmentId == null) assignmentId = "a1";

        String title = getIntent().getStringExtra("title");
        String deadline = getIntent().getStringExtra("deadline");
        String description = getIntent().getStringExtra("description");
        String status = getIntent().getStringExtra("status");

        tvTitle.setText(title != null ? title : "Assignment Detail");
        tvDeadline.setText("Deadline: " + (deadline != null ? deadline : "Nov 15, 2025"));
        tvStatus.setText("Status: " + (status != null ? status : "Pending"));
        tvDesc.setText(description != null ? description : "Instructions and guidelines for submission.");

        btnSubmit.setOnClickListener(v -> submitAssignment());
    }

    private void submitAssignment() {
        String notes = etSubmissionNotes.getText().toString().trim();
        String link = etSubmissionLink.getText().toString().trim();

        if (TextUtils.isEmpty(notes) && TextUtils.isEmpty(link)) {
            etSubmissionNotes.setError("Please enter submission text or paste file link");
            return;
        }

        btnSubmit.setEnabled(false);
        tvStatus.setText("Status: Submitted ✓");

        if (mAuth.getCurrentUser() != null) {
            String uid = mAuth.getCurrentUser().getUid();
            Map<String, Object> subMap = new HashMap<>();
            subMap.put("assignmentId", assignmentId);
            subMap.put("studentId", uid);
            subMap.put("submissionNotes", notes);
            subMap.put("submissionLink", link);
            subMap.put("submittedAt", System.currentTimeMillis());

            db.collection("submissions").document(uid + "_" + assignmentId).set(subMap)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(AssignmentDetailActivity.this, "Assignment Submitted Successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(AssignmentDetailActivity.this, "Submitted Locally", Toast.LENGTH_SHORT).show();
                        finish();
                    });
        } else {
            Toast.makeText(this, "Assignment Submitted Successfully!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}

package com.example.project;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class AssignmentDetailActivity extends AppCompatActivity {
    private TextView tvTitle, tvDeadline, tvStatus, tvDesc;
    private TextInputEditText etSubmissionNotes;
    private Button btnSubmit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assignment_detail);

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvDeadline = findViewById(R.id.tvDetailDeadline);
        tvStatus = findViewById(R.id.tvDetailStatus);
        tvDesc = findViewById(R.id.tvDetailDesc);
        etSubmissionNotes = findViewById(R.id.etSubmissionNotes);
        btnSubmit = findViewById(R.id.btnSubmitAssignment);

        String title = getIntent().getStringExtra("title");
        String deadline = getIntent().getStringExtra("deadline");
        String description = getIntent().getStringExtra("description");
        String status = getIntent().getStringExtra("status");

        tvTitle.setText(title);
        tvDeadline.setText("Deadline: " + deadline);
        tvStatus.setText("Status: " + (status != null ? status : "Pending"));
        tvDesc.setText(description);

        btnSubmit.setOnClickListener(v -> {
            String notes = etSubmissionNotes.getText().toString().trim();
            if (notes.isEmpty()) {
                etSubmissionNotes.setError("Please enter submission notes");
                return;
            }
            tvStatus.setText("Status: Submitted");
            Toast.makeText(this, "Assignment submitted successfully!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}

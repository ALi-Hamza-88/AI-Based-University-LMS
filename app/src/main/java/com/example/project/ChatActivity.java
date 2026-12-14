package com.example.project;

import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {
    private RecyclerView recyclerViewChat;
    private ChatAdapter adapter;
    private List<ChatMessage> messageList;
    private TextInputEditText etMessage;
    private Button btnSend;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String academicContext = "Loading student university records from database...";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        recyclerViewChat = findViewById(R.id.recyclerViewChat);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);

        messageList = new ArrayList<>();
        adapter = new ChatAdapter(messageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        recyclerViewChat.setLayoutManager(layoutManager);
        recyclerViewChat.setAdapter(adapter);

        messageList.add(new ChatMessage("Hello! I am your AI Academic Assistant. I am connected to your university database (Courses, Assignments, Attendance, Exams, Timetable). How can I assist you with your academic records today?", false, System.currentTimeMillis()));
        adapter.notifyDataSetChanged();

        fetchUniversityDataForContext();

        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void fetchUniversityDataForContext() {
        StringBuilder sb = new StringBuilder();
        sb.append("You are an AI Academic Assistant for university students. You must answer questions strictly based on the following student university records stored in the app's database. If the answer is not contained within these records, politely inform the user that their university record does not contain that information.\n\n");

        if (mAuth.getCurrentUser() != null) {
            db.collection("users").document(mAuth.getCurrentUser().getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            StudentProfile profile = doc.toObject(StudentProfile.class);
                            if (profile != null) {
                                sb.append("Student Name: ").append(profile.getName())
                                  .append(" (ID: ").append(profile.getStudentId())
                                  .append(", Dept: ").append(profile.getDepartment()).append(")\n");
                            }
                        }
                    });
        }

        db.collection("courses").get().addOnSuccessListener(snapshots -> {
            sb.append("Enrolled Courses:\n");
            for (QueryDocumentSnapshot doc : snapshots) {
                Course c = doc.toObject(Course.class);
                sb.append("- ").append(c.getCode()).append(": ").append(c.getName())
                  .append(" (Instructor: ").append(c.getInstructor())
                  .append(", Schedule: ").append(c.getSchedule()).append(")\n");
            }
        });

        db.collection("assignments").get().addOnSuccessListener(snapshots -> {
            sb.append("Assignments:\n");
            for (QueryDocumentSnapshot doc : snapshots) {
                Assignment a = doc.toObject(Assignment.class);
                sb.append("- ").append(a.getTitle()).append(" (Deadline: ").append(a.getDeadline())
                  .append(", Status: ").append(a.getStatus()).append("): ").append(a.getDescription()).append("\n");
            }
        });

        db.collection("attendance").get().addOnSuccessListener(snapshots -> {
            sb.append("Attendance Records:\n");
            for (QueryDocumentSnapshot doc : snapshots) {
                AttendanceRecord r = doc.toObject(AttendanceRecord.class);
                sb.append("- ").append(r.getCourseName()).append(": Attended ")
                  .append(r.getClassesAttended()).append("/").append(r.getTotalClasses())
                  .append(" classes (").append(r.getPercentage()).append("%)\n");
            }
        });

        db.collection("exams").get().addOnSuccessListener(snapshots -> {
            sb.append("Examination Schedule:\n");
            for (QueryDocumentSnapshot doc : snapshots) {
                Exam e = doc.toObject(Exam.class);
                sb.append("- ").append(e.getExamTitle()).append(" for ").append(e.getCourseName())
                  .append(" on ").append(e.getDate()).append(" at ").append(e.getTime())
                  .append(" at ").append(e.getLocation()).append("\n");
            }
        });

        db.collection("timetable").get().addOnSuccessListener(snapshots -> {
            sb.append("Class Timetable:\n");
            for (QueryDocumentSnapshot doc : snapshots) {
                TimetableEntry t = doc.toObject(TimetableEntry.class);
                sb.append("- ").append(t.getDay()).append(" ").append(t.getPeriod())
                  .append(" (").append(t.getTime()).append("): ").append(t.getCourseName())
                  .append(" for ").append(t.getSection()).append(" in ").append(t.getRoom())
                  .append(" by ").append(t.getInstructor()).append("\n");
            }
        });

        academicContext = sb.toString();
    }

    private void sendMessage() {
        String msg = etMessage.getText().toString().trim();
        if (msg.isEmpty()) return;

        messageList.add(new ChatMessage(msg, true, System.currentTimeMillis()));
        adapter.notifyItemInserted(messageList.size() - 1);
        recyclerViewChat.scrollToPosition(messageList.size() - 1);
        etMessage.setText("");

        String fullPrompt = academicContext + "\n\nStudent Question: " + msg;

        GeminiApiClient.generateResponse(fullPrompt, new GeminiApiClient.GeminiCallback() {
            @Override
            public void onSuccess(String responseText) {
                messageList.add(new ChatMessage(responseText, false, System.currentTimeMillis()));
                adapter.notifyItemInserted(messageList.size() - 1);
                recyclerViewChat.scrollToPosition(messageList.size() - 1);
            }

            @Override
            public void onError(String error) {
                String errorDisplay = "AI Error: Invalid or missing Gemini API Key.\n\nPlease obtain a free Gemini API key from Google AI Studio and enter it in your Profile -> Gemini API Key settings.";
                if (!error.contains("400") && !error.contains("API_KEY_INVALID")) {
                    errorDisplay = "AI Error: " + error;
                }
                messageList.add(new ChatMessage(errorDisplay, false, System.currentTimeMillis()));
                adapter.notifyItemInserted(messageList.size() - 1);
                recyclerViewChat.scrollToPosition(messageList.size() - 1);
            }
        });
    }
}

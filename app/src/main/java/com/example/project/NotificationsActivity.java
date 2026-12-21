package com.example.project;

import android.content.Intent;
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

public class NotificationsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private NotificationAdapter adapter;
    private List<NotificationItem> notificationList;
    private TextView tvTitle, tvSubTitle;
    private Button btnSendNotif;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String userRole = "Student";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        tvTitle = findViewById(R.id.tvNotifHeaderTitle);
        tvSubTitle = findViewById(R.id.tvNotifHeaderSubTitle);
        btnSendNotif = findViewById(R.id.btnSendNotif);

        recyclerView = findViewById(R.id.recyclerViewNotifications);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        notificationList = new ArrayList<>();

        adapter = new NotificationAdapter(notificationList, item -> {
            if ("Admin/HoD".equalsIgnoreCase(userRole) || "Admin".equalsIgnoreCase(userRole) || "Teacher".equalsIgnoreCase(userRole)) {
                showAdminManageNotifOptions(item);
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
        btnSendNotif.setOnClickListener(v -> showSendNotificationDialog(null));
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
            btnSendNotif.setVisibility(View.VISIBLE);
            btnSendNotif.setText("+ University Notice");
            tvTitle.setText("University Announcement Broadcast");
            tvSubTitle.setText("Creates, sends and manages notifications for students and teachers, publishes university announcements");
        } else if ("Teacher".equalsIgnoreCase(userRole)) {
            btnSendNotif.setVisibility(View.VISIBLE);
            btnSendNotif.setText("+ Course Notice");
            tvTitle.setText("Course Announcements & Alerts");
            tvSubTitle.setText("Sends course-related announcements, assignment updates, deadline reminders to enrolled students");
        } else {
            btnSendNotif.setVisibility(View.GONE);
            tvTitle.setText("Academic Notifications & Reminders");
            tvSubTitle.setText("Receives and views notifications about assignments, deadlines, attendance, examinations & results");
        }
        loadNotifications();
    }

    private void loadNotifications() {
        db.collection("announcements").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    notificationList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        NotificationItem item = doc.toObject(NotificationItem.class);
                        notificationList.add(item);
                    }
                    if (notificationList.isEmpty()) {
                        addSampleNotifications();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading notifications", Toast.LENGTH_SHORT).show();
                    addSampleNotifications();
                });
    }

    private void addSampleNotifications() {
        notificationList.add(new NotificationItem("n1", "Assignment Deadline Warning", "Assignment 1 (BST Implementation) is due on Nov 01, 2025 at 11:59 PM.", "Oct 24, 2025", "Assignment"));
        notificationList.add(new NotificationItem("n2", "Midterm Exam Schedule Released", "The midterm examination schedule for Fall 2026 is now live.", "Oct 22, 2025", "Exam"));
        notificationList.add(new NotificationItem("n3", "Campus Holiday Announcement", "Classes will remain suspended on Friday for University Sports Day.", "Oct 20, 2025", "Announcement"));
        adapter.notifyDataSetChanged();
    }

    private void showAdminManageNotifOptions(NotificationItem item) {
        CharSequence[] options = new CharSequence[]{"Edit Notification Details", "Delete Notification"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Manage Notice: " + item.getTitle());
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                showSendNotificationDialog(item);
            } else if (which == 1) {
                deleteNotification(item);
            }
        });
        builder.show();
    }

    private void deleteNotification(NotificationItem item) {
        db.collection("announcements").document(item.getId()).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Notification Deleted Successfully", Toast.LENGTH_SHORT).show();
                    loadNotifications();
                })
                .addOnFailureListener(e -> {
                    notificationList.remove(item);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Notification Removed Locally", Toast.LENGTH_SHORT).show();
                });
    }

    private void showSendNotificationDialog(NotificationItem existingItem) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(existingItem == null ? "Publish & Broadcast Announcement" : "Edit Announcement Details");

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_send_notification, null);
        builder.setView(dialogView);

        EditText etTitle = dialogView.findViewById(R.id.etNotifTitleInput);
        EditText etType = dialogView.findViewById(R.id.etNotifTypeInput);
        EditText etMsg = dialogView.findViewById(R.id.etNotifMessageInput);

        if (existingItem != null) {
            etTitle.setText(existingItem.getTitle());
            etType.setText(existingItem.getType());
            etMsg.setText(existingItem.getMessage());
        }

        builder.setPositiveButton("Publish Notice", (dialog, which) -> {
            String titleStr = etTitle.getText().toString().trim();
            String typeStr = etType.getText().toString().trim();
            String msgStr = etMsg.getText().toString().trim();

            if (TextUtils.isEmpty(titleStr)) titleStr = "Campus Announcement";
            if (TextUtils.isEmpty(typeStr)) typeStr = "Announcement";
            if (TextUtils.isEmpty(msgStr)) return;

            String id = existingItem != null ? existingItem.getId() : UUID.randomUUID().toString();
            NotificationItem item = new NotificationItem(id, titleStr, msgStr, "Just Now", typeStr);

            db.collection("announcements").document(id).set(item)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(NotificationsActivity.this, "Notification Broadcasted Successfully!", Toast.LENGTH_SHORT).show();
                        loadNotifications();
                    })
                    .addOnFailureListener(e -> {
                        if (existingItem == null) notificationList.add(0, item);
                        adapter.notifyDataSetChanged();
                        Toast.makeText(NotificationsActivity.this, "Notice Saved Locally", Toast.LENGTH_SHORT).show();
                    });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}

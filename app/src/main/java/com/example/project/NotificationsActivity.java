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

public class NotificationsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private NotificationAdapter adapter;
    private List<NotificationItem> notificationList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        recyclerView = findViewById(R.id.recyclerViewNotifications);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        notificationList = new ArrayList<>();
        adapter = new NotificationAdapter(notificationList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        loadNotifications();
    }

    private void loadNotifications() {
        db.collection("notifications").get()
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
}

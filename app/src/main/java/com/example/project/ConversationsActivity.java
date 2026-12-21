package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ConversationsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ConversationAdapter adapter;
    private List<Conversation> conversationList;
    private List<Conversation> filteredList;
    private TextInputEditText etSearch;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversations);

        etSearch = findViewById(R.id.etSearchConversations);
        recyclerView = findViewById(R.id.recyclerViewConversations);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        conversationList = new ArrayList<>();
        filteredList = new ArrayList<>();

        adapter = new ConversationAdapter(filteredList,
                conversation -> {
                    Intent intent = new Intent(ConversationsActivity.this, ChatActivity.class);
                    intent.putExtra("conversationId", conversation.getId());
                    startActivity(intent);
                },
                conversation -> confirmDeleteConversation(conversation)
        );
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

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterConversations(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadConversations();
    }

    private void filterConversations(String query) {
        filteredList.clear();
        if (TextUtils.isEmpty(query)) {
            filteredList.addAll(conversationList);
        } else {
            String lower = query.toLowerCase().trim();
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());

            for (Conversation item : conversationList) {
                String title = item.getTitle() != null ? item.getTitle().toLowerCase() : "";
                String dateStr = sdf.format(new Date(item.getTimestamp())).toLowerCase();

                if (title.contains(lower) || dateStr.contains(lower)) {
                    filteredList.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void confirmDeleteConversation(Conversation conversation) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Delete Conversation");
        builder.setMessage("Are you sure you want to delete this chat conversation?");
        builder.setPositiveButton("Delete", (dialog, which) -> deleteConversationFromFirestore(conversation));
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void deleteConversationFromFirestore(Conversation conversation) {
        if (mAuth.getCurrentUser() != null && conversation.getId() != null) {
            String uid = mAuth.getCurrentUser().getUid();
            db.collection("users").document(uid)
                    .collection("conversations").document(conversation.getId()).delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(ConversationsActivity.this, "Conversation Deleted Successfully", Toast.LENGTH_SHORT).show();
                        loadConversations();
                    })
                    .addOnFailureListener(e -> {
                        conversationList.remove(conversation);
                        filterConversations(etSearch.getText() != null ? etSearch.getText().toString() : "");
                        Toast.makeText(ConversationsActivity.this, "Conversation Removed Locally", Toast.LENGTH_SHORT).show();
                    });
        } else {
            conversationList.remove(conversation);
            filterConversations(etSearch.getText() != null ? etSearch.getText().toString() : "");
            Toast.makeText(this, "Conversation Removed Locally", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadConversations() {
        if (mAuth.getCurrentUser() == null) {
            addSampleConversations();
            return;
        }

        String uid = mAuth.getCurrentUser().getUid();
        db.collection("users").document(uid)
                .collection("conversations")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    conversationList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Conversation c = doc.toObject(Conversation.class);
                        conversationList.add(c);
                    }
                    if (conversationList.isEmpty()) {
                        addSampleConversations();
                    } else {
                        filterConversations(etSearch.getText() != null ? etSearch.getText().toString() : "");
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading chat history", Toast.LENGTH_SHORT).show();
                    addSampleConversations();
                });
    }

    private void addSampleConversations() {
        conversationList.add(new Conversation("c1", "Chat about Data Structures & BST", System.currentTimeMillis() - 86400000));
        conversationList.add(new Conversation("c2", "Android Layouts & Responsive UI", System.currentTimeMillis() - 172800000));
        filterConversations(etSearch.getText() != null ? etSearch.getText().toString() : "");
    }
}

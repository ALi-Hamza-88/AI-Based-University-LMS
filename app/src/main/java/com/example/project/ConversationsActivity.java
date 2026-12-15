package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ConversationsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ConversationAdapter adapter;
    private List<Conversation> conversationList;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversations);

        recyclerView = findViewById(R.id.recyclerViewConversations);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        conversationList = new ArrayList<>();
        adapter = new ConversationAdapter(conversationList, conversation -> {
            Intent intent = new Intent(ConversationsActivity.this, ChatActivity.class);
            intent.putExtra("conversationId", conversation.getId());
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        loadConversations();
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
                        adapter.notifyDataSetChanged();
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
        adapter.notifyDataSetChanged();
    }
}

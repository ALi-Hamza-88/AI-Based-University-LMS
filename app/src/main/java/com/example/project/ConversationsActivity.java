package com.example.project;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ConversationsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ConversationAdapter adapter;
    private List<Conversation> conversationList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversations);

        recyclerView = findViewById(R.id.recyclerViewConversations);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        conversationList = new ArrayList<>();
        conversationList.add(new Conversation("c1", "Chat about Data Structures & BST", System.currentTimeMillis() - 86400000));
        conversationList.add(new Conversation("c2", "Android Layouts Help", System.currentTimeMillis() - 172800000));

        adapter = new ConversationAdapter(conversationList, conversation -> {
            startActivity(new Intent(ConversationsActivity.this, ChatActivity.class));
        });
        recyclerView.setAdapter(adapter);
    }
}

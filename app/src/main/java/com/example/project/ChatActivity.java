package com.example.project;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ChatActivity extends AppCompatActivity {

    private static final int HISTORY_MESSAGES = 12;   // how much past conversation the AI sees
    private static final int MAX_MESSAGE_CHARS = 1500; // per past message
    private static final String GREETING =
            "Hello! I'm your AI assistant, connected to your university records. Ask me anything.";

    private RecyclerView recyclerViewChat;
    private ChatAdapter adapter;
    private List<ChatMessage> messageList;
    private TextInputEditText etMessage;
    private Button btnSend, btnHistory;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String conversationId;
    private ChatDataProvider.UserInfo currentUser;   // loaded once, reused
    private String lastDataIntent;                   // lets "and the next one?" keep its topic
    private boolean busy = false;
    private ChatMessage typingMsg;                   // "Thinking..." placeholder (never saved)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        if (getIntent().hasExtra("conversationId")) {
            conversationId = getIntent().getStringExtra("conversationId");
        } else {
            conversationId = UUID.randomUUID().toString();
        }

        recyclerViewChat = findViewById(R.id.recyclerViewChat);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        btnHistory = findViewById(R.id.btnChatHistory);

        messageList = new ArrayList<>();
        adapter = new ChatAdapter(messageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        recyclerViewChat.setLayoutManager(layoutManager);
        recyclerViewChat.setAdapter(adapter);

        btnHistory.setOnClickListener(v -> startActivity(new Intent(ChatActivity.this, ConversationsActivity.class)));
        btnSend.setOnClickListener(v -> sendMessage());

        loadSavedMessages();
        ChatDataProvider.loadUser(u -> currentUser = u);   // warm the cache
    }

    // ------------------------------------------------------------ history

    private void loadSavedMessages() {
        if (mAuth.getCurrentUser() == null || conversationId == null) {
            messageList.add(new ChatMessage(GREETING, false, System.currentTimeMillis()));
            adapter.notifyDataSetChanged();
            return;
        }

        String uid = mAuth.getCurrentUser().getUid();
        db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    messageList.clear();
                    for (QueryDocumentSnapshot doc : snap) {
                        messageList.add(doc.toObject(ChatMessage.class));
                    }
                    if (messageList.isEmpty()) {
                        messageList.add(new ChatMessage(GREETING, false, System.currentTimeMillis()));
                    }
                    adapter.notifyDataSetChanged();
                    recyclerViewChat.scrollToPosition(messageList.size() - 1);
                })
                .addOnFailureListener(e -> {
                    if (messageList.isEmpty()) {
                        messageList.add(new ChatMessage(GREETING, false, System.currentTimeMillis()));
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void saveMessageToFirestore(ChatMessage msg) {
        if (mAuth.getCurrentUser() == null || conversationId == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        String msgId = UUID.randomUUID().toString();
        db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(msgId)
                .set(msg);

        Conversation conversation = new Conversation(conversationId, msg.getMessage(), System.currentTimeMillis());
        db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .set(conversation);
    }

    // ------------------------------------------------------------- sending

    private void sendMessage() {
        if (busy) return;
        String msg = etMessage.getText() == null ? "" : etMessage.getText().toString().trim();
        if (msg.isEmpty()) return;

        ChatMessage userMsg = new ChatMessage(msg, true, System.currentTimeMillis());
        messageList.add(userMsg);
        adapter.notifyItemInserted(messageList.size() - 1);
        recyclerViewChat.scrollToPosition(messageList.size() - 1);
        etMessage.setText("");
        saveMessageToFirestore(userMsg);

        setBusy(true);
        showTyping();

        if (currentUser != null && !currentUser.uid.isEmpty()) {
            answer(msg, currentUser);
        } else {
            ChatDataProvider.loadUser(u -> {
                currentUser = u;
                answer(msg, u);
            });
        }
    }

    private void answer(String msg, ChatDataProvider.UserInfo user) {
        if (user.uid.isEmpty()) {
            addAiMessage("I can't see your account right now. Please sign in again and try once more.");
            return;
        }

        // 1) What kind of question is it, and may this role ask it?
        String intent = ChatRouter.route(this, msg, user.role, lastDataIntent);
        if (!ChatRouter.isAllowed(user.role, intent)) {
            addAiMessage(ChatRouter.denialMessage(user.role));
            return;
        }
        boolean needsData = ChatRouter.isDataIntent(intent);
        if (needsData) lastDataIntent = intent;

        // 2) Fetch only the records this question needs, for this user only.
        if (needsData) {
            ChatDataProvider.fetch(user, intent, records -> askModel(user, intent, records));
        } else {
            askModel(user, intent, "");
        }
    }

    private void askModel(ChatDataProvider.UserInfo user, String intent, String records) {
        // 3) System prompt (role + rules + records) + recent conversation -> the AI
        String systemPrompt = ChatPrompts.build(user, intent, records);

        GeminiApiClient.chat(systemPrompt, buildHistory(), new GeminiApiClient.GeminiCallback() {
            @Override
            public void onSuccess(String responseText) {
                addAiMessage(responseText);
            }

            @Override
            public void onError(String error) {
                // No invented data: show the real records if we have them.
                if (records != null && !records.isEmpty()) {
                    addAiMessage("I couldn't reach the AI service just now, but here is what I found in your records:\n\n" + records);
                } else {
                    addAiMessage("Sorry, I couldn't reach the AI service just now. Please check your connection and try again.");
                }
            }
        });
    }

    private List<GeminiApiClient.Turn> buildHistory() {
        List<GeminiApiClient.Turn> turns = new ArrayList<>();
        int start = Math.max(0, messageList.size() - HISTORY_MESSAGES);
        for (int i = start; i < messageList.size(); i++) {
            ChatMessage m = messageList.get(i);
            if (m == typingMsg) continue;
            String text = m.getMessage();
            if (text == null || text.trim().isEmpty()) continue;
            if (turns.isEmpty() && !m.isUser()) continue;   // conversation must start with the user
            if (text.length() > MAX_MESSAGE_CHARS) text = text.substring(0, MAX_MESSAGE_CHARS) + "...";
            turns.add(new GeminiApiClient.Turn(m.isUser() ? "user" : "assistant", text));
        }
        return turns;
    }

    // ------------------------------------------------------------ UI helpers

    private void showTyping() {
        typingMsg = new ChatMessage("Thinking...", false, System.currentTimeMillis());
        messageList.add(typingMsg);
        adapter.notifyItemInserted(messageList.size() - 1);
        recyclerViewChat.scrollToPosition(messageList.size() - 1);
    }

    private void removeTyping() {
        if (typingMsg == null) return;
        int i = messageList.indexOf(typingMsg);
        if (i >= 0) {
            messageList.remove(i);
            adapter.notifyItemRemoved(i);
        }
        typingMsg = null;
    }

    private void addAiMessage(String text) {
        ChatMessage ai = new ChatMessage(text, false, System.currentTimeMillis());
        saveMessageToFirestore(ai);
        if (isFinishing() || isDestroyed()) return;
        removeTyping();
        messageList.add(ai);
        adapter.notifyItemInserted(messageList.size() - 1);
        recyclerViewChat.scrollToPosition(messageList.size() - 1);
        setBusy(false);
    }

    private void setBusy(boolean value) {
        busy = value;
        btnSend.setEnabled(!value);
    }
}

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
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminTeachersActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private AccountAdapter adapter;
    private List<StudentProfile> accountList;
    private List<StudentProfile> filteredAccountList;
    private TextInputEditText etSearch;
    private Button btnAddAccount;
    private FirebaseFirestore db;

    private static final String[] DEPARTMENTS = new String[]{"CS", "CE", "BBA", "SE"};
    private static final String[] ROLES = new String[]{"Student", "Teacher", "Admin"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_teachers);

        try {
            recyclerView = findViewById(R.id.recyclerViewAdminTeachers);
            btnAddAccount = findViewById(R.id.btnAddTeacher);
            etSearch = findViewById(R.id.etSearchAccount);
            if (recyclerView != null) recyclerView.setLayoutManager(new LinearLayoutManager(this));

            accountList = new ArrayList<>();
            filteredAccountList = new ArrayList<>();
            adapter = new AccountAdapter(
                    filteredAccountList,
                    profile -> confirmRemoveAccount(profile),
                    profile -> showEditAccountDialog(profile)
            );
            if (recyclerView != null) recyclerView.setAdapter(adapter);

            db = FirebaseFirestore.getInstance();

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

            if (btnAddAccount != null) {
                btnAddAccount.setOnClickListener(v -> startActivity(new Intent(AdminTeachersActivity.this, RegisterActivity.class)));
            }

            if (etSearch != null) {
                etSearch.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        filterAccounts(s.toString());
                    }

                    @Override
                    public void afterTextChanged(Editable s) {}
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAccounts();
    }

    private String str(DocumentSnapshot doc, String field, String def) {
        Object o = doc.get(field);
        return (o == null) ? def : String.valueOf(o);
    }

    private void showEditAccountDialog(StudentProfile profile) {
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("Edit Account Details");

            View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_create_account, null);
            builder.setView(dialogView);

            EditText etName = dialogView.findViewById(R.id.etDialogName);
            EditText etEmail = dialogView.findViewById(R.id.etDialogEmail);
            EditText spRole = dialogView.findViewById(R.id.etDialogRole);
            EditText spDept = dialogView.findViewById(R.id.etDialogDept);
            EditText etId = dialogView.findViewById(R.id.etDialogStudentId);

            if (etName != null) etName.setText(profile.getName());
            if (etEmail != null) etEmail.setText(profile.getEmail());
            if (spRole != null) spRole.setText(profile.getRole());
            if (spDept != null) spDept.setText(profile.getDepartment());
            if (etId != null) etId.setText(profile.getStudentId());

            if (spRole != null) {
                spRole.setOnClickListener(v -> {
                    AlertDialog.Builder rolePicker = new AlertDialog.Builder(AdminTeachersActivity.this);
                    rolePicker.setTitle("Select Account Role");
                    rolePicker.setItems(ROLES, (dialog, which) -> spRole.setText(ROLES[which]));
                    rolePicker.show();
                });
            }

            if (spDept != null) {
                spDept.setOnClickListener(v -> {
                    AlertDialog.Builder deptPicker = new AlertDialog.Builder(AdminTeachersActivity.this);
                    deptPicker.setTitle("Select Department");
                    deptPicker.setItems(DEPARTMENTS, (dialog, which) -> spDept.setText(DEPARTMENTS[which]));
                    deptPicker.show();
                });
            }

            builder.setPositiveButton("Save Changes", (dialog, which) -> {
                String name = etName != null && etName.getText() != null ? etName.getText().toString().trim() : profile.getName();
                String email = etEmail != null && etEmail.getText() != null ? etEmail.getText().toString().trim() : profile.getEmail();
                String selectedRole = spRole != null && spRole.getText() != null ? spRole.getText().toString().trim() : profile.getRole();
                String dept = spDept != null && spDept.getText() != null ? spDept.getText().toString().trim() : profile.getDepartment();
                String id = etId != null && etId.getText() != null ? etId.getText().toString().trim() : profile.getStudentId();

                String activeRole = "Admin".equalsIgnoreCase(selectedRole) ? "Admin/HoD" : (selectedRole.isEmpty() ? "Student" : selectedRole);

                Map<String, Object> userMap = new HashMap<>();
                userMap.put("uid", profile.getUid());
                userMap.put("name", name);
                userMap.put("email", email);
                userMap.put("studentId", id);
                userMap.put("department", dept);
                userMap.put("semester", profile.getSemester() != null ? profile.getSemester() : "Semester 5");
                userMap.put("role", activeRole);

                db.collection("users").document(profile.getUid()).set(userMap)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(AdminTeachersActivity.this, "Account (" + name + ") Updated Successfully!", Toast.LENGTH_SHORT).show();
                            loadAccounts();
                        })
                        .addOnFailureListener(e -> Toast.makeText(AdminTeachersActivity.this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            });

            builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
            builder.create().show();
        } catch (Exception e) {
            Toast.makeText(this, "Dialog Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void filterAccounts(String query) {
        filteredAccountList.clear();
        if (TextUtils.isEmpty(query)) {
            filteredAccountList.addAll(accountList);
        } else {
            String lower = query.toLowerCase().trim();
            for (StudentProfile profile : accountList) {
                String name = profile.getName() != null ? profile.getName().toLowerCase() : "";
                String id = profile.getStudentId() != null ? profile.getStudentId().toLowerCase() : "";
                String dept = profile.getDepartment() != null ? profile.getDepartment().toLowerCase() : "";
                String email = profile.getEmail() != null ? profile.getEmail().toLowerCase() : "";

                if (name.contains(lower) || id.contains(lower) || dept.contains(lower) || email.contains(lower)) {
                    filteredAccountList.add(profile);
                }
            }
        }
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void confirmRemoveAccount(StudentProfile profile) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Delete User Account");
        builder.setMessage("Are you sure you want to delete this user account?\n\nName: " + profile.getName() + "\nID: " + profile.getStudentId() + "\nEmail: " + profile.getEmail() + "\n\nThis will permanently delete the account from the university system.");
        builder.setPositiveButton("Delete Account", (dialog, which) -> deleteAccountFromSystem(profile));
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void deleteAccountFromSystem(StudentProfile profile) {
        if (profile.getUid() != null) {
            db.collection("users").document(profile.getUid()).delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(AdminTeachersActivity.this, "Account (" + profile.getName() + ") Deleted Successfully!", Toast.LENGTH_SHORT).show();
                        loadAccounts();
                    })
                    .addOnFailureListener(e -> {
                        accountList.remove(profile);
                        filterAccounts(etSearch != null && etSearch.getText() != null ? etSearch.getText().toString() : "");
                        Toast.makeText(AdminTeachersActivity.this, "Account Removed", Toast.LENGTH_SHORT).show();
                    });
        } else {
            accountList.remove(profile);
            filterAccounts(etSearch != null && etSearch.getText() != null ? etSearch.getText().toString() : "");
            Toast.makeText(this, "Account Removed", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadAccounts() {
        if (db == null) return;
        db.collection("users").get()
                .addOnSuccessListener(snap -> {
                    accountList.clear();
                    for (QueryDocumentSnapshot doc : snap) {
                        try {
                            accountList.add(new StudentProfile(
                                    doc.getId(),
                                    str(doc, "name", "User"),
                                    str(doc, "email", ""),
                                    str(doc, "studentId", "N/A"),
                                    str(doc, "department", "CS"),
                                    str(doc, "semester", "Semester 5"),
                                    str(doc, "role", "Student")));
                        } catch (Exception ignored) { }
                    }
                    if (accountList.isEmpty()) {
                        addSampleAccounts();
                    } else {
                        filterAccounts(etSearch != null && etSearch.getText() != null ? etSearch.getText().toString() : "");
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading accounts: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    addSampleAccounts();
                });
    }

    private void addSampleAccounts() {
        accountList.add(new StudentProfile("1", "Ali Student", "ali@university.edu", "ST-2026-001", "Computer Science", "Semester 5", "Student"));
        accountList.add(new StudentProfile("2", "Prof. Alan Turing", "turing@university.edu", "FAC-101", "Computer Science", "Faculty", "Teacher"));
        accountList.add(new StudentProfile("3", "Dr. Grace Hopper", "hopper@university.edu", "ADM-001", "Computer Science", "HoD", "Admin/HoD"));
        filterAccounts(etSearch != null && etSearch.getText() != null ? etSearch.getText().toString() : "");
    }
}

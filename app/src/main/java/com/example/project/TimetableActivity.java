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

public class TimetableActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private TimetableAdapter adapter;
    private List<TimetableEntry> timetableList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timetable);

        recyclerView = findViewById(R.id.recyclerViewTimetable);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        timetableList = new ArrayList<>();
        adapter = new TimetableAdapter(timetableList);
        recyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        loadTimetable();
    }

    private void loadTimetable() {
        db.collection("timetable").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    timetableList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        TimetableEntry entry = doc.toObject(TimetableEntry.class);
                        timetableList.add(entry);
                    }
                    if (timetableList.isEmpty()) {
                        addSampleTimetable();
                    } else {
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading timetable", Toast.LENGTH_SHORT).show();
                    addSampleTimetable();
                });
    }

    private void addSampleTimetable() {
        timetableList.add(new TimetableEntry("1", "Monday", "Period 1", "09:15--10:05", "BSCS V-A", "Op. Sys (Operating Systems)", "AC Block-II R# 4", "UZH"));
        timetableList.add(new TimetableEntry("2", "Monday", "Period 2", "10:05--10:55", "BSCS V-A", "HCI (Human Computer Interaction)", "AC Block-II R# 2", "ZIK"));
        timetableList.add(new TimetableEntry("3", "Monday", "Period 3", "10:55--11:45", "BSCS V-A", "Web Tech (Web Technologies)", "AC Block-II CL# 4", "SHG"));
        timetableList.add(new TimetableEntry("4", "Monday", "Period 4", "11:45--12:35", "BSCS V-A", "E-Comm (E-Commerce)", "AC Block-II R# 2", "UAF"));
        timetableList.add(new TimetableEntry("5", "Monday", "Period 5", "12:45--13:35", "BSCS V-A", "Op. Sys (Operating Systems) Lab", "AC Block-II CL# 5", "MCD"));
        
        timetableList.add(new TimetableEntry("6", "Tuesday", "Period 1", "09:15--10:05", "BSCS V-A", "Web Tech (Web Technologies)", "AC Block-II CL# 4", "SHG"));
        timetableList.add(new TimetableEntry("7", "Tuesday", "Period 2", "10:05--10:55", "BSCS V-A", "HCI (Human Computer Interaction)", "AC Block-II CL# 1", "AYM"));
        timetableList.add(new TimetableEntry("8", "Tuesday", "Period 3", "10:55--11:45", "BSCS V-A", "Mobile App Dvp (Mobile App Development)", "AC Block-II CL# 4", "UZH"));
        timetableList.add(new TimetableEntry("9", "Tuesday", "Period 4", "11:45--12:35", "BSCS V-A", "Intro to Mkt (Introduction to Marketing)", "AC Block-II R# 2", "MFD"));
        timetableList.add(new TimetableEntry("10", "Tuesday", "Period 5", "12:45--13:35", "BSCS V-A", "Mobile App Dvp (Mobile App Development) Lab", "AC Block-II CL# 4", "UZH"));

        timetableList.add(new TimetableEntry("11", "Wednesday", "Period 1", "09:15--10:05", "BSCS V-A", "HCI (Human Computer Interaction)", "AC Block-II R# 2", "AYM"));
        timetableList.add(new TimetableEntry("12", "Wednesday", "Period 2", "10:05--10:55", "BSCS V-A", "Intro to Mkt (Introduction to Marketing)", "AC Block-II R# 2", "MFD"));
        timetableList.add(new TimetableEntry("13", "Wednesday", "Period 3", "10:55--11:45", "BSCS V-A", "Mob App Dvp (Mobile App Dev)", "AC Block-II R# 1", "UZH"));
        timetableList.add(new TimetableEntry("14", "Wednesday", "Period 4", "11:45--12:35", "BSCS V-A", "Op. Sys (Operating Systems)", "AC Block-II R# 2", "MCD"));

        timetableList.add(new TimetableEntry("15", "Thursday", "Period 1", "09:15--10:05", "BSCS V-A", "Comp. Arch (Computer Architecture)", "AC Block-II CL# 1", "MNB"));
        timetableList.add(new TimetableEntry("16", "Thursday", "Period 2", "10:05--10:55", "BSCS V-A", "Comp. Arch (Computer Architecture)", "AC Block-II CL# 1", "MNB"));

        timetableList.add(new TimetableEntry("17", "Friday", "Period 1", "09:15--10:05", "BSCS V-A", "Mob App Dvp (Mobile App Dev)", "AC Block-II R# 4", "UZH"));
        timetableList.add(new TimetableEntry("18", "Friday", "Period 2", "10:05--10:55", "BSCS V-A", "Mob App Dvp (Mobile App Dev)", "AC Block-II CL# 4", "UZH"));

        adapter.notifyDataSetChanged();
    }
}

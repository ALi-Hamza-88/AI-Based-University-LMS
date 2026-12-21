package com.example.project;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class IntentClassifier {

    public static class IntentResult {
        private String intent;
        private boolean isAuthorized;
        private String explanation;

        public IntentResult(String intent, boolean isAuthorized, String explanation) {
            this.intent = intent;
            this.isAuthorized = isAuthorized;
            this.explanation = explanation;
        }

        public String getIntent() { return intent; }
        public boolean isAuthorized() { return isAuthorized; }
        public String getExplanation() { return explanation; }
    }

    private static List<String> intentLabels = new ArrayList<>();
    private static Map<String, Integer> roleMapping = new HashMap<>();
    private static List<DatasetEntry> datasetEntries = new ArrayList<>();
    private static boolean isInitialized = false;

    private static class DatasetEntry {
        String role;
        String question;
        String intent;

        DatasetEntry(String role, String question, String intent) {
            this.role = role;
            this.question = question;
            this.intent = intent;
        }
    }

    public static synchronized void init(Context context) {
        if (isInitialized) return;
        try {
            InputStream isLabels = context.getAssets().open("intent_labels.json");
            BufferedReader rLabels = new BufferedReader(new InputStreamReader(isLabels));
            StringBuilder sbLabels = new StringBuilder();
            String line;
            while ((line = rLabels.readLine()) != null) {
                sbLabels.append(line);
            }
            rLabels.close();
            Type listType = new TypeToken<ArrayList<String>>(){}.getType();
            intentLabels = new Gson().fromJson(sbLabels.toString(), listType);

            InputStream isRoles = context.getAssets().open("role_mapping.json");
            BufferedReader rRoles = new BufferedReader(new InputStreamReader(isRoles));
            StringBuilder sbRoles = new StringBuilder();
            while ((line = rRoles.readLine()) != null) {
                sbRoles.append(line);
            }
            rRoles.close();
            Type mapType = new TypeToken<HashMap<String, Integer>>(){}.getType();
            roleMapping = new Gson().fromJson(sbRoles.toString(), mapType);

            InputStream isCsv = context.getAssets().open("lms_dataset.csv");
            BufferedReader rCsv = new BufferedReader(new InputStreamReader(isCsv));
            line = rCsv.readLine(); // skip header
            while ((line = rCsv.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 3) {
                    datasetEntries.add(new DatasetEntry(parts[0].trim(), parts[1].trim(), parts[2].trim()));
                }
            }
            rCsv.close();

            isInitialized = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static IntentResult classify(Context context, String query, String currentRole) {
        if (!isInitialized) {
            init(context);
        }

        String normalizedQuery = query.toLowerCase().replaceAll("[^a-zA-Z0-9\\s]", "").trim();
        String bestIntent = "UNIVERSITY_FAQ";
        int bestScore = -1;

        String[] queryWords = normalizedQuery.split("\\s+");
        Set<String> queryWordSet = new HashSet<>();
        for (String w : queryWords) {
            if (w.length() > 2) queryWordSet.add(w);
        }

        // 1. Dataset Match Scoring
        for (DatasetEntry entry : datasetEntries) {
            String entryClean = entry.question.toLowerCase().replaceAll("[^a-zA-Z0-9\\s]", "").trim();
            String[] entryWords = entryClean.split("\\s+");
            int score = 0;
            for (String ew : entryWords) {
                if (queryWordSet.contains(ew)) {
                    score += 3;
                }
            }
            if (entryClean.contains(normalizedQuery) || normalizedQuery.contains(entryClean)) {
                score += 8;
            }
            if (score > bestScore) {
                bestScore = score;
                bestIntent = entry.intent;
            }
        }

        // 2. Keyword & Synonym Intent Mapping Rules
        if (bestScore < 4) {
            if (containsAny(normalizedQuery, "attendance", "attend", "absent", "present", "missed", "percentage")) {
                bestIntent = "CHECK_ATTENDANCE";
            } else if (containsAny(normalizedQuery, "assignment", "assignments", "homework", "task", "due", "deadline", "submit")) {
                bestIntent = "VIEW_ASSIGNMENTS";
            } else if (containsAny(normalizedQuery, "exam", "exams", "test", "tests", "midterm", "final", "hall", "room")) {
                bestIntent = "VIEW_EXAMS";
            } else if (containsAny(normalizedQuery, "course", "courses", "subject", "subjects", "enrolled", "catalog")) {
                bestIntent = "VIEW_COURSES";
            } else if (containsAny(normalizedQuery, "result", "results", "grade", "grades", "mark", "marks", "gpa", "score")) {
                bestIntent = "VIEW_RESULTS";
            } else if (containsAny(normalizedQuery, "timetable", "schedule", "period", "class time", "timing")) {
                bestIntent = "VIEW_MY_CLASSES";
            } else if (containsAny(normalizedQuery, "teacher", "teachers", "faculty", "instructor", "prof")) {
                bestIntent = "MANAGE_TEACHERS";
            } else if (containsAny(normalizedQuery, "student", "students", "enrollment", "register")) {
                bestIntent = "MANAGE_STUDENTS";
            } else if (containsAny(normalizedQuery, "user", "users", "account", "accounts")) {
                bestIntent = "MANAGE_USERS";
            } else if (containsAny(normalizedQuery, "rule", "rules", "policy", "policies", "fee", "fees", "help")) {
                bestIntent = "UNIVERSITY_FAQ";
            }
        }

        // 3. Role Authorization Enforcement
        String normalizedRole = currentRole != null ? currentRole.toUpperCase() : "STUDENT";
        if (normalizedRole.contains("ADMIN") || normalizedRole.contains("HOD")) {
            normalizedRole = "ADMIN";
        } else if (normalizedRole.contains("TEACHER") || normalizedRole.contains("FACULTY")) {
            normalizedRole = "TEACHER";
        } else {
            normalizedRole = "STUDENT";
        }

        boolean isAuth = true;
        String explanation = "Role " + normalizedRole + " is authorized for intent " + bestIntent;

        if (bestIntent.startsWith("MANAGE_") && "STUDENT".equals(normalizedRole)) {
            isAuth = false;
            explanation = "Access Denied: Students are not authorized to perform administrative actions (" + bestIntent + ").";
        } else if (bestIntent.equals("CREATE_ASSIGNMENT") && "STUDENT".equals(normalizedRole)) {
            isAuth = false;
            explanation = "Access Denied: Only Teachers and Administrators can create assignments.";
        }

        return new IntentResult(bestIntent, isAuth, explanation);
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }
}

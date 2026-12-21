package com.example.project;

import android.content.Context;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Decides what kind of question this is and whether the user's role may ask it.
 * Wraps IntentClassifier and adds intents it does not have:
 * GENERAL_ACADEMIC, TEACHING_CONTENT, SMALL_TALK.
 */
public final class ChatRouter {

    public static final String GENERAL_ACADEMIC = "GENERAL_ACADEMIC";
    public static final String TEACHING_CONTENT = "TEACHING_CONTENT";
    public static final String SMALL_TALK = "SMALL_TALK";

    public static final String STUDENT = "STUDENT";
    public static final String TEACHER = "TEACHER";
    public static final String ADMIN = "ADMIN";

    private ChatRouter() {}

    // ---------- role ----------

    public static String normalizeRole(String role) {
        String r = role == null ? "" : role.toUpperCase(Locale.ROOT);
        if (r.contains("ADMIN") || r.contains("HOD")) return ADMIN;
        if (r.contains("TEACHER") || r.contains("FACULTY")) return TEACHER;
        return STUDENT;
    }

    // ---------- patterns ----------

    private static final Pattern SMALL_TALK_P = Pattern.compile(
            "^(hi|hello|hey|salam|assalam[a-z ]*|good (morning|afternoon|evening)|thanks|thank you|thx|ok|okay|"
                    + "bye|goodbye|who are you|what can you do|help)\\W*$");

    private static final Pattern TEACHING_P = Pattern.compile(
            "^(please\\s+)?(can you\\s+)?(generate|create|write|make|draft|give me|prepare|design|suggest)\\b.*"
                    + "\\b(mcqs?|quiz(zes)?|questions?|assignments?|lab|rubric|lesson|exam paper|test paper|ideas?|worksheet)\\b.*");

    private static final Pattern EXPLAIN_P = Pattern.compile(
            "^(please\\s+)?(can you\\s+)?(explain|define|describe|what is|what are|what's|whats|how does|how do|"
                    + "why does|why is|difference between|compare|teach me|give (me )?an example|solve|"
                    + "tell me about|meaning of)\\b.*");

    /** Words that mean the question is about the user's own records / the university system. */
    private static final Pattern RECORDS_P = Pattern.compile(
            "\\b(my|mine|attendance|deadline|deadlines|due|timetable|schedule|enrolled|enrollment|registered|"
                    + "policy|policies|fee|fees|how many|marks|grades|gpa|results?|submissions?|"
                    + "exam date|exam schedule|next exam|next class|my class(es)?)\\b");

    private static final Pattern DOMAIN_WORD_P = Pattern.compile(
            "\\b(attendance|assignments?|exams?|courses?|class(es)?|timetable|schedule|students?|teachers?|"
                    + "polic(y|ies)|fees?|users?|accounts?|results?|grades?|marks?|faculty)\\b");

    /** General university rules / policy questions (not about the user's own records). */
    private static final Pattern POLICY_P = Pattern.compile(
            "\\b(polic(y|ies)|rules?|regulations?|fees?|campus timings?|admission|grading system|minimum attendance)\\b");

    private static final Pattern FOLLOW_UP_P = Pattern.compile(
            "^(and|what about|how about|also|then|ok|okay|what else|more|anything else)\\b.*|"
                    + ".*\\b(that|those|it|them|next|previous|first|second|third|last|other|another)\\b.*");

    // ---------- routing ----------

    /**
     * @param lastDataIntent intent of the previous data question in this conversation (or null);
     *                       used so short follow-ups like "and the next one?" keep their topic.
     */
    public static String route(Context ctx, String message, String role, String lastDataIntent) {
        String q = message.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
        int words = q.isEmpty() ? 0 : q.split(" ").length;

        if (SMALL_TALK_P.matcher(q).matches()) return SMALL_TALK;

        boolean records = RECORDS_P.matcher(q).find();

        if (!records && TEACHING_P.matcher(q).matches()) return TEACHING_CONTENT;
        if (!records && EXPLAIN_P.matcher(q).matches()) return GENERAL_ACADEMIC;

        if (lastDataIntent != null && words <= 8
                && FOLLOW_UP_P.matcher(q).matches()
                && !DOMAIN_WORD_P.matcher(q).find()) {
            return lastDataIntent;
        }

        if (POLICY_P.matcher(q).find() && !q.matches(".*\\b(my|mine)\\b.*")) return "UNIVERSITY_FAQ";

        String intent = IntentClassifier.classify(ctx, message, role).getIntent();

        // Safety net: the classifier falls back to FAQ/HELP when its word-matching is weak.
        // A clear topic keyword should win over that weak fallback.
        if (intent.equals("UNIVERSITY_FAQ") || intent.equals("SYSTEM_HELP")) {
            if (TOPIC_ASSIGNMENT_P.matcher(q).find()) return "VIEW_ASSIGNMENTS";
            if (TOPIC_EXAM_P.matcher(q).find()) return "VIEW_EXAMS";
            if (TOPIC_ATTENDANCE_P.matcher(q).find()) return "CHECK_ATTENDANCE";
            if (TOPIC_CLASS_P.matcher(q).find()) return "VIEW_MY_CLASSES";
        }
        return intent;
    }

    private static final Pattern TOPIC_ASSIGNMENT_P = Pattern.compile("\\b(assignments?|homework|deadlines?|due date)\\b");
    private static final Pattern TOPIC_EXAM_P = Pattern.compile("\\b(exams?|midterms?|finals?|quiz date)\\b");
    private static final Pattern TOPIC_ATTENDANCE_P = Pattern.compile("\\b(attendance|absent|present)\\b");
    private static final Pattern TOPIC_CLASS_P = Pattern.compile("\\b(timetable|class schedule|my classes|next class)\\b");

    // ---------- classification helpers ----------

    private static final Set<String> NO_DATA = new HashSet<>(Arrays.asList(
            GENERAL_ACADEMIC, TEACHING_CONTENT, SMALL_TALK));

    /** True when the answer needs records from Firestore. */
    public static boolean isDataIntent(String intent) {
        return !NO_DATA.contains(intent);
    }

    // ---------- authorization ----------

    private static final Set<String> ADMIN_ONLY = new HashSet<>(Arrays.asList(
            "MANAGE_USERS", "MANAGE_TEACHERS", "VIEW_ANALYTICS"));

    private static final Set<String> STAFF_ONLY = new HashSet<>(Arrays.asList(
            "CREATE_ASSIGNMENT", "MANAGE_ATTENDANCE", "MANAGE_STUDENTS", "MANAGE_COURSES",
            "VIEW_MY_STUDENTS", "VIEW_CLASS_RESULTS", "VIEW_SUBMISSIONS"));

    public static boolean isAllowed(String role, String intent) {
        if (ADMIN.equals(role)) return true;
        if (ADMIN_ONLY.contains(intent)) return false;
        if (STAFF_ONLY.contains(intent)) return TEACHER.equals(role);
        return true;
    }

    public static String denialMessage(String role) {
        if (TEACHER.equals(role)) {
            return "That information is only available to university administrators. "
                    + "I can still help with your classes, attendance, assignments, quizzes or any academic topic.";
        }
        return "That's only available to teachers or administrators, so I can't help with it from a student account. "
                + "I can help with your courses, attendance, exams, assignments, or explain any topic you're studying.";
    }
}

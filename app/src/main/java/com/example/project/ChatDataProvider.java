package com.example.project;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fetches ONLY the records needed for one question, scoped to the signed-in user's role.
 * The result is plain text that goes into the AI's system prompt.
 *
 * NOTE: this is client-side filtering. Real protection must also be enforced by
 * Firestore security rules / a backend (see the notes next to each query).
 */
public final class ChatDataProvider {

    private static final String[] DEPARTMENTS = {"CS", "CE", "BBA", "SE"};
    private static final int MAX_CONTEXT_CHARS = 7000;

    private ChatDataProvider() {}

    // ------------------------------------------------------------------ user

    public static class UserInfo {
        public String uid = "";
        public String name = "User";
        public String email = "";
        public String studentId = "";
        public String department = "";
        public String role = ChatRouter.STUDENT; // normalized: STUDENT / TEACHER / ADMIN
    }

    public interface UserCallback { void onReady(UserInfo user); }
    public interface RecordsCallback { void onReady(String records); }

    public static void loadUser(UserCallback cb) {
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        UserInfo u = new UserInfo();
        if (fu == null) {
            cb.onReady(u);
            return;
        }
        u.uid = fu.getUid();
        u.email = fu.getEmail() == null ? "" : fu.getEmail();

        FirebaseFirestore.getInstance().collection("users").document(u.uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        u.name = nz(str(doc, "name"), "User");
                        u.email = nz(str(doc, "email"), u.email);
                        u.studentId = str(doc, "studentId");
                        u.department = str(doc, "department");
                        u.role = ChatRouter.normalizeRole(str(doc, "role"));
                    }
                    cb.onReady(u);
                })
                .addOnFailureListener(e -> cb.onReady(u));
    }

    // ----------------------------------------------------------- collector

    /** Waits for several async queries, then joins their text in the order they were reserved. */
    private static class Collector {
        private final List<String> parts = new ArrayList<>();
        private final RecordsCallback cb;
        private int pending = 0;
        private boolean started = false;
        private boolean delivered = false;

        Collector(RecordsCallback cb) { this.cb = cb; }

        int reserve() {
            parts.add("");
            pending++;
            return parts.size() - 1;
        }

        void complete(int slot, String text) {
            parts.set(slot, text == null ? "" : text);
            pending--;
            maybeDeliver();
        }

        void start() {
            started = true;
            maybeDeliver();
        }

        private void maybeDeliver() {
            if (!started || pending > 0 || delivered) return;
            delivered = true;
            StringBuilder sb = new StringBuilder();
            for (String p : parts) {
                if (!p.isEmpty()) sb.append(p).append("\n");
            }
            String out = sb.toString().trim();
            if (out.length() > MAX_CONTEXT_CHARS) out = out.substring(0, MAX_CONTEXT_CHARS) + "\n...(truncated)";
            cb.onReady(out);
        }
    }

    // ---------------------------------------------------------------- fetch

    public static void fetch(UserInfo u, String intent, RecordsCallback cb) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Collector c = new Collector(cb);
        boolean student = ChatRouter.STUDENT.equals(u.role);
        boolean teacher = ChatRouter.TEACHER.equals(u.role);
        boolean admin = ChatRouter.ADMIN.equals(u.role);

        switch (intent) {
            case "CHECK_ATTENDANCE":
            case "MANAGE_ATTENDANCE":
                attendance(db, u, c);
                break;

            case "VIEW_ASSIGNMENTS":
            case "CREATE_ASSIGNMENT":
            case "VIEW_SUBMISSIONS":
                assignments(db, c);
                break;

            case "VIEW_EXAMS":
                exams(db, c);
                break;

            case "VIEW_COURSES":
            case "MANAGE_COURSES":
                if (student) enrolledCourses(db, u, c);
                if (teacher) taughtCourses(db, u, c);
                catalog(db, c);
                break;

            case "VIEW_MY_CLASSES":
                timetable(db, u, c);
                break;

            case "VIEW_MY_STUDENTS":
            case "MANAGE_STUDENTS":
                if (teacher) teacherEnrollment(db, u, c);
                if (admin) adminStats(db, c);
                break;

            case "MANAGE_TEACHERS":
            case "MANAGE_USERS":
            case "VIEW_ANALYTICS":
                if (admin) {
                    adminStats(db, c);
                    catalog(db, c);
                }
                break;

            case "UNIVERSITY_FAQ":
            case "SYSTEM_HELP":
                faqs(db, c);
                break;

            case "VIEW_RESULTS":
            case "VIEW_CLASS_RESULTS": {
                int slot = c.reserve();
                c.complete(slot, "Results/grades: this app does not store results data, so none are available.");
                break;
            }

            default:
                break; // no records needed
        }
        c.start();
    }

    // ------------------------------------------------------------ sections

    /** Student's own enrolments live in users/{uid}/enrolled_courses (see CourseAdapter). */
    private static void enrolledCourses(FirebaseFirestore db, UserInfo u, Collector c) {
        int slot = c.reserve();
        db.collection("users").document(u.uid).collection("enrolled_courses").get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder("YOUR ENROLLED COURSES:\n");
                    if (snap.isEmpty()) sb.append("- (not enrolled in any course yet)\n");
                    for (QueryDocumentSnapshot d : snap) {
                        sb.append("- ").append(str(d, "code")).append(": ").append(str(d, "name"));
                        String ins = str(d, "instructor");
                        if (!ins.isEmpty()) sb.append(" (").append(ins).append(")");
                        sb.append("\n");
                    }
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, "YOUR ENROLLED COURSES: could not be loaded."));
    }

    private static void catalog(FirebaseFirestore db, Collector c) {
        int slot = c.reserve();
        db.collection("courses").limit(100).get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder("COURSE CATALOG (" + snap.size() + " courses):\n");
                    for (QueryDocumentSnapshot d : snap) {
                        sb.append("- ").append(str(d, "code")).append(": ").append(str(d, "name"));
                        String ins = str(d, "instructor");
                        if (!ins.isEmpty()) sb.append(" (").append(ins).append(")");
                        String sch = str(d, "schedule");
                        if (!sch.isEmpty()) sb.append(", ").append(sch);
                        sb.append("\n");
                    }
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, "COURSE CATALOG: could not be loaded."));
    }

    private static void taughtCourses(FirebaseFirestore db, UserInfo u, Collector c) {
        int slot = c.reserve();
        db.collection("courses").limit(100).get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder("COURSES TAUGHT BY YOU:\n");
                    int n = 0;
                    for (QueryDocumentSnapshot d : snap) {
                        if (sameName(str(d, "instructor"), u.name)) {
                            sb.append("- ").append(str(d, "code")).append(": ").append(str(d, "name")).append("\n");
                            n++;
                        }
                    }
                    if (n == 0) sb.append("- (no course lists you as instructor)\n");
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, ""));
    }

    /**
     * Attendance. Records that carry a studentId are personal; records without one are
     * class-level figures (this is how the teacher screen currently saves them).
     * A student never receives another student's personal record.
     */
    private static void attendance(FirebaseFirestore db, UserInfo u, Collector c) {
        int slot = c.reserve();
        boolean student = ChatRouter.STUDENT.equals(u.role);
        db.collection("attendance").limit(300).get()
                .addOnSuccessListener(snap -> {
                    List<String> mine = new ArrayList<>();
                    List<String> classLevel = new ArrayList<>();
                    int otherStudentsRecords = 0;

                    for (QueryDocumentSnapshot d : snap) {
                        AttendanceRecord r;
                        try {
                            r = d.toObject(AttendanceRecord.class);
                        } catch (Exception ex) {
                            continue;
                        }
                        String line = "- " + r.getCourseName() + ": " + r.getClassesAttended() + "/"
                                + r.getTotalClasses() + " classes (" + r.getPercentage() + "%)";
                        String sid = r.getStudentId() == null ? "" : r.getStudentId().trim();
                        if (sid.isEmpty()) {
                            classLevel.add(line);
                        } else if (!u.studentId.isEmpty() && sid.equalsIgnoreCase(u.studentId)) {
                            mine.add(line);
                        } else {
                            otherStudentsRecords++;
                        }
                    }

                    StringBuilder sb = new StringBuilder();
                    if (student) {
                        if (!mine.isEmpty()) {
                            sb.append("YOUR ATTENDANCE:\n");
                            for (String l : mine) sb.append(l).append("\n");
                        } else if (!classLevel.isEmpty()) {
                            sb.append("ATTENDANCE (course-level figures; not linked to a specific student ID, so they may not be personal):\n");
                            for (String l : classLevel) sb.append(l).append("\n");
                        } else {
                            sb.append("YOUR ATTENDANCE: no records found for you.\n");
                        }
                    } else {
                        sb.append("ATTENDANCE (course-level records):\n");
                        if (classLevel.isEmpty()) sb.append("- (none)\n");
                        for (String l : classLevel) sb.append(l).append("\n");
                        if (otherStudentsRecords + mine.size() > 0) {
                            sb.append("(plus ").append(otherStudentsRecords + mine.size())
                                    .append(" per-student records, not listed here)\n");
                        }
                    }
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, "ATTENDANCE: could not be loaded."));
    }

    private static void assignments(FirebaseFirestore db, Collector c) {
        int slot = c.reserve();
        db.collection("assignments").limit(50).get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder("ASSIGNMENTS:\n");
                    if (snap.isEmpty()) sb.append("- (none)\n");
                    for (QueryDocumentSnapshot d : snap) {
                        sb.append("- ").append(str(d, "title"))
                                .append(" | course: ").append(nz(str(d, "courseId"), "n/a"))
                                .append(" | due: ").append(str(d, "deadline"))
                                .append(" | status: ").append(str(d, "status")).append("\n");
                    }
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, "ASSIGNMENTS: could not be loaded."));
    }

    private static void exams(FirebaseFirestore db, Collector c) {
        int slot = c.reserve();
        db.collection("exams").limit(50).get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder("EXAM SCHEDULE:\n");
                    if (snap.isEmpty()) sb.append("- (no exams scheduled)\n");
                    for (QueryDocumentSnapshot d : snap) {
                        sb.append("- ").append(str(d, "examTitle"))
                                .append(" | course: ").append(str(d, "courseName"))
                                .append(" | date: ").append(str(d, "date"))
                                .append(" | time: ").append(str(d, "time"))
                                .append(" | location: ").append(str(d, "location")).append("\n");
                    }
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, "EXAM SCHEDULE: could not be loaded."));
    }

    private static void timetable(FirebaseFirestore db, UserInfo u, Collector c) {
        int slot = c.reserve();
        boolean teacher = ChatRouter.TEACHER.equals(u.role);
        db.collection("timetable").limit(80).get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder(teacher ? "YOUR TEACHING TIMETABLE:\n" : "TIMETABLE:\n");
                    int n = 0;
                    for (QueryDocumentSnapshot d : snap) {
                        if (teacher && !sameName(str(d, "instructor"), u.name)) continue;
                        sb.append("- ").append(str(d, "day")).append(" ").append(str(d, "time"))
                                .append(": ").append(str(d, "courseName"))
                                .append(" | section ").append(str(d, "section"))
                                .append(" | room ").append(str(d, "room"));
                        if (!teacher) sb.append(" | ").append(str(d, "instructor"));
                        sb.append("\n");
                        n++;
                    }
                    if (n == 0) sb.append("- (no entries found)\n");
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, "TIMETABLE: could not be loaded."));
    }

    private static void faqs(FirebaseFirestore db, Collector c) {
        int slot = c.reserve();
        db.collection("faqs").limit(40).get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder("UNIVERSITY FAQ / POLICIES:\n");
                    if (snap.isEmpty()) sb.append("- (no FAQ entries have been added yet)\n");
                    for (QueryDocumentSnapshot d : snap) {
                        sb.append("Q: ").append(str(d, "question")).append("\nA: ").append(str(d, "answer")).append("\n");
                    }
                    c.complete(slot, sb.toString());
                })
                .addOnFailureListener(e -> c.complete(slot, "UNIVERSITY FAQ: could not be loaded."));
    }

    /**
     * Teacher: number of enrolled students for each course they teach.
     * Uses a collection-group query on "enrolled_courses". Firestore may ask you to enable a
     * single-field collection-group index (the error log contains a link). If it fails we say so.
     */
    private static void teacherEnrollment(FirebaseFirestore db, UserInfo u, Collector c) {
        int slot = c.reserve();
        db.collection("courses").limit(100).get()
                .addOnSuccessListener(snap -> {
                    List<String> codes = new ArrayList<>();
                    List<String> names = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        if (sameName(str(d, "instructor"), u.name)) {
                            codes.add(str(d, "code"));
                            names.add(str(d, "name"));
                        }
                    }
                    if (codes.isEmpty()) {
                        c.complete(slot, "STUDENTS IN YOUR COURSES: no course lists you as instructor.\n");
                        return;
                    }
                    String[] results = new String[codes.size()];
                    int[] left = {codes.size()};
                    for (int i = 0; i < codes.size(); i++) {
                        final int idx = i;
                        db.collectionGroup("enrolled_courses").whereEqualTo("code", codes.get(i))
                                .count().get(AggregateSource.SERVER)
                                .addOnSuccessListener(r -> {
                                    results[idx] = "- " + codes.get(idx) + " " + names.get(idx) + ": " + r.getCount() + " students enrolled";
                                    finishEnrollment(results, left, c, slot);
                                })
                                .addOnFailureListener(e -> {
                                    results[idx] = "- " + codes.get(idx) + " " + names.get(idx) + ": enrollment count unavailable";
                                    finishEnrollment(results, left, c, slot);
                                });
                    }
                })
                .addOnFailureListener(e -> c.complete(slot, "STUDENTS IN YOUR COURSES: could not be loaded."));
    }

    private static void finishEnrollment(String[] results, int[] left, Collector c, int slot) {
        if (--left[0] > 0) return;
        StringBuilder sb = new StringBuilder("STUDENTS IN YOUR COURSES:\n");
        for (String r : results) sb.append(r).append("\n");
        c.complete(slot, sb.toString());
    }

    /** Admin only: aggregate counts (no personal records). */
    private static void adminStats(FirebaseFirestore db, Collector c) {
        int slot = c.reserve();
        Map<String, Query> q = new LinkedHashMap<>();
        q.put("Total registered users", db.collection("users"));
        q.put("Students", db.collection("users").whereEqualTo("role", "Student"));
        q.put("Teachers", db.collection("users").whereEqualTo("role", "Teacher"));
        q.put("Admins/HoD", db.collection("users").whereEqualTo("role", "Admin/HoD"));
        for (String dept : DEPARTMENTS) {
            q.put("Teachers in " + dept, db.collection("users").whereEqualTo("role", "Teacher").whereEqualTo("department", dept));
            q.put("Students in " + dept, db.collection("users").whereEqualTo("role", "Student").whereEqualTo("department", dept));
        }
        q.put("Courses", db.collection("courses"));

        String[] labels = q.keySet().toArray(new String[0]);
        String[] values = new String[labels.length];
        int[] left = {labels.length};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            q.get(labels[i]).count().get(AggregateSource.SERVER)
                    .addOnSuccessListener(r -> {
                        values[idx] = String.valueOf(r.getCount());
                        finishStats(labels, values, left, c, slot);
                    })
                    .addOnFailureListener(e -> {
                        values[idx] = "unavailable";
                        finishStats(labels, values, left, c, slot);
                    });
        }
    }

    private static void finishStats(String[] labels, String[] values, int[] left, Collector c, int slot) {
        if (--left[0] > 0) return;
        StringBuilder sb = new StringBuilder("UNIVERSITY STATISTICS (live counts):\n");
        for (int i = 0; i < labels.length; i++) sb.append("- ").append(labels[i]).append(": ").append(values[i]).append("\n");
        c.complete(slot, sb.toString());
    }

    // ------------------------------------------------------------- helpers

    /** Safe string read: never throws even if the field has another type. */
    private static String str(DocumentSnapshot d, String field) {
        Object o = d.get(field);
        return o == null ? "" : String.valueOf(o);
    }

    private static String nz(String s, String def) {
        return (s == null || s.trim().isEmpty()) ? def : s;
    }

    /** Loose name match: "Prof. Alan Turing" ~ "Alan Turing". */
    private static boolean sameName(String a, String b) {
        String x = clean(a), y = clean(b);
        if (x.isEmpty() || y.isEmpty()) return false;
        return x.equals(y) || x.contains(y) || y.contains(x);
    }

    private static String clean(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT)
                .replaceAll("\\b(prof|professor|dr|mr|mrs|ms|sir|madam)\\b\\.?", "")
                .replaceAll("[^a-z ]", " ").replaceAll("\\s+", " ").trim();
    }
}

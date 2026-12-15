package com.example.project;

public class StudentProfile {
    private String uid;
    private String name;
    private String email;
    private String studentId;
    private String department;
    private String semester;
    private String role;

    public StudentProfile() {}

    public StudentProfile(String uid, String name, String email, String studentId, String department, String semester, String role) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.studentId = studentId;
        this.department = department;
        this.semester = semester != null ? semester : "Semester 5";
        this.role = role != null ? role : "Student";
    }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getSemester() { return semester != null ? semester : "Semester 5"; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getRole() { return role != null ? role : "Student"; }
    public void setRole(String role) { this.role = role; }
}

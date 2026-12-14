package com.example.project;

public class AttendanceRecord {
    private String id;
    private String courseName;
    private int classesAttended;
    private int totalClasses;

    public AttendanceRecord() {}

    public AttendanceRecord(String id, String courseName, int classesAttended, int totalClasses) {
        this.id = id;
        this.courseName = courseName;
        this.classesAttended = classesAttended;
        this.totalClasses = totalClasses;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public int getClassesAttended() { return classesAttended; }
    public void setClassesAttended(int classesAttended) { this.classesAttended = classesAttended; }

    public int getTotalClasses() { return totalClasses; }
    public void setTotalClasses(int totalClasses) { this.totalClasses = totalClasses; }

    public int getPercentage() {
        if (totalClasses == 0) return 0;
        return (classesAttended * 100) / totalClasses;
    }
}

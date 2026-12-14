package com.example.project;

public class Exam {
    private String id;
    private String courseName;
    private String examTitle;
    private String date;
    private String time;
    private String location;

    public Exam() {}

    public Exam(String id, String courseName, String examTitle, String date, String time, String location) {
        this.id = id;
        this.courseName = courseName;
        this.examTitle = examTitle;
        this.date = date;
        this.time = time;
        this.location = location;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getExamTitle() { return examTitle; }
    public void setExamTitle(String examTitle) { this.examTitle = examTitle; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
}

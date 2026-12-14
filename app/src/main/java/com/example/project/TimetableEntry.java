package com.example.project;

public class TimetableEntry {
    private String id;
    private String day;
    private String period;
    private String time;
    private String section;
    private String courseName;
    private String room;
    private String instructor;

    public TimetableEntry() {}

    public TimetableEntry(String id, String day, String period, String time, String section, String courseName, String room, String instructor) {
        this.id = id;
        this.day = day;
        this.period = period;
        this.time = time;
        this.section = section;
        this.courseName = courseName;
        this.room = room;
        this.instructor = instructor;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }

    public String getInstructor() { return instructor; }
    public void setInstructor(String instructor) { this.instructor = instructor; }
}

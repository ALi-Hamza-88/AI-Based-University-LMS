package com.example.project;

public class NotificationItem {
    private String id;
    private String title;
    private String message;
    private String date;
    private String type; // Exam, Assignment, Announcement

    public NotificationItem() {}

    public NotificationItem(String id, String title, String message, String date, String type) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.date = date;
        this.type = type;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}

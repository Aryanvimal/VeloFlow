package com.veloflow;

/**
 * Task Model representing a single Kanban card.
 * This is a standard POJO (Plain Old Java Object) containing fields,
 * constructor, and getters/setters.
 */
public class Task {
    private String id;
    private String title;
    private String description;
    private String status;   // "TODO", "IN_PROGRESS", "DONE"
    private String priority; // "LOW", "MEDIUM", "HIGH"
    private String dueDate;  // YYYY-MM-DD
    private long createdAt;  // timestamp

    // Default Constructor (required by JSON parsers like Gson)
    public Task() {
    }

    // Full Constructor
    public Task(String id, String title, String description, String status, String priority, String dueDate) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.createdAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Task{" +
                "id='" + id + '\'' +
                ", title='" + title + '\'' +
                ", status='" + status + '\'' +
                ", priority='" + priority + '\'' +
                '}';
    }
}

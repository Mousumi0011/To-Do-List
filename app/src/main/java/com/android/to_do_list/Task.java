package com.android.to_do_list;

public final class Task {
    private final String id;
    private final String title;
    private final String notes;
    private final String scheduledDate;
    private final boolean completed;

    public Task(String id, String title, String notes, String scheduledDate, boolean completed) {
        this.id = id;
        this.title = title;
        this.notes = notes;
        this.scheduledDate = scheduledDate;
        this.completed = completed;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getNotes() {
        return notes;
    }

    public String getScheduledDate() {
        return scheduledDate;
    }

    public boolean isCompleted() {
        return completed;
    }
}
/*
 * Announcement.java
 * Data model for one announcement in the Admin application.
 */
package com.announcement.admin.model;

import java.text.SimpleDateFormat;
import java.util.Date;

public class Announcement {

    /** Duration options shown in the Admin interface. */
    public static final String[] DURATIONS = {"1 Day", "3 Days", "1 Week", "Until Removed"};

    private String id;
    private String title;
    private String message;
    private long createdAt;
    private String duration;
    private long expiresAt;

    public Announcement() {
        // Empty constructor for simple construction.
    }

    public Announcement(String id, String title, String message,
                        long createdAt, String duration, long expiresAt) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.createdAt = createdAt;
        this.duration = duration;
        this.expiresAt = expiresAt;
    }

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

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public boolean isActive(long now) {
        return expiresAt > now;
    }

    public String getCreatedAtText() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(createdAt));
    }
}

/*
- Announcement.java
- Data model for one announcement in the Admin application.
 */
package com.announcement.admin.model; // Puts this file inside the admin model (data) folder.

import java.text.SimpleDateFormat; // Formats timestamps into readable date/time strings.
import java.util.Date; // Represents a specific date and time.

public class Announcement { // Data container holding all fields for a single announcement.

    /** Duration options shown in the Admin interface. */
    public static final String[] DURATIONS = {"1 Day", "3 Days", "1 Week", "Until Removed"}; // Choices for how long an announcement stays active.

    private String id; // Unique ID assigned to the announcement.
    private String title; // Short headline of the announcement.
    private String message; // Full body text of the announcement.
    private long createdAt; // Time it was posted, in milliseconds since 1970.
    private String duration; // Selected duration label (like "1 Day" or "Until Removed").
    private long expiresAt; // Time it stops being active, in milliseconds since 1970.

    public Announcement() { // Creates an empty announcement object.
        // Empty constructor for simple construction. // Fields can be filled in later using setters.
    }

    public Announcement(String id, String title, String message, // Creates a full announcement with all values set at once.
                        long createdAt, String duration, long expiresAt) { // Input parameters for each field.
        this.id = id; // Saves the ID.
        this.title = title; // Saves the title.
        this.message = message; // Saves the message body.
        this.createdAt = createdAt; // Saves the creation timestamp.
        this.duration = duration; // Saves the duration label.
        this.expiresAt = expiresAt; // Saves the expiration timestamp.
    }

    public String getId() { // Returns the announcement ID.
        return id; // Sends back `id`.
    }

    public void setId(String id) { // Updates the announcement ID.
        this.id = id; // Stores the new ID.
    }

    public String getTitle() { // Returns the announcement title.
        return title; // Sends back `title`.
    }

    public void setTitle(String title) { // Updates the announcement title.
        this.title = title; // Stores the new title.
    }

    public String getMessage() { // Returns the announcement message body.
        return message; // Sends back `message`.
    }

    public void setMessage(String message) { // Updates the announcement message body.
        this.message = message; // Stores the new message.
    }

    public long getCreatedAt() { // Returns when the announcement was created.
        return createdAt; // Sends back `createdAt`.
    }

    public void setCreatedAt(long createdAt) { // Updates the creation timestamp.
        this.createdAt = createdAt; // Stores the new creation time.
    }

    public String getDuration() { // Returns the duration label.
        return duration; // Sends back `duration`.
    }

    public void setDuration(String duration) { // Updates the duration label.
        this.duration = duration; // Stores the new duration.
    }

    public long getExpiresAt() { // Returns when the announcement expires.
        return expiresAt; // Sends back `expiresAt`.
    }

    public void setExpiresAt(long expiresAt) { // Updates the expiration timestamp.
        this.expiresAt = expiresAt; // Stores the new expiration time.
    }

    public boolean isActive(long now) { // Checks whether the announcement has not expired yet at time `now`.
        return expiresAt > now; // True if expiration is still in the future.
    }

    public String getCreatedAtText() { // Formats `createdAt` as `YYYY-MM-DD HH:MM`.
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(createdAt)); // Converts the timestamp to readable text.
    }
}
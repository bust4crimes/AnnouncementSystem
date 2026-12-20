/*
- Announcement.java
- Data model for one announcement on the Server.
 */
package com.announcement.server.model; // Puts this file inside the server model folder.

import java.text.SimpleDateFormat; // Formats timestamps into readable date/time strings.
import java.util.Date; // Converts a millisecond timestamp into a date object.

public class Announcement { // Server-side data holder representing one announcement record.
    private String id; // Unique ID used for storage, edits, deletes, and broadcasts.
    private String title; // Short headline of the announcement.
    private String message; // Full body text of the announcement.
    private long createdAt; // Time the announcement was posted (milliseconds since 1970).
    private String duration; // Human-readable lifetime label (for example, "1 hour" or "Until removed").
    private long expiresAt; // Expiration timestamp (milliseconds since 1970).

    public Announcement() { // Default no-argument constructor.
        // Empty constructor for simple construction. // Allows setting fields one by one after creation.
    }

    public Announcement(String id, String title, String message, // Full constructor for building a complete record at once.
                        long createdAt, String duration, long expiresAt) { // Fields matching the class properties.
        this.id = id; // Stores the announcement ID.
        this.title = title; // Stores the headline.
        this.message = message; // Stores the message body.
        this.createdAt = createdAt; // Stores the creation timestamp.
        this.duration = duration; // Stores the duration label.
        this.expiresAt = expiresAt; // Stores the expiration timestamp.
    }

    public String getId() { // Returns the announcement ID.
        return id; // Stored ID value.
    }

    public void setId(String id) { // Updates the announcement ID.
        this.id = id; // New ID value.
    }

    public String getTitle() { // Returns the headline.
        return title; // Stored title.
    }

    public void setTitle(String title) { // Updates the headline.
        this.title = title; // New title.
    }

    public String getMessage() { // Returns the full message body.
        return message; // Stored message.
    }

    public void setMessage(String message) { // Updates the message body.
        this.message = message; // New message.
    }

    public long getCreatedAt() { // Returns the creation timestamp in milliseconds.
        return createdAt; // Stored creation time.
    }

    public void setCreatedAt(long createdAt) { // Updates the creation timestamp.
        this.createdAt = createdAt; // New creation time.
    }

    public String getDuration() { // Returns the duration label.
        return duration; // Stored duration text.
    }

    public void setDuration(String duration) { // Updates the duration label.
        this.duration = duration; // New duration text.
    }

    public long getExpiresAt() { // Returns the expiration timestamp in milliseconds.
        return expiresAt; // Stored expiration time.
    }

    public void setExpiresAt(long expiresAt) { // Updates the expiration timestamp.
        this.expiresAt = expiresAt; // New expiration time.
    }

    // An announcement is active until its expiry time (Long.MAX_VALUE = until removed).
    public boolean isActive(long now) { // Checks whether the announcement is still active at time `now`.
        return expiresAt > now; // True as long as the expiration time is still in the future.
    }

    public String getCreatedAtText() { // Formats `createdAt` as `YYYY-MM-DD HH:mm` for logs and display.
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(createdAt)); // Formatted date and time string.
    }
}